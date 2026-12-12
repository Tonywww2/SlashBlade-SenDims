package com.tonywww.slashblade_sendims.client.bladevfx.sa;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.tonywww.slashblade_sendims.bladevfx.BladeVfxTable;
import com.tonywww.slashblade_sendims.client.bladevfx.BladeHitClient;
import com.tonywww.slashblade_sendims.client.bladevfx.BladeVfxStyle;
import com.tonywww.slashblade_sendims.client.bladevfx.BladeVfxTextures;
import com.tonywww.slashblade_sendims.client.bladevfx.VfxDraw;
import com.tonywww.slashblade_sendims.config.SenDimsConfig;
import mods.flammpfeil.slashblade.entity.EntityDrive;
import mods.flammpfeil.slashblade.entity.EntityJudgementCut;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * SA 投射物的新画面：幻影刃（{@link EntityDrive}）画成与刀轨迹同材质的新月刃并拖出残影，
 * 次元斩（{@link EntityJudgementCut}）画成暗色的空间球、外圈光环和球内闪烁的斩线。
 * 这两种实体在客户端出现时登记，每 tick 只看登记过的：幻影刃沿途留火花，次元斩出现时一闪、消失时爆开。
 * 所有刀的这两种投射物都换（SA 特效不分刀），配色取施放者的刀。
 */
public final class SaEntityVisuals {
    private static final Map<Integer, Tracked> TRACKED = new HashMap<>();
    /** 客户端加入世界的幻影刃与次元斩（由 {@code EntityJoinLevelEvent} 送进来），tick 只看这些，不扫全部实体。 */
    private static final java.util.List<Entity> CANDIDATES = new java.util.ArrayList<>();
    private static ClientLevel candidateLevel;

    private SaEntityVisuals() {
    }

    private record Tracked(boolean cut, BladeVfxStyle.Palette pal, int tier, Vec3 pos, long seen) {
    }

    private static BladeVfxTable.Entry entryOf(Entity shooter, int color, BladeVfxStyle style, int stage) {
        return SlashArtVfxClient.entry(shooter, style, stage, color);
    }

    // ------------------------------------------------------------------ 每 tick

    /** 客户端有实体加入世界时调用。 */
    public static void onJoin(Entity e) {
        if (e.getClass() != EntityJudgementCut.class && e.getClass() != EntityDrive.class) return;
        if (!(e.level() instanceof ClientLevel level)) return;
        if (candidateLevel != level) {
            CANDIDATES.clear();
            candidateLevel = level;
        }
        CANDIDATES.add(e);
    }

    static void tick(ClientLevel level) {
        if (candidateLevel != level) {
            CANDIDATES.clear();
            candidateLevel = level;
        }
        CANDIDATES.removeIf(Entity::isRemoved);
        if (!SlashArtVfxClient.enabled()) {
            TRACKED.clear();
            return;
        }
        if (CANDIDATES.isEmpty() && TRACKED.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        long now = level.getGameTime();
        double max = SenDimsConfig.BLADE_VFX_MAX_DISTANCE.get();
        for (Entity e : CANDIDATES) {
            boolean cut = e.getClass() == EntityJudgementCut.class;
            if (e.distanceToSqr(mc.player) > max * max) continue;
            Tracked old = TRACKED.get(e.getId());
            BladeVfxStyle.Palette pal;
            int tier;
            if (old == null) {
                Entity shooter = cut ? ((EntityJudgementCut) e).getShooter() : ((EntityDrive) e).getShooter();
                int color = cut ? ((EntityJudgementCut) e).getColor() : ((EntityDrive) e).getColor();
                BladeVfxTable.Entry entry = entryOf(shooter, color, cut ? BladeVfxStyle.VOID : BladeVfxStyle.STEEL, cut ? 2 : 1);
                pal = BladeVfxStyle.Palette.of(entry);
                tier = entry.tier();
                if (cut) appear(level.random, pal, tier, e.position());
            } else {
                pal = old.pal;
                tier = old.tier;
            }
            if (!cut) driveTrail(level.random, pal, (EntityDrive) e);
            TRACKED.put(e.getId(), new Tracked(cut, pal, tier, e.position(), now));
        }
        Iterator<Map.Entry<Integer, Tracked>> it = TRACKED.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, Tracked> entry = it.next();
            Tracked t = entry.getValue();
            if (t.seen == now) continue;
            Entity still = level.getEntity(entry.getKey());
            if (still != null && still.isAlive() && now - t.seen < 3) continue;
            it.remove();
            if (t.cut) burst(level.random, t.pal, t.tier, t.pos);
            else SaFx.flash(t.pos, 1.4F, t.pal.flash(), 5);
        }
    }

    private static void appear(RandomSource r, BladeVfxStyle.Palette pal, int tier, Vec3 at) {
        SaFx.flash(at, 2.6F, pal.flash(), 4);
        SaFx.ring(at, 0.3F, 2.2F, pal.primary(), 6, 0);
        if (tier >= 2) SaFx.star(at, 3.5F, BladeVfxStyle.mix(pal.flash(), 0xFFFFFF, 0.4F), 4, false, r);
    }

    private static void burst(RandomSource r, BladeVfxStyle.Palette pal, int tier, Vec3 at) {
        float big = tier >= 3 ? 1.6F : tier == 2 ? 1.25F : 1.0F;
        SaFx.flash(at, 3.4F * big, pal.flash(), 6);
        SaFx.star(at, 4.5F * big, BladeVfxStyle.mix(pal.flash(), 0xFFFFFF, 0.4F), 5, tier >= 2, r);
        SaFx.ring(at, 0.5F, 3.2F * big, pal.primary(), 8, 0);
        BladeHitClient.burst(r, pal, at, new Vec3(0, 1, 0), com.tonywww.slashblade_sendims.network.BladeHitVfxPacket.SLASH_ART, 1.2F);
        if (tier >= 2) SaFx.embers(at, 10, 1.2F, pal.ember(), r);
    }

    private static void driveTrail(RandomSource r, BladeVfxStyle.Palette pal, EntityDrive drive) {
        Vec3 v = drive.getDeltaMovement();
        Vec3 back = v.lengthSqr() < 1.0E-6 ? Vec3.ZERO : v.normalize().scale(-1);
        SaFx.sparks(drive.position(), back, 2, 0.2F, 0.5F, pal.spark(), r);
        if (r.nextFloat() < 0.5F) SaFx.embers(drive.position(), 1, 0.5F, pal.ember(), r);
    }

    // ------------------------------------------------------------------ 幻影刃

    /** 画了返回 true。 */
    public static boolean renderDrive(EntityDrive drive, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        // 只换拔刀剑本体的幻影刃；各模组自己的子类（役满、首领的刃）保持原样
        if (drive.getClass() != EntityDrive.class || !SlashArtVfxClient.enabled() || !BladeVfxTextures.ensure()) return false;
        if ((drive.getColor() & 0xFF000000) != 0 && (drive.getColor() & 0xFF000000) != 0xFF000000) return false;
        // 光影的阴影阶段：新旧都不画，免得幻影刃投影
        if (com.tonywww.slashblade_sendims.client.bladevfx.VfxShaders.shadowPass()) return true;
        BladeVfxTable.Entry entry = entryOf(drive.getShooter(), drive.getColor(), BladeVfxStyle.STEEL, 1);
        BladeVfxStyle.Palette pal = BladeVfxStyle.Palette.of(entry);
        float lifetime = Math.max(1, drive.getLifetime());
        float remain = Math.min(lifetime, Math.max(0, lifetime - drive.tickCount - partialTick)) / lifetime;
        float alpha = (float) Math.max(0, 1.0 - Math.pow(remain - 1, 4.0));
        if (alpha <= 0.01F) return true;
        pose.pushPose();
        try {
            pose.mulPose(Axis.YP.rotationDegrees(Mth.rotLerp(partialTick, drive.yRotO, drive.getYRot()) - 90.0F));
            pose.mulPose(Axis.ZP.rotationDegrees(Mth.rotLerp(partialTick, drive.xRotO, drive.getXRot())));
            pose.mulPose(Axis.XP.rotationDegrees(drive.getRotationRoll()));
            float s = 0.015F * Math.max(0.2F, drive.getBaseSize());
            pose.scale(s, s, s);
            pose.mulPose(Axis.YP.rotationDegrees(90.0F));
            Matrix4f m = pose.last().pose();
            Matrix3f n = pose.last().normal();
            // 本体 + 往后的三层残影（模型里 -Z 为后方）
            VertexConsumer body = buffers.getBuffer(BladeVfxTextures.trailBody(pal));
            for (int ghost = 3; ghost >= 0; ghost--) driveCrescent(body, m, n, pal, alpha, ghost, false, drive.tickCount + partialTick);
            VertexConsumer core = buffers.getBuffer(BladeVfxTextures.trailCore(pal));
            for (int ghost = 3; ghost >= 0; ghost--) driveCrescent(core, m, n, pal, alpha, ghost, true, drive.tickCount + partialTick);
        } finally {
            pose.popPose();
        }
        return true;
    }

    /** 幻影刃的新月：凸边（前进方向的刃口）在模型 +Z，弧跨 20°–160°，中间厚两端薄。 */
    private static void driveCrescent(VertexConsumer out, Matrix4f m, Matrix3f n, BladeVfxStyle.Palette pal,
            float alpha, int ghost, boolean core, float time) {
        int seg = 28;
        float back = ghost * 22.0F;
        float shrink = 1.0F - ghost * 0.06F;
        float fade = ghost == 0 ? 1.0F : ghost == 1 ? 0.45F : ghost == 2 ? 0.22F : 0.1F;
        float k = alpha * fade * SenDimsConfig.BLADE_VFX_INTENSITY.get().floatValue();
        float scroll = time * 0.08F;
        float[] vs = core ? new float[]{0.5F, 0.82F, 0.95F, 1.0F} : new float[]{0.0F, 0.5F, 0.85F, 1.0F};
        for (int i = 0; i < seg; i++) {
            float d0 = i / (float) seg * 2 - 1, d1 = (i + 1) / (float) seg * 2 - 1;
            for (int b = 0; b < vs.length - 1; b++) {
                quadPoint(out, m, n, pal, d0, d1, vs[b], vs[b + 1], back, shrink, k, core, scroll);
            }
        }
    }

    private static void quadPoint(VertexConsumer out, Matrix4f m, Matrix3f n, BladeVfxStyle.Palette pal, float d0,
            float d1, float va, float vb, float back, float shrink, float k, boolean core, float scroll) {
        float[] a0 = drivePoint(d0, va, back, shrink), a1 = drivePoint(d1, va, back, shrink);
        float[] b0 = drivePoint(d0, vb, back, shrink), b1 = drivePoint(d1, vb, back, shrink);
        float e0 = 1.0F - Math.abs(d0), e1 = 1.0F - Math.abs(d1);
        float t0 = (float) Math.pow(e0, 0.5), t1 = (float) Math.pow(e1, 0.5);
        float u0 = (d0 + 1) * 0.5F + scroll, u1 = (d1 + 1) * 0.5F + scroll;
        if (core) {
            int ca = coreColor(pal, va), cb = coreColor(pal, vb);
            VfxDraw.add(out, m, n, a0[0], a0[1], a0[2], u0, va, ca, k * t0);
            VfxDraw.add(out, m, n, a1[0], a1[1], a1[2], u1, va, ca, k * t1);
            VfxDraw.add(out, m, n, b1[0], b1[1], b1[2], u1, vb, cb, k * t1);
            VfxDraw.add(out, m, n, b0[0], b0[1], b0[2], u0, vb, cb, k * t0);
            VfxDraw.add(out, m, n, b0[0], b0[1], b0[2], u0, vb, cb, k * t0);
            VfxDraw.add(out, m, n, b1[0], b1[1], b1[2], u1, vb, cb, k * t1);
            VfxDraw.add(out, m, n, a1[0], a1[1], a1[2], u1, va, ca, k * t1);
            VfxDraw.add(out, m, n, a0[0], a0[1], a0[2], u0, va, ca, k * t0);
        } else {
            int ca = bodyColor(pal, va), cb = bodyColor(pal, vb);
            float aa = bodyAlpha(va) * k, ab = bodyAlpha(vb) * k;
            VfxDraw.alpha(out, m, n, a0[0], a0[1], a0[2], u0, va, ca, aa * t0);
            VfxDraw.alpha(out, m, n, a1[0], a1[1], a1[2], u1, va, ca, aa * t1);
            VfxDraw.alpha(out, m, n, b1[0], b1[1], b1[2], u1, vb, cb, ab * t1);
            VfxDraw.alpha(out, m, n, b0[0], b0[1], b0[2], u0, vb, cb, ab * t0);
        }
    }

    /** d ∈ [-1,1] 沿弧，v ∈ [0 内缘, 1 刃口]。 */
    private static float[] drivePoint(float d, float v, float back, float shrink) {
        float ang = (float) Math.toRadians(90 + d * 70);
        float mid = 104 - 10 * d * d;
        float half = 4 + 24 * (1 - (float) Math.pow(Math.abs(d), 1.6));
        float r = (mid + (v * 2 - 1) * half) * shrink;
        return new float[]{Mth.cos(ang) * r, 0, Mth.sin(ang) * r - back};
    }

    private static int bodyColor(BladeVfxStyle.Palette pal, float v) {
        if (v < 0.3F) return pal.secondary();
        if (v < 0.9F) return pal.primary();
        return BladeVfxStyle.mix(pal.primary(), 0xFFFFFF, 0.4F);
    }

    private static float bodyAlpha(float v) {
        return v <= 0.01F ? 0.0F : v < 0.6F ? 0.35F : v < 0.9F ? 0.55F : 0.5F;
    }

    private static int coreColor(BladeVfxStyle.Palette pal, float v) {
        if (v < 0.6F) return 0;
        if (v < 0.9F) return BladeVfxStyle.scale(pal.primary(), 0.35F);
        if (v < 0.99F) return pal.core();
        return BladeVfxStyle.scale(pal.primary(), 0.4F);
    }

    // ------------------------------------------------------------------ 次元斩

    public static boolean renderJudgementCut(EntityJudgementCut cut, float partialTick, PoseStack pose,
            MultiBufferSource buffers) {
        if (cut.getClass() != EntityJudgementCut.class || !SlashArtVfxClient.enabled() || !BladeVfxTextures.ensure()) return false;
        if (com.tonywww.slashblade_sendims.client.bladevfx.VfxShaders.shadowPass()) return true;
        BladeVfxTable.Entry entry = entryOf(cut.getShooter(), cut.getColor(), BladeVfxStyle.VOID, 2);
        BladeVfxStyle.Palette pal = BladeVfxStyle.Palette.of(entry);
        int lifetime = Math.max(1, cut.getLifetime());
        float time = cut.tickCount + partialTick;
        float remain = Math.min(lifetime, Math.max(0, lifetime - time)) / lifetime;
        float life = (float) (1.0 - Math.pow(remain - 1, 4.0));
        float open = Mth.clamp(time / 3.0F, 0, 1);
        if (life <= 0.01F) return true;
        Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        Vector3f left = camera.getLeftVector(), up = camera.getUpVector();
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        float radius = 1.45F * (cut.getIsCritical() ? 1.15F : 1.0F) * (0.6F + 0.4F * open);
        float k = life * SenDimsConfig.BLADE_VFX_INTENSITY.get().floatValue();

        // 暗色球心（半透明）
        VertexConsumer alpha = buffers.getBuffer(BladeVfxTextures.atlasAlpha());
        billboard(alpha, m, n, left, up, 0, 0.0F, radius * 2.2F, BladeVfxTextures.DISC,
                BladeVfxStyle.scale(pal.secondary(), 0.55F), 0.7F * life, false);
        // 外圈光环、核心闪光与斩线（加色）
        VertexConsumer add = buffers.getBuffer(BladeVfxTextures.atlasAdd());
        float pulse = 1.0F + 0.06F * Mth.sin(time * 1.7F);
        billboard(add, m, n, left, up, 0, time * 0.05F, radius * 2.35F * pulse, BladeVfxTextures.SHOCK, pal.primary(), 0.9F * k, true);
        billboard(add, m, n, left, up, 0, -time * 0.08F, radius * 2.0F, BladeVfxTextures.RUNE_RING,
                BladeVfxStyle.mix(pal.primary(), 0xFFFFFF, 0.3F), 0.5F * k, true);
        billboard(add, m, n, left, up, 0, time * 0.3F, radius * (0.8F + 0.3F * Mth.sin(time * 2.3F)),
                BladeVfxTextures.FLARE, pal.flash(), 0.8F * k, true);
        RandomSource r = RandomSource.create(cut.getSeed() * 131L + (long) (time / 1.5F));
        int lines = cut.getIsCritical() ? 9 : 6;
        for (int i = 0; i < lines; i++) {
            Vec3 d = new Vec3(r.nextGaussian(), r.nextGaussian(), r.nextGaussian());
            if (d.lengthSqr() < 1.0E-6) continue;
            d = d.normalize();
            Vec3 off = new Vec3(r.nextGaussian(), r.nextGaussian(), r.nextGaussian()).scale(radius * 0.25);
            float len = radius * (1.4F + r.nextFloat() * 0.8F);
            Vec3 base = off.subtract(d.scale(len * 0.5));
            SaFx.axisQuad(add, m, n, base, d, len, 0.07F + r.nextFloat() * 0.05F, BladeVfxTextures.STREAK,
                    BladeVfxStyle.mix(pal.core(), pal.primary(), 0.3F), k * (0.6F + 0.4F * r.nextFloat()), false);
        }
        return true;
    }

    /** 朝向镜头的面片，(cx, cy, cz) 为相对当前姿态原点的偏移。 */
    private static void billboard(VertexConsumer out, Matrix4f m, Matrix3f n, Vector3f left, Vector3f up, float c,
            float rot, float size, int cell, int color, float k, boolean add) {
        float cs = Mth.cos(rot), sn = Mth.sin(rot);
        float h = size * 0.5F;
        float ax = (left.x() * cs + up.x() * sn) * h, ay = (left.y() * cs + up.y() * sn) * h, az = (left.z() * cs + up.z() * sn) * h;
        float bx = (-left.x() * sn + up.x() * cs) * h, by = (-left.y() * sn + up.y() * cs) * h, bz = (-left.z() * sn + up.z() * cs) * h;
        float u0 = BladeVfxTextures.u0(cell), v0 = BladeVfxTextures.v0(cell);
        float u1 = BladeVfxTextures.u1(cell), v1 = BladeVfxTextures.v1(cell);
        float[][] q = {{c - ax - bx, c - ay - by, c - az - bz, u0, v1}, {c + ax - bx, c + ay - by, c + az - bz, u1, v1},
                {c + ax + bx, c + ay + by, c + az + bz, u1, v0}, {c - ax + bx, c - ay + by, c - az + bz, u0, v0}};
        if (add) {
            for (int i = 0; i < 4; i++) VfxDraw.add(out, m, n, q[i][0], q[i][1], q[i][2], q[i][3], q[i][4], color, k);
            for (int i = 3; i >= 0; i--) VfxDraw.add(out, m, n, q[i][0], q[i][1], q[i][2], q[i][3], q[i][4], color, k);
        } else {
            for (int i = 0; i < 4; i++) VfxDraw.alpha(out, m, n, q[i][0], q[i][1], q[i][2], q[i][3], q[i][4], color, k);
        }
    }
}
