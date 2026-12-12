package com.tonywww.slashblade_sendims.client.bladevfx;

import com.tonywww.slashblade_sendims.bladevfx.BladeVfxTable;
import com.tonywww.slashblade_sendims.config.SenDimsConfig;
import com.tonywww.slashblade_sendims.network.BladeHitVfxPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import static com.tonywww.slashblade_sendims.client.bladevfx.BladeVfxTextures.*;
import static com.tonywww.slashblade_sendims.client.bladevfx.VfxParticles.*;

/**
 * 命中反馈：接触点一团加色闪光（参考视频里黄白色的爆闪）、十字星芒、沿打击方向飞散的火花、
 * 慢慢上飘的余烬，再按风格加点缀（樱瓣、冰晶、电弧、血滴、烟……）。暴击和连段收尾更大，并加冲击环。
 * 一次打中很多目标时按目标数缩减粒子。
 */
public final class BladeHitClient {
    private BladeHitClient() {
    }

    public static void accept(BladeHitVfxPacket packet) {
        if (!BladeVfxTable.enabled() || !SenDimsConfig.BLADE_VFX_HITS.get()) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || !BladeVfxTextures.ensure()) return;
        Entity user = level.getEntity(packet.user());
        BladeVfxTable.Entry entry = user == null ? null : BladeVfxTable.lookup(user);
        if (entry == null) return;
        BladeVfxStyle.Palette pal = BladeVfxStyle.Palette.of(entry);
        int n = packet.targets().length;
        float scale = n <= 3 ? 1.0F : Math.max(0.3F, 1.7F / Mth.sqrt(n));
        Vec3 eye = user.getEyePosition();
        Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
        double max = SenDimsConfig.BLADE_VFX_MAX_DISTANCE.get();
        for (int i = 0; i < n; i++) {
            Entity target = level.getEntity(packet.targets()[i]);
            Vec3 point;
            Vec3 blow;
            if (target != null) {
                AABB box = target.getBoundingBox();
                Vec3 center = box.getCenter();
                Vec3 toUser = eye.subtract(center);
                double len = toUser.length();
                toUser = len < 1.0E-4 ? new Vec3(0, 0, 1) : toUser.scale(1.0 / len);
                double reach = Math.min(Math.min(box.getXsize(), box.getZsize()) * 0.5, 0.7);
                point = center.add(toUser.scale(reach));
                blow = toUser.scale(-1);
            } else {
                point = new Vec3(packet.points()[i * 3], packet.points()[i * 3 + 1], packet.points()[i * 3 + 2]);
                Vec3 d = point.subtract(eye);
                blow = d.lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : d.normalize();
            }
            if (point.distanceToSqr(cam) > max * max) continue;
            burst(level.random, pal, point, blow, packet.flags(), scale);
        }
        if (mc.player != null && user == mc.player) {
            int f = packet.flags();
            if ((f & BladeHitVfxPacket.SLASH_ART) != 0) BladeVfxShake.add(0.55F);
            else if ((f & BladeHitVfxPacket.FINISHER) != 0) BladeVfxShake.add(0.45F);
            else if ((f & BladeHitVfxPacket.CRIT) != 0) BladeVfxShake.add(0.3F);
        }
    }

    /** 一处命中的全部粒子。也给 SA 的命中点用。 */
    public static void burst(RandomSource r, BladeVfxStyle.Palette pal, Vec3 p, Vec3 blow, int flags, float scale) {
        boolean crit = (flags & BladeHitVfxPacket.CRIT) != 0;
        boolean fin = (flags & BladeHitVfxPacket.FINISHER) != 0;
        boolean sa = (flags & BladeHitVfxPacket.SLASH_ART) != 0;
        float big = (crit ? 1.35F : 1.0F) * (fin ? 1.2F : 1.0F) * (sa ? 1.15F : 1.0F);
        double jx = (r.nextDouble() - 0.5) * 0.25, jy = (r.nextDouble() - 0.5) * 0.25, jz = (r.nextDouble() - 0.5) * 0.25;
        Vec3 at = p.add(jx, jy, jz);
        BladeVfxVariation var = pal.var();

        // 闪光：外圈颜色、内圈白
        P flash = make(FLASH, true, BILLBOARD).at(at).size(0.7F * big * scale + 0.3F, 1.6F * big * scale + 0.4F);
        flash.color = pal.flash();
        flash.life = 5;
        flash.fadePow = 1.6F;
        spawn(flash);
        P hot = make(FLASH, true, BILLBOARD).at(at).size(0.35F * big, 0.7F * big);
        hot.color = 0xFFFFFF;
        hot.life = 3;
        hot.alpha = 0.9F;
        spawn(hot);
        // 星芒
        P star = make(crit || fin ? FLARE : STAR, true, BILLBOARD).at(at).size(1.3F * big * scale + 0.4F, 2.2F * big * scale + 0.5F);
        star.color = BladeVfxStyle.mix(pal.flash(), 0xFFFFFF, 0.35F);
        star.rot = r.nextFloat() * Mth.TWO_PI;
        star.life = 4;
        star.alpha = 0.85F;
        spawn(star);

        // 火花
        int sparks = Math.round((6 + (crit ? 5 : 0) + (fin ? 4 : 0) + (sa ? 3 : 0)) * scale * var.sparkBias());
        for (int i = 0; i < sparks; i++) {
            Vec3 d = scatter(r, blow, var.sparkSpread());
            double speed = 0.22 + r.nextDouble() * 0.45 * big;
            P s = make(SPARK, true, VELOCITY).at(at).vel(d.x * speed, d.y * speed + 0.05, d.z * speed);
            s.size(0.06F + r.nextFloat() * 0.03F, 0.03F);
            s.stretch = 2.5F;
            s.color = r.nextFloat() < 0.3F ? BladeVfxStyle.mix(pal.spark(), 0xFFFFFF, 0.5F) : pal.spark();
            s.gravity = 0.035F;
            s.drag = 0.84F;
            s.life = 6 + r.nextInt(6);
            s.fadePow = 1.2F;
            spawn(s);
        }
        // 余烬
        int embers = Math.round((2 + r.nextInt(3) + (fin ? 2 : 0)) * scale);
        for (int i = 0; i < embers; i++) {
            P e = make(DOT, true, BILLBOARD).at(at.add((r.nextDouble() - 0.5) * 0.5, (r.nextDouble() - 0.5) * 0.5,
                    (r.nextDouble() - 0.5) * 0.5));
            e.vel((r.nextDouble() - 0.5) * 0.04, 0.015 + r.nextDouble() * 0.03, (r.nextDouble() - 0.5) * 0.04);
            e.size(0.07F + r.nextFloat() * 0.04F, 0.03F);
            e.color = pal.ember();
            e.gravity = -0.0015F;
            e.drag = 0.96F;
            e.life = 18 + r.nextInt(16);
            e.flicker = 0.5F;
            e.fadeIn = 0.1F;
            e.fadePow = 1.0F;
            spawn(e);
        }
        // 冲击环
        if (crit || fin || sa) {
            P ring = make(RING, true, BILLBOARD).at(at).size(0.4F, 2.4F * big * scale + 0.4F);
            ring.color = pal.primary();
            ring.life = 6;
            ring.alpha = 0.8F;
            ring.fadePow = 1.3F;
            spawn(ring);
        }
        accent(r, pal, at, blow, scale * (fin || crit ? 1.3F : 1.0F));
    }

    /** 风格点缀。 */
    private static void accent(RandomSource r, BladeVfxStyle.Palette pal, Vec3 at, Vec3 blow, float scale) {
        int n;
        switch (pal.style().accent) {
            case PETALS, LEAVES -> {
                n = Math.round(5 * scale);
                boolean leaf = pal.style().accent == BladeVfxStyle.Accent.LEAVES;
                for (int i = 0; i < n; i++) {
                    Vec3 d = scatter(r, blow, 0.9F);
                    double sp = 0.06 + r.nextDouble() * 0.12;
                    P q = make(leaf ? LEAF : PETAL, false, BILLBOARD).at(at).vel(d.x * sp, d.y * sp + 0.06, d.z * sp);
                    q.size(0.16F + r.nextFloat() * 0.08F, 0.14F);
                    q.color = BladeVfxStyle.mix(pal.primary(), 0xFFFFFF, r.nextFloat() * 0.35F);
                    q.gravity = 0.006F;
                    q.drag = 0.93F;
                    q.rot = r.nextFloat() * Mth.TWO_PI;
                    q.spin = (r.nextFloat() - 0.5F) * 0.5F;
                    q.life = 26 + r.nextInt(16);
                    q.alpha = 0.95F;
                    q.fadePow = 1.2F;
                    spawn(q);
                }
            }
            case SHARDS -> {
                n = Math.round(5 * scale);
                for (int i = 0; i < n; i++) {
                    Vec3 d = scatter(r, blow, 0.8F);
                    double sp = 0.15 + r.nextDouble() * 0.25;
                    P q = make(SHARD, true, BILLBOARD).at(at).vel(d.x * sp, d.y * sp + 0.08, d.z * sp);
                    q.size(0.2F + r.nextFloat() * 0.12F, 0.12F);
                    q.color = BladeVfxStyle.mix(pal.primary(), 0xFFFFFF, 0.4F);
                    q.gravity = 0.04F;
                    q.drag = 0.9F;
                    q.rot = r.nextFloat() * Mth.TWO_PI;
                    q.spin = (r.nextFloat() - 0.5F) * 0.6F;
                    q.life = 12 + r.nextInt(6);
                    spawn(q);
                }
            }
            case ARCS -> {
                n = Math.max(1, Math.round(3 * scale));
                for (int i = 0; i < n; i++) {
                    Vec3 d = scatter(r, blow, 1.0F).scale(0.6 + r.nextDouble() * 0.8);
                    P q = make(STREAK, true, ARC).at(at).size(0.08F, 0.05F);
                    q.ax = (float) d.x;
                    q.ay = (float) d.y;
                    q.az = (float) d.z;
                    q.color = BladeVfxStyle.mix(pal.primary(), 0xFFFFFF, 0.5F);
                    q.life = 3 + r.nextInt(2);
                    q.delay = r.nextInt(3);
                    q.fadePow = 0.6F;
                    spawn(q);
                }
            }
            case DROPLETS -> {
                n = Math.round(6 * scale);
                int c = pal.style() == BladeVfxStyle.BLOOD ? BladeVfxStyle.mix(pal.secondary(), pal.primary(), 0.5F)
                        : BladeVfxStyle.mix(pal.primary(), 0xFFFFFF, 0.2F);
                for (int i = 0; i < n; i++) {
                    Vec3 d = scatter(r, blow, 0.7F);
                    double sp = 0.18 + r.nextDouble() * 0.25;
                    P q = make(DOT, false, VELOCITY).at(at).vel(d.x * sp, d.y * sp + 0.1, d.z * sp);
                    q.size(0.09F + r.nextFloat() * 0.05F, 0.06F);
                    q.stretch = 1.6F;
                    q.color = c;
                    q.gravity = 0.05F;
                    q.drag = 0.95F;
                    q.life = 12 + r.nextInt(8);
                    q.alpha = 0.9F;
                    q.fadePow = 0.8F;
                    spawn(q);
                }
            }
            case SMOKE -> {
                n = Math.max(1, Math.round(3 * scale));
                for (int i = 0; i < n; i++) {
                    P q = make(SMOKE, false, BILLBOARD).at(at.add((r.nextDouble() - 0.5) * 0.4, (r.nextDouble() - 0.5) * 0.4,
                            (r.nextDouble() - 0.5) * 0.4));
                    q.vel(blow.x * 0.03 + (r.nextDouble() - 0.5) * 0.02, 0.02 + r.nextDouble() * 0.02, blow.z * 0.03);
                    q.size(0.45F, 1.3F + r.nextFloat() * 0.5F);
                    q.color = BladeVfxStyle.scale(pal.secondary(), 0.8F);
                    q.rot = r.nextFloat() * Mth.TWO_PI;
                    q.spin = (r.nextFloat() - 0.5F) * 0.08F;
                    q.drag = 0.93F;
                    q.life = 18 + r.nextInt(10);
                    q.alpha = 0.5F;
                    q.fadeIn = 0.15F;
                    q.fadePow = 1.0F;
                    spawn(q);
                }
            }
            case GLINTS -> {
                n = Math.round(4 * scale);
                for (int i = 0; i < n; i++) {
                    Vec3 o = scatter(r, blow, 1.0F).scale(0.3 + r.nextDouble() * 0.6);
                    P q = make(GLINT, true, BILLBOARD).at(at.add(o)).size(0.45F + r.nextFloat() * 0.25F, 0.1F);
                    q.color = BladeVfxStyle.mix(pal.core(), pal.primary(), 0.3F);
                    q.life = 8 + r.nextInt(6);
                    q.delay = r.nextInt(4);
                    q.fadePow = 1.0F;
                    spawn(q);
                }
            }
            case WISPS -> {
                n = Math.round(4 * scale);
                for (int i = 0; i < n; i++) {
                    Vec3 o = scatter(r, blow, 1.0F).scale(0.2 + r.nextDouble() * 0.4);
                    P q = make(WISP, true, BILLBOARD).at(at.add(o)).vel(o.x * 0.05, 0.035 + r.nextDouble() * 0.03, o.z * 0.05);
                    q.size(0.4F + r.nextFloat() * 0.2F, 0.15F);
                    q.color = pal.primary();
                    q.life = 14 + r.nextInt(8);
                    q.flicker = 0.35F;
                    q.drag = 0.95F;
                    spawn(q);
                }
            }
            case STREAKS -> {
                n = Math.round(4 * scale);
                for (int i = 0; i < n; i++) {
                    Vec3 side = scatter(r, blow, 1.0F).cross(blow);
                    Vec3 o = side.lengthSqr() < 1.0E-6 ? Vec3.ZERO : side.normalize().scale((r.nextDouble() - 0.5) * 0.9);
                    P q = make(STREAK, true, AXIS).at(at.add(o)).size(0.08F, 0.05F);
                    q.axis((float) blow.x, (float) blow.y, (float) blow.z);
                    q.stretch = 14F + r.nextFloat() * 8F;
                    q.vel(blow.x * 0.3, blow.y * 0.3, blow.z * 0.3);
                    q.color = pal.primary();
                    q.life = 6;
                    q.drag = 0.85F;
                    spawn(q);
                }
            }
            case RIPPLES -> {
                P q = make(SHOCK, true, BILLBOARD).at(at).size(0.3F, 2.0F * scale + 0.4F);
                q.color = pal.primary();
                q.life = 8;
                q.alpha = 0.75F;
                spawn(q);
                P dark = make(DISC, false, BILLBOARD).at(at).size(0.2F, 0.9F * scale + 0.2F);
                dark.color = pal.secondary();
                dark.life = 7;
                dark.alpha = 0.55F;
                spawn(dark);
            }
            case EMBERS -> {
                n = Math.round(4 * scale);
                for (int i = 0; i < n; i++) {
                    Vec3 d = scatter(r, blow, 0.9F);
                    double sp = 0.08 + r.nextDouble() * 0.12;
                    P e = make(DOT, true, BILLBOARD).at(at).vel(d.x * sp, d.y * sp + 0.05, d.z * sp);
                    e.size(0.09F, 0.04F);
                    e.color = r.nextBoolean() ? pal.ember() : pal.spark();
                    e.gravity = -0.002F;
                    e.drag = 0.9F;
                    e.life = 20 + r.nextInt(14);
                    e.flicker = 0.6F;
                    spawn(e);
                }
            }
            case SPARKS -> {
                n = Math.round(5 * scale);
                for (int i = 0; i < n; i++) {
                    Vec3 d = scatter(r, blow, 0.6F);
                    double sp = 0.4 + r.nextDouble() * 0.4;
                    P s = make(SPARK, true, VELOCITY).at(at).vel(d.x * sp, d.y * sp, d.z * sp);
                    s.size(0.05F, 0.02F);
                    s.stretch = 3.5F;
                    s.color = BladeVfxStyle.mix(pal.primary(), 0xFFFFFF, 0.5F);
                    s.drag = 0.8F;
                    s.life = 5 + r.nextInt(3);
                    spawn(s);
                }
            }
        }
    }

    /** 以打击方向为中心的随机方向；spread 为 1 时接近整个半球。 */
    static Vec3 scatter(RandomSource r, Vec3 blow, float spread) {
        double x = r.nextGaussian(), y = r.nextGaussian(), z = r.nextGaussian();
        double l = Math.sqrt(x * x + y * y + z * z);
        if (l < 1.0E-6) return blow;
        Vec3 rand = new Vec3(x / l, y / l, z / l);
        if (rand.dot(blow) < 0) rand = rand.scale(-1);
        Vec3 d = blow.scale(1.0 - spread).add(rand.scale(spread));
        double dl = d.length();
        return dl < 1.0E-6 ? blow : d.scale(1.0 / dl);
    }
}
