package com.tonywww.slashblade_sendims.client.bladevfx.sa;

import com.tonywww.slashblade_sendims.bladevfx.BladeVfxTable;
import com.tonywww.slashblade_sendims.client.bladevfx.BladeVfxStyle;
import com.tonywww.slashblade_sendims.config.SenDimsConfig;
import com.tonywww.slashblade_sendims.network.SlashArtVfxPacket;
import mods.flammpfeil.slashblade.item.ItemSlashBlade;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * SA 特效的客户端：收到 SA 包后按 SA 的 ID 找时间轴（{@link SaScripts}）播放；没有时间轴的 SA 保持原样。
 * 新特效刀用刀表里的配色与繁简档；刀表外的刀（Tetra 拔刀剑、初期刀）用 SA 自己的默认风格、
 * 刀的召唤剑颜色和 SA 最早出现的阶段。
 */
public final class SlashArtVfxClient {
    private static final int MAX_ACTIVE = 12;
    private static final List<SaInstance> ACTIVE = new ArrayList<>();
    private static final Map<String, BladeVfxTable.Entry> FALLBACK = new HashMap<>();
    private static ClientLevel level;

    private SlashArtVfxClient() {
    }

    public static boolean enabled() {
        return BladeVfxTable.enabled() && SenDimsConfig.BLADE_VFX_SLASH_ARTS.get();
    }

    public static void accept(SlashArtVfxPacket packet) {
        if (!enabled()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        SaScript script = SaScripts.get(packet.art());
        if (script == null) return;
        Entity user = mc.level.getEntity(packet.user());
        if (user == null) return;
        if (mc.player != null && user.distanceToSqr(mc.player) > Math.pow(SenDimsConfig.BLADE_VFX_MAX_DISTANCE.get() + 32, 2)) return;
        BladeVfxTable.Entry entry = entry(user, script.defaultStyle(), script.defaultTier(), NO_COLOR);
        Entity target = packet.target() >= 0 ? mc.level.getEntity(packet.target()) : null;
        if (ACTIVE.size() >= MAX_ACTIVE) ACTIVE.remove(0);
        ACTIVE.add(new SaInstance(script, user, target, BladeVfxStyle.Palette.of(entry), entry.tier(),
                Math.max(0, packet.type() - 1), mc.level.getGameTime()));
    }

    /** 没有颜色提示：从刀上取。 */
    public static final int NO_COLOR = Integer.MIN_VALUE;

    /**
     * 实体手中刀的风格：在刀表里就用刀表，否则按默认风格、刀的召唤剑颜色（colorHint 为 {@link #NO_COLOR} 时从刀上取）
     * 和默认阶段生成一份。颜色只取低 24 位（拔刀剑的颜色带 0xFF 的 alpha）。
     */
    public static BladeVfxTable.Entry entry(Entity user, BladeVfxStyle style, int stage, int colorHint) {
        BladeVfxTable.Entry entry = user == null ? null : BladeVfxTable.lookup(user);
        if (entry != null) return entry;
        int color = -1;
        if (colorHint != NO_COLOR) {
            color = colorHint & 0xFFFFFF;
        } else if (user instanceof LivingEntity living) {
            color = living.getMainHandItem().getCapability(ItemSlashBlade.BLADESTATE)
                    .map(s -> s.getColorCode() & 0xFFFFFF).orElse(-1);
        }
        // 原版默认的召唤剑蓝不算刀的颜色
        if (color == 0x3333FF || color == 0x000000) color = -1;
        int finalColor = color;
        String key = "sa_fallback:" + style.id + "_" + Integer.toHexString(color < 0 ? 0xF000000 : color) + "_" + stage;
        return FALLBACK.computeIfAbsent(key, k -> new BladeVfxTable.Entry(k, style.id, finalColor, -1, stage));
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != level) {
            ACTIVE.clear();
            level = mc.level;
        }
        UnlimitedVoidVisuals.tick(level);
        if (level == null || mc.isPaused()) return;
        SaEntityVisuals.tick(level);
        // 特效关掉后，进行中的 SA 时间轴也一并停掉（不再触发屏幕效果和粒子）
        if (!enabled()) ACTIVE.clear();
        if (ACTIVE.isEmpty()) return;
        for (int i = ACTIVE.size() - 1; i >= 0; i--) {
            SaInstance sa = ACTIVE.get(i);
            int t = (int) (level.getGameTime() - sa.start);
            try {
                while (sa.age < t) {
                    sa.age++;
                    sa.script.tick(sa, sa.age);
                }
            } catch (RuntimeException error) {
                sa.done = true;
                com.tonywww.slashblade_sendims.SenDims.LOGGER.warn("Slash Art VFX {} failed", sa.script, error);
            }
            if (sa.done || t > sa.script.duration(sa)) ACTIVE.remove(i);
        }
    }

    public static boolean hasActive() {
        return !ACTIVE.isEmpty() || UnlimitedVoidVisuals.active();
    }

    public static void renderWorld(Matrix4f pose, Matrix3f normal, Camera camera, float partialTick,
            MultiBufferSource buffers) {
        if (level == null || !hasActive()) return;
        SaScript.Ctx ctx = new SaScript.Ctx(pose, normal, camera, partialTick, buffers);
        UnlimitedVoidVisuals.render(ctx, level);
        for (SaInstance sa : ACTIVE) {
            float t = level.getGameTime() - sa.start + partialTick;
            sa.script.render(sa, t, ctx);
        }
    }
}
