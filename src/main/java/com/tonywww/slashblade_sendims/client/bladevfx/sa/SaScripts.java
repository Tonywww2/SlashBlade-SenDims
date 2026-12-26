package com.tonywww.slashblade_sendims.client.bladevfx.sa;

import com.tonywww.slashblade_sendims.client.bladevfx.BladeHitClient;
import com.tonywww.slashblade_sendims.client.bladevfx.BladeTrailClient;
import com.tonywww.slashblade_sendims.client.bladevfx.BladeVfxScreen;
import com.tonywww.slashblade_sendims.client.bladevfx.BladeVfxShake;
import com.tonywww.slashblade_sendims.client.bladevfx.BladeVfxStyle;
import com.tonywww.slashblade_sendims.client.bladevfx.BladeVfxTextures;
import com.tonywww.slashblade_sendims.network.BladeHitVfxPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/**
 * 各 SA 的时间轴。样板阶段先做三个：幻影刃-纵（前期）、次元斩（前中期）、虚无刀界（三档繁简，后期按参考片段全套编排）。
 * 其余 SA 暂时保持原样，定调后按同样的组件铺开。
 */
public final class SaScripts {
    private static final Map<ResourceLocation, SaScript> SCRIPTS = new HashMap<>();

    static {
        SCRIPTS.put(ResourceLocation.fromNamespaceAndPath("slashblade", "drive_vertical"), new DriveVertical());
        SCRIPTS.put(ResourceLocation.fromNamespaceAndPath("slashblade", "judgement_cut"), new JudgementCut());
        SCRIPTS.put(ResourceLocation.fromNamespaceAndPath("slashblade", "void_slash"), new VoidSlash());
        EarlyArtScripts.addTo(SCRIPTS);
    }

    private SaScripts() {
    }

    public static SaScript get(ResourceLocation art) {
        return SCRIPTS.get(art);
    }

    /** 刀尖位置：取刚画过的刀身，看不到时用施放者前上方。 */
    static Vec3 bladeTip(SaInstance sa) {
        double[] pose = BladeTrailClient.bladePose(sa.user, 3);
        if (pose != null) return new Vec3(pose[3], pose[4], pose[5]);
        Entity e = sa.userEntity();
        if (e == null) return sa.origin.add(0, 1.2, 0);
        return e.getEyePosition().add(e.getLookAngle().scale(1.2));
    }

    // ------------------------------------------------------------------ 幻影刃-纵

    /** 前期：起手一闪，第 3 tick 放出幻影刃时正面爆闪、地面拖出刀痕；中后期加地面冲击环和余烬。 */
    static final class DriveVertical implements SaScript {
        @Override
        public BladeVfxStyle defaultStyle() {
            return BladeVfxStyle.STEEL;
        }

        @Override
        public int defaultTier() {
            return 1;
        }

        @Override
        public int duration(SaInstance sa) {
            return 20;
        }

        @Override
        public void tick(SaInstance sa, int t) {
            RandomSource r = sa.random;
            if (t == 1) {
                SaFx.star(bladeTip(sa), 1.4F, sa.pal.core(), 5, false, r);
            }
            if (t == 3) {
                Entity e = sa.userEntity();
                Vec3 eye = e == null ? sa.origin.add(0, 1.4, 0) : e.position().add(0, e.getEyeHeight() * 0.75, 0);
                Vec3 look = e == null ? sa.look : e.getLookAngle();
                Vec3 front = eye.add(look.scale(1.2));
                SaFx.flash(front, 2.0F, sa.pal.flash(), 5);
                SaFx.ring(front, 0.3F, 1.8F, sa.pal.primary(), 6, 0);
                SaFx.sparks(front, look, 7, 0.5F, 0.35F, sa.pal.spark(), r);
                Vec3 flat = sa.flatLook();
                Vec3 ground = (e == null ? sa.origin : e.position()).add(flat.scale(0.8));
                com.tonywww.slashblade_sendims.client.bladevfx.VfxParticles.P scar =
                        com.tonywww.slashblade_sendims.client.bladevfx.VfxParticles.make(BladeVfxTextures.STREAK, true,
                                com.tonywww.slashblade_sendims.client.bladevfx.VfxParticles.FLAT);
                scar.at(ground.x + flat.x * 3, ground.y + 0.05, ground.z + flat.z * 3);
                scar.axis(0, 1, 0);
                scar.rot = (float) Math.atan2(-flat.z, flat.x);
                scar.size(0.5F, 0.4F);
                scar.stretch = 14F;
                scar.color = sa.pal.primary();
                scar.life = 12;
                scar.fadePow = 1.1F;
                com.tonywww.slashblade_sendims.client.bladevfx.VfxParticles.spawn(scar);
                if (sa.mid()) {
                    SaFx.groundRing(e == null ? sa.origin : e.position(), 0.4F, 2.6F, sa.pal.primary(), 9, 0,
                            BladeVfxTextures.SHOCK, 0.7F);
                    SaFx.embers(front, 6, 0.8F, sa.pal.ember(), r);
                }
                if (sa.late() && sa.mine()) {
                    BladeVfxScreen.radial(3, 0.4F, front);
                    BladeVfxScreen.flash(4, 0.2F, sa.pal.flash(), front);
                }
                if (sa.mine()) BladeVfxShake.add(0.2F);
            }
        }
    }

    // ------------------------------------------------------------------ 次元斩

    /** 次元斩本体由 {@link SaEntityVisuals} 画；这里只做出刀前的刀光一闪和脚下的暗色涟漪。 */
    static final class JudgementCut implements SaScript {
        @Override
        public BladeVfxStyle defaultStyle() {
            return BladeVfxStyle.VOID;
        }

        @Override
        public int defaultTier() {
            return 2;
        }

        @Override
        public int duration(SaInstance sa) {
            return 30;
        }

        @Override
        public void tick(SaInstance sa, int t) {
            if (t == 1) {
                SaFx.star(bladeTip(sa), 1.8F, sa.pal.core(), 6, sa.mid(), sa.random);
                SaFx.groundRing(sa.userPos(0), 0.3F, 2.0F, BladeVfxStyle.scale(sa.pal.primary(), 0.6F), 10, 0,
                        BladeVfxTextures.SHOCK, 0.6F);
                if (sa.late()) SaFx.bokeh(sa.userPos(0), 6, 2.0F, sa.pal.primary(), sa.random, 14);
            }
        }
    }

    // ------------------------------------------------------------------ 虚无刀界

    /**
     * 虚无刀界：第 16 tick 挥出巨大斩击，斩击存留到约第 53 tick 时碎裂并造成伤害。
     * <ul>
     *   <li>前期：起手一闪；挥斩时正面爆闪；碎裂时闪光、冲击环、命中火花。</li>
     *   <li>中期：加脚下光盘、散景光点、较短的蓄力光刃、地面速度线，碎裂时一道光柱和余烬。</li>
     *   <li>后期（参考片段）：刀身喷出巨大的锯齿光刃并逐渐变长，脚下光盘与符环、阵阵冲击环和上浮的散景；
     *       挥斩前径向模糊，挥斩瞬间去色冲击帧、星芒爆闪、地面速度线和镜头震动；斩击存留期间闪烁；
     *       碎裂时反相冲击帧、白闪、通天光柱与周围细光柱、两道地面冲击波、尘土和大量余烬。</li>
     * </ul>
     */
    static final class VoidSlash implements SaScript {
        private static final int SWING = 16, BURST = 53;

        @Override
        public BladeVfxStyle defaultStyle() {
            return BladeVfxStyle.VOID;
        }

        @Override
        public int defaultTier() {
            return 2;
        }

        @Override
        public int duration(SaInstance sa) {
            return BURST + 20;
        }

        @Override
        public void tick(SaInstance sa, int t) {
            RandomSource r = sa.random;
            BladeVfxStyle.Palette pal = sa.pal;
            Vec3 feet = sa.userPos(0);
            if (t == 1) {
                SaFx.star(bladeTip(sa), 1.8F, pal.core(), 6, false, r);
                if (sa.mid()) {
                    SaFx.groundRing(feet, 0.6F, 2.6F, pal.primary(), 20, 0, BladeVfxTextures.DISC, 0.45F);
                    SaFx.bokeh(feet, sa.late() ? 16 : 8, 3.0F, pal.primary(), r, 24);
                }
                if (sa.late()) {
                    SaFx.groundRing(feet, 2.2F, 2.4F, BladeVfxStyle.mix(pal.primary(), 0xFFFFFF, 0.3F), 22, 0,
                            BladeVfxTextures.RUNE_RING, 0.7F);
                    SaFx.dust(feet, 6, 1.5F, BladeVfxStyle.scale(pal.secondary(), 0.9F), r);
                }
            }
            if (sa.late() && (t == 4 || t == 9 || t == 14)) {
                SaFx.groundRing(feet, 0.6F, 3.6F, pal.primary(), 8, 0, BladeVfxTextures.SHOCK, 0.6F);
            }
            if (sa.late() && t == SWING - 3 && sa.mine()) BladeVfxScreen.radial(4, 0.5F, feet.add(0, 1.5, 0));
            if (t == SWING) {
                Entity e = sa.userEntity();
                Vec3 look = e == null ? sa.look : e.getLookAngle();
                Vec3 center = (e == null ? sa.origin.add(0, 1.2, 0) : e.position().add(0, e.getEyeHeight() * 0.75, 0))
                        .add(look.scale(0.3));
                sa.mark = center;
                Vec3 front = center.add(look.scale(2.0));
                float big = sa.late() ? 1.8F : sa.mid() ? 1.35F : 1.0F;
                SaFx.flash(front, 2.6F * big, pal.flash(), 6);
                SaFx.star(front, 4.0F * big, BladeVfxStyle.mix(pal.flash(), 0xFFFFFF, 0.4F), 6, sa.mid(), r);
                if (sa.mid()) {
                    SaFx.speedLines(feet, sa.late() ? 26 : 14, 1.5F, BladeVfxStyle.mix(pal.primary(), 0xFFFFFF, 0.3F), r);
                    SaFx.ring(front, 0.5F, 3.5F * big, pal.primary(), 7, 0);
                }
                if (sa.late()) {
                    SaFx.groundRing(feet, 1.0F, 7.0F, pal.primary(), 12, 0, BladeVfxTextures.SHOCK, 0.8F);
                    SaFx.sparks(front, look, 20, 0.7F, 0.45F, pal.spark(), r);
                    if (sa.mine()) {
                        BladeVfxScreen.impact(3, 1.0F, 0.0F, front);
                        BladeVfxScreen.flash(6, 0.35F, pal.flash(), front);
                    }
                }
                if (sa.mine()) BladeVfxShake.add(sa.late() ? 0.7F : 0.35F);
            }
            if (sa.mid() && t > SWING && t < BURST && t % 3 == 0 && sa.mark != null) {
                for (int i = 0; i < (sa.late() ? 3 : 1); i++) {
                    double a = r.nextDouble() * Math.PI * 2;
                    Vec3 p = sa.mark.add(Math.cos(a) * (1.5 + r.nextDouble() * 2.0), (r.nextDouble() - 0.5) * 1.2,
                            Math.sin(a) * (1.5 + r.nextDouble() * 2.0));
                    SaFx.star(p, 0.7F + r.nextFloat() * 0.5F, pal.core(), 6, false, r);
                }
            }
            if (t == BURST) burst(sa, r, pal, sa.mark != null ? sa.mark : feet.add(0, 1.2, 0), feet);
        }

        private void burst(SaInstance sa, RandomSource r, BladeVfxStyle.Palette pal, Vec3 center, Vec3 feet) {
            float big = sa.late() ? 2.2F : sa.mid() ? 1.5F : 1.0F;
            SaFx.flash(center, 3.2F * big, pal.flash(), 7);
            SaFx.star(center, 5.0F * big, BladeVfxStyle.mix(pal.flash(), 0xFFFFFF, 0.5F), 7, sa.mid(), r);
            SaFx.ring(center, 0.5F, 3.5F * big, pal.primary(), 9, 0);
            BladeHitClient.burst(r, pal, center, new Vec3(0, 1, 0), BladeHitVfxPacket.SLASH_ART, 1.4F);
            if (sa.mid()) {
                Vec3 ground = new Vec3(center.x, feet.y, center.z);
                SaFx.pillar(ground, sa.late() ? 3.0F : 1.6F, sa.late() ? 42F : 14F, pal.primary(), sa.late() ? 22 : 14, 0);
                SaFx.groundRing(ground, 0.8F, sa.late() ? 10F : 6F, pal.primary(), 14, 0, BladeVfxTextures.SHOCK, 0.85F);
                SaFx.embers(center, sa.late() ? 30 : 12, 1.6F, pal.ember(), r);
            }
            if (sa.late()) {
                Vec3 ground = new Vec3(center.x, feet.y, center.z);
                SaFx.groundRing(ground, 0.8F, 13F, BladeVfxStyle.mix(pal.primary(), 0xFFFFFF, 0.3F), 16, 3,
                        BladeVfxTextures.SHOCK, 0.6F);
                for (int i = 0; i < 6; i++) {
                    double a = r.nextDouble() * Math.PI * 2, d = 1.5 + r.nextDouble() * 1.8;
                    SaFx.pillar(ground.add(Math.cos(a) * d, 0, Math.sin(a) * d), 0.4F + r.nextFloat() * 0.3F,
                            16F + r.nextFloat() * 10F, BladeVfxStyle.mix(pal.primary(), 0xFFFFFF, 0.4F), 12, 1 + r.nextInt(4));
                }
                SaFx.star(center.add(0, 2.5, 0), 12F, BladeVfxStyle.mix(pal.flash(), 0xFFFFFF, 0.6F), 6, true, r);
                SaFx.dust(ground, 14, 3.0F, BladeVfxStyle.scale(pal.secondary(), 0.9F), r);
                SaFx.speedLines(ground, 30, 2.0F, BladeVfxStyle.mix(pal.primary(), 0xFFFFFF, 0.4F), r);
                if (sa.mine()) {
                    BladeVfxScreen.impact(2, 1.0F, 0.6F, center);
                    BladeVfxScreen.flash(10, 0.6F, pal.flash(), center);
                    BladeVfxScreen.radial(6, 0.7F, center);
                }
            }
            if (sa.mine()) BladeVfxShake.add(sa.late() ? 1.0F : 0.5F);
        }

        @Override
        public void render(SaInstance sa, float t, Ctx ctx) {
            if (!sa.mid() || t > SWING + 3) return;
            // 蓄力光刃：沿刀身方向从刀尖附近长出
            double[] pose = BladeTrailClient.bladePose(sa.user, 3);
            Vec3 base, dir;
            if (pose != null) {
                base = new Vec3(pose[0], pose[1], pose[2]);
                Vec3 tip = new Vec3(pose[3], pose[4], pose[5]);
                dir = tip.subtract(base);
                if (dir.lengthSqr() < 1.0E-6) return;
                dir = dir.normalize();
            } else {
                Vec3 feet = sa.userPos(ctx.partialTick());
                base = feet.add(sa.flatLook().scale(0.4)).add(0, 1.6, 0);
                dir = new Vec3(0, 1, 0);
            }
            float grow = smooth(t / 12.0F);
            float collapse = t <= SWING ? 1.0F : 1.0F - (t - SWING) / 3.0F;
            float length = (sa.late() ? 7.5F : 3.5F) * grow;
            float width = (sa.late() ? 1.7F : 0.9F) * (0.6F + 0.4F * grow);
            SaFx.energyBlade(ctx, base, dir, length, width, sa.pal, Mth.clamp(collapse, 0, 1) * (0.5F + 0.5F * grow), t);
        }

        private static float smooth(float k) {
            k = Mth.clamp(k, 0, 1);
            return k * k * (3 - 2 * k);
        }
    }
}
