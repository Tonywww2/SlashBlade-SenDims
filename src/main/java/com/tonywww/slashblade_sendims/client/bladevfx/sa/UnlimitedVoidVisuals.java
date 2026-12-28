package com.tonywww.slashblade_sendims.client.bladevfx.sa;

import com.tonywww.slashblade_sendims.client.SimplifiedBladeRendering;
import com.tonywww.slashblade_sendims.client.zenith.ArtDirection;
import com.tonywww.slashblade_sendims.client.zenith.ArtEdges;
import com.tonywww.slashblade_sendims.client.bladevfx.ArtCanvas;
import com.tonywww.slashblade_sendims.client.bladevfx.ArtCanvas.Pen;
import com.tonywww.slashblade_sendims.client.bladevfx.BladeVfxStyle;
import com.tonywww.slashblade_sendims.client.bladevfx.VfxDraw;
import com.tonywww.slashblade_sendims.client.bladevfx.VfxShaders;
import com.tonywww.slashblade_sendims.config.SenDimsConfig;
import com.tonywww.slashblade_sendims.network.UnlimitedVoidPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import static com.tonywww.slashblade_sendims.client.bladevfx.BladeVfxTextures.*;
import static com.tonywww.slashblade_sendims.sa.UnlimitedVoid.*;

/** 无量空处：同心天球、逐层点亮的六道刻度，最后苍、赫双星汇成一道紫光。 */
public final class UnlimitedVoidVisuals {
    private static final int BLUE = 0x52CFFF, RED = 0xFF466E, PURPLE = 0xB586FF, ICE = 0xD5F8FF;
    private static final int AFTERGLOW = 10;
    private static final double TURN = Math.PI * 2;
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final Map<Long, Field> FIELDS = new LinkedHashMap<>();

    private record Field(ClientLevel world, long start, Vec3 center, Vec3 front, boolean collapsed, UUID owner, int confirmed) {
        float age(double now) { return Math.min(confirmed+INTERVAL-.001F, (float)(now-start)); }
    }

    private UnlimitedVoidVisuals() {}

    public static void accept(UnlimitedVoidPacket packet) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || !level.dimension().location().equals(packet.dimension())) return;
        if (packet.age() == UnlimitedVoidPacket.CANCEL) {
            ArtDirection.end(ArtDirection.Art.VOID,packet.id());
            FIELDS.remove(packet.id());
            return;
        }
        Field old=FIELDS.get(packet.id());
        if (packet.age()%INTERVAL!=0 || old!=null && old.world==level && old.confirmed>=packet.age()) return;
        Vec3 front = Vec3.directionFromRotation(0.0F, packet.yaw());
        ArtDirection.accept(ArtDirection.Art.VOID,packet.id(),packet.owner(),packet.origin(),front,packet.age());
        FIELDS.put(packet.id(), new Field(level, level.getGameTime() - packet.age(), packet.origin(), front,
                packet.age() == DURATION, packet.owner(),packet.age()));
        if (FIELDS.size() > 8) {
            var player = Minecraft.getInstance().player;
            var it = FIELDS.entrySet().iterator();
            while (it.hasNext()) {
                var entry = it.next();
                if (player != null && player.getUUID().equals(entry.getValue().owner)) continue;
                it.remove();
                break;
            }
            if (FIELDS.size() > 8) FIELDS.remove(FIELDS.keySet().iterator().next());
        }
    }

    static void tick(ClientLevel level) {
        if (FIELDS.isEmpty()) return;
        if (level == null) FIELDS.clear();
        else FIELDS.values().removeIf(field -> field.world != level
                || level.getGameTime() - field.start - field.confirmed >= (field.collapsed ? AFTERGLOW : 50));
    }

    /** The blade uses the same short-lived clock even with world particles disabled. */
    public static float bladeAge(UUID owner) {
        var mc = Minecraft.getInstance();
        if (mc.level == null) return -1;
        float age = -1;
        for (Field field : FIELDS.values()) {
            if (field.world != mc.level || !owner.equals(field.owner)) continue;
            // Insertion order prefers a new cast over its predecessor's afterglow.
            float elapsed = field.age(mc.level.getGameTime() + (double)mc.getFrameTime());
            age = field.collapsed ? elapsed : Math.min(elapsed, DURATION);
        }
        return age;
    }

    static boolean active() {
        return !FIELDS.isEmpty() && SlashArtVfxClient.enabled();
    }

    static void render(SaScript.Ctx ctx, ClientLevel world) {
        if (!active()) return;
        double range = SenDimsConfig.BLADE_VFX_MAX_DISTANCE.get();
        Pen pen = ArtCanvas.pen(ctx);
        for (Field field : FIELDS.values()) {
            double distance = field.center.distanceToSqr(ctx.camera().getPosition());
            if (field.world != world || distance > range * range) continue;
            float age = field.age(world.getGameTime() + (double)ctx.partialTick());
            if (age < 0 || age >= DURATION + AFTERGLOW) continue;
            if (field.collapsed) {
                finish(ctx, pen, field, age - DURATION);
                continue;
            }
            // 即便客户端先到第 60 刻，仍等服务端确认，换刀取消时不会误放收束斩。
            age = Math.min(age, DURATION);
            boolean detail = distance < 36 * 36 && !SimplifiedBladeRendering.enabled();
            float open = 1.0F - Mth.square(1.0F - Math.min(1.0F, age / 6.0F));
            double radius = RADIUS * open;
            sky(ctx, field.center, radius, detail, open);
            if (pen != null) {
                stars(pen, field.center, radius, age, detail, open);
                iris(pen, field, age, open);
            }
        }
    }

    private record SkyVertex(float x, float y, float z, int tint, float alpha) {}

    /** 预先算好两档单位球的顶点与颜色，进度变化只改缩放和亮度。 */
    private static final SkyVertex[] SKY = sphere(12), SIMPLE_SKY = sphere(7);

    private static SkyVertex[] sphere(int rows) {
        int cols = rows * 2;
        SkyVertex[] mesh = new SkyVertex[rows * cols * 4];
        SkyVertex[] previous = new SkyVertex[cols];
        for (int row = 0; row <= rows; row++) {
            double lat = Math.PI * (row / (double) rows - 0.5);
            double h = Math.sin(lat), ring = Math.cos(lat);
            int tint = BladeVfxStyle.mix(0x321566, 0x030A28, (float) Math.min(1.0, Math.abs(h) * 2.5));
            SkyVertex[] current = new SkyVertex[cols];
            for (int col = 0; col < cols; col++) {
                double lon = TURN * col / cols;
                current[col] = new SkyVertex((float) (ring * Math.cos(lon)), (float) h,
                        (float) (ring * Math.sin(lon)), tint, 0.43F + 0.23F * (float) h);
            }
            if (row > 0) {
                for (int col = 0; col < cols; col++) {
                    int next = (col + 1) % cols;
                    int index = ((row - 1) * cols + col) * 4;
                    mesh[index] = previous[col];
                    mesh[index + 1] = previous[next];
                    mesh[index + 2] = current[next];
                    mesh[index + 3] = current[col];
                }
            }
            previous = current;
        }
        return mesh;
    }

    /** 只在球壳上着色，域内的近处战斗保持清晰。 */
    private static void sky(SaScript.Ctx ctx, Vec3 center, double radius, boolean detail, float open) {
        Vec3 origin = center.subtract(ctx.camera().getPosition());
        var out = ctx.buffers().getBuffer(atlasAlpha());
        // 只取光点正中约一个像素。四角的坐标不能相同：光影包靠它们推算切线，算不出来整面就是纯白。
        float u = (u0(DOT) + u1(DOT)) * 0.5F, v = (v0(DOT) + v1(DOT)) * 0.5F, d = (u1(DOT) - u0(DOT)) / 128.0F;
        // 光影包的天空更亮、灯光偏暖：盖深一些，少一点红，才还是蓝紫色。
        boolean pack = VfxShaders.packInUse();
        float alpha = open * Math.min(1.0F, SenDimsConfig.BLADE_VFX_INTENSITY.get().floatValue()) * (pack ? 1.4F : 1.0F);
        SkyVertex[] mesh = detail ? SKY : SIMPLE_SKY;
        for (int i = 0; i < mesh.length; i++) {
            SkyVertex vertex = mesh[i];
            int corner = i & 3, red = vertex.tint >> 16;
            VfxDraw.alpha(out, ctx.pose(), ctx.normal(), (float) (origin.x + radius * vertex.x),
                    (float) (origin.y + radius * vertex.y), (float) (origin.z + radius * vertex.z),
                    corner == 1 || corner == 2 ? u + d : u - d, corner >= 2 ? v + d : v - d,
                    pack ? red * 3 / 5 << 16 | vertex.tint & 0xFFFF : vertex.tint, alpha * vertex.alpha);
        }
    }

    /** 同一份刀光图集，复用原有光影兼容、亮度及批量提交。 */
    private static Pen tile(Pen pen, int cell, boolean glow) {
        pen.texture(glow ? atlasAdd() : atlasAlpha(), glow,
                u0(cell), v1(cell), u1(cell) - u0(cell), v0(cell) - v1(cell));
        return glow ? pen.flame() : pen;
    }

    private static void stars(Pen pen, Vec3 center, double radius, float age, boolean detail, float open) {
        int count = detail ? 192 : 60;
        tile(pen, STAR, true);
        for (int i = 0; i < count; i++) {
            double h = 1.0 - (i + 0.5) * 2.0 / count;
            double a = i * 2.39996323 + age * 0.005;
            double ring = Math.sqrt(1.0 - h * h);
            double d = radius * (0.72 + 0.26 * ((i * 31) % 53) / 53.0);
            Vec3 at = center.add(d * ring * Math.cos(a), d * h, d * ring * Math.sin(a));
            double size = 0.11 + (i % 7 == 0 ? 0.28 : 0.06);
            pen.sprite(at, size, size, a, i % 3 == 0 ? PURPLE : ICE,
                    open * (0.58F + 0.32F * Mth.sin(i * 13.0F + age * 0.18F)));
        }
        tile(pen, FLASH, true);
        for (int i = 0; i < 3; i++) {
            double a = i * Math.PI / 3 + age * 0.012;
            Vec3 axis = new Vec3(Math.cos(a), 0, Math.sin(a));
            Vec3 tilt = new Vec3(-Math.sin(a) * 0.6, 0.8, Math.cos(a) * 0.6);
            pen.arc(center, axis, tilt, radius - 0.06, radius + 0.06, Vec3.ZERO, 0, TURN,
                    0.5F, 0.5F, 0, detail ? 64 : 28, i == 1 ? PURPLE : BLUE, open * 0.55F);
        }
        double wave = (age % INTERVAL) / INTERVAL;
        pen.ground(center.add(0, -0.8, 0), radius * 2.5, 0, BLUE, 0.06F * open);
        tile(pen, RING, true).ground(center.add(0, -0.8, 0), radius * 2.5 * wave, 0, ICE,
                (float) (0.55 * (1.0 - wave)) * open);
    }

    private static Vec3 focus(Field field) {
        return field.center.add(field.front.scale(7.5)).add(0, 2.4, 0);
    }

    private static void iris(Pen pen, Field field, float age, float open) {
        Vec3 focus = focus(field);
        Vec3 side = field.front.cross(UP);
        float merge = Mth.clamp((age - (DURATION - INTERVAL)) / INTERVAL, 0, 1);
        double spin = age * 0.085 + merge * merge * Math.PI;
        double spread = open * (1 - merge * merge);
        float aperture = open * (0.61F + .39F * Math.min(age / 50, 1)) * (1-merge*merge*.98F);
        Vec3 tilt = UP.scale(0.4).add(field.front.scale(0.9165));
        tile(pen, DISC, false).sprite(focus, 3.4 * aperture, 3.4 * aperture, 0, 0x020318, open);
        tile(pen, RUNE_RING, true).sprite(focus, 3.0 * aperture, 3.0 * aperture, -spin, ICE, open * 0.8F);
        tile(pen, RING, true).sprite(focus, 2.3 * aperture, 2.3 * aperture, 0, PURPLE, open);
        tile(pen, FLASH, true);
        for (int i = 0; i < LAYERS; i++) {
            double a = i * TURN / LAYERS - age * 0.018;
            float lit = Mth.clamp((age - i * INTERVAL) * 0.5F, 0, 1);
            pen.arc(focus, side, UP, 1.58 * aperture, 1.76 * aperture, Vec3.ZERO, a, a + TURN / LAYERS - 0.11,
                    0.5F, 0.5F, 0.08F, 10, i % 2 == 0 ? BLUE : PURPLE, open * (0.08F + lit));
            if (lit>0) {
                for (int band=0;band<4;band++) {
                    double u=a+band*.228;
                    double inner=aperture*(1.89+band*.037);
                    pen.arc(focus,side,UP,inner,inner+aperture*(.27-band*.053),Vec3.ZERO,
                            u,u+.231,.5F,.5F,.07F,3,ICE,lit*.84F);
                }
            }
        }
        for (int sign = -1; sign <= 1; sign += 2) {
            double a = spin + (sign < 0 ? Math.PI : 0);
            int color = sign < 0 ? RED : BLUE;
            Vec3 at = focus.add(side.scale(Math.cos(a) * 3.5 * spread)).add(tilt.scale(Math.sin(a) * 3.5 * spread));
            tile(pen, FLASH, true).arc(focus, side, tilt, 3.3 * spread, 3.7 * spread, Vec3.ZERO, a - 2.7, a,
                    0.0F, 0.5F, 0.04F, 24, color, open);
            pen.sprite(at, 1.8, 1.8, 0, color, open);
            tile(pen, STAR, true).sprite(at, 1.25, 1.25, spin, ICE, open);
        }
    }

    private static void finish(SaScript.Ctx ctx, Pen pen, Field field, float elapsed) {
        float fade = Mth.clamp(1.0F - elapsed / AFTERGLOW, 0, 1);
        Vec3 focal = focus(field);
        Vec3 axis = field.front.cross(UP).normalize();
        double reach = RADIUS * Math.min(1, .14 + elapsed * .97);
        ArtEdges.stroke(ctx.buffers().getBuffer(ArtEdges.TYPE), ctx.pose(), ctx.normal(), ctx.camera().getPosition(),
                focal.subtract(axis.scale(reach)), focal.add(axis.scale(reach)), ArtEdges.HORIZON, 1,
                1.82 * (.49 + .51 * fade), Math.min(1, 1.35F * fade));
        if (pen == null) return;
        tile(pen, FLASH, true).sprite(focal, 6.0, 6.0, 0, PURPLE, fade * .62F);
        tile(pen, FLARE, true).sprite(focal, 5.0, 5.0, 0, ICE, fade);
        tile(pen, SHOCK, true).ground(field.center.add(0, -0.8, 0), RADIUS * 2.3 * fade, 0, PURPLE, fade);
    }
}
