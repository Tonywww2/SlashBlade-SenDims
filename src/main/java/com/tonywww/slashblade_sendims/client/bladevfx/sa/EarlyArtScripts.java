package com.tonywww.slashblade_sendims.client.bladevfx.sa;

import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.client.bladevfx.ArtCanvas;
import com.tonywww.slashblade_sendims.client.bladevfx.ArtCanvas.Pen;
import com.tonywww.slashblade_sendims.client.bladevfx.BladeVfxScreen;
import com.tonywww.slashblade_sendims.client.bladevfx.BladeVfxShake;
import com.tonywww.slashblade_sendims.client.bladevfx.BladeVfxStyle;
import com.tonywww.slashblade_sendims.client.bladevfx.BladeVfxTextures;
import com.tonywww.slashblade_sendims.client.bladevfx.VfxParticles;
import com.tonywww.slashblade_sendims.sa.EarlyBladeArts;
import it.unimi.dsi.fastutil.longs.Long2DoubleOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector3f;

import java.util.Map;

import static com.tonywww.slashblade_sendims.client.bladevfx.ArtCanvas.*;

/**
 * 早期刀 11 个剑技的画面。时间点与 {@link EarlyBladeArts} 的伤害一一对应，位置全部由时间直接算出，不留状态。
 * <p>
 * 画法以「像场景里本来就有的东西」为准：能用原版贴图和粒子的就用原版（幽匿、灵魂火、雨、月亮、方块碎屑），
 * 自己画的实物与方块贴图同样的像素密度、受环境光照，地面上的东西逐格落在方块顶面，发光只作点缀。
 */
final class EarlyArtScripts {
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final int WHITE = 0xFFFFFF;
    private static final ResourceLocation SCULK = new ResourceLocation("block/sculk"), SCULK_VEIN = new ResourceLocation("block/sculk_vein");
    private static final ResourceLocation[] SOUL_FIRE = {new ResourceLocation("block/soul_fire_0"), new ResourceLocation("block/soul_fire_1")};
    private static final RenderType RAIN = ArtCanvas.lit("rain", new ResourceLocation("textures/environment/rain.png"));

    private EarlyArtScripts() {
    }

    static void addTo(Map<ResourceLocation, SaScript> scripts) {
        put(scripts, "sculk_echo", new SculkEcho());
        put(scripts, "five_petal_plum", new FivePetalPlum());
        put(scripts, "yuzuki_drive", new YuzukiDrive());
        put(scripts, "faded_twofold", new FadedTwofold());
        put(scripts, "ginkgo_fall", new GinkgoFall());
        put(scripts, "orochi_bite", new OrochiBite());
        put(scripts, "ghost_wail", new GhostWail());
        put(scripts, "crow_feathers", new CrowFeathers());
        put(scripts, "feather_hit", new FeatherHit());
        put(scripts, "gathering_clouds", new GatheringClouds());
        put(scripts, "fox_fire", new FoxFire());
        put(scripts, "fox_fire_fly", new FoxFireFly());
        put(scripts, "evolution", new Evolution());
    }

    private static void put(Map<ResourceLocation, SaScript> scripts, String name, SaScript script) {
        scripts.put(SenDims.prefix(EarlyBladeArts.VFX + name), script);
    }

    /** 逐帧用画布图案画的剑技。 */
    private abstract static class Art implements SaScript {
        private final BladeVfxStyle style;
        private final int tier, ticks;

        Art(BladeVfxStyle style, int tier, int ticks) {
            this.style = style;
            this.tier = tier;
            this.ticks = ticks;
        }

        @Override
        public final BladeVfxStyle defaultStyle() {
            return style;
        }

        @Override
        public final int defaultTier() {
            return tier;
        }

        @Override
        public final int duration(SaInstance sa) {
            return ticks;
        }

        @Override
        public void tick(SaInstance sa, int t) {
        }

        @Override
        public final void render(SaInstance sa, float t, Ctx ctx) {
            Pen pen = ArtCanvas.pen(ctx);
            if (pen != null) draw(sa, t, pen, ctx.partialTick());
        }

        abstract void draw(SaInstance sa, float t, Pen pen, float partial);
    }

    // ---------------------------------------------------------------- 时间与位置

    private static float clamp(double k) {
        return (float) Mth.clamp(k, 0.0, 1.0);
    }

    private static float smooth(double k) {
        float x = clamp(k);
        return x * x * (3 - 2 * x);
    }

    /** 先快后慢。 */
    private static float out(double k) {
        float x = 1 - clamp(k);
        return 1 - x * x * x;
    }

    /** 在 from 出现（in 个 tick 内淡入），到 to 为止用 off 个 tick 淡出。 */
    private static float show(float t, float from, float in, float to, float off) {
        return clamp((t - from) / in) * clamp((to - t) / off);
    }

    /** 固定的伪随机数，同一次施放每帧相同。 */
    private static double rnd(SaInstance sa, int a, int b) {
        long h = (sa.user * 31L + sa.start) * 0x9E3779B97F4A7C15L + a * 0xC2B2AE3D27D4EB4FL + b * 0x165667B19E3779F9L;
        h = (h ^ (h >>> 31)) * 0xBF58476D1CE4E5B9L;
        return ((h ^ (h >>> 29)) & 0xFFFFFFL) / (double) 0x1000000L;
    }

    private static double eye(SaInstance sa) {
        Entity e = sa.userEntity();
        return (e == null ? 1.62 : e.getEyeHeight()) * 0.75;
    }

    /** 起手时视线前方 distance 格、胸口高度，与服务端 front 相同。 */
    private static Vec3 front(SaInstance sa, double distance) {
        return sa.origin.add(0, eye(sa), 0).add(sa.look.scale(distance));
    }

    private static Vec3 right(Vec3 forward) {
        Vec3 r = forward.cross(UP);
        return r.lengthSqr() < 1.0E-6 ? new Vec3(1, 0, 0) : r.normalize();
    }

    private static Vec3 center(Entity e, float partial) {
        return e.getPosition(partial).add(0, e.getBbHeight() * 0.5, 0);
    }

    /** 脚下的地面，悬空时往下找 6 格。 */
    private static Vec3 floor(SaInstance sa, Vec3 at) {
        Entity e = sa.userEntity();
        if (e == null) return at;
        Vec3 from = at.add(0, 0.6, 0);
        return e.level().clip(new ClipContext(from, from.add(0, -6.6, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e)).getLocation();
    }

    /** 起手方向前方 distance 格、离地 height 格；中间有方块就停在方块前。 */
    private static Vec3 ahead(SaInstance sa, double distance, double height) {
        Vec3 eye = sa.origin.add(0, 1.6, 0), to = sa.origin.add(sa.flatLook().scale(distance)).add(0, height, 0);
        Entity e = sa.userEntity();
        if (e == null) return to;
        Vec3 hit = e.level().clip(new ClipContext(eye, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e)).getLocation();
        return hit.equals(to) ? to : eye.lerp(hit, 0.85);
    }

    /** 目标脚下；没有目标时用起手方向前方 distance 格。 */
    private static Vec3 foot(SaInstance sa, float partial, double distance) {
        Entity target = sa.targetEntity();
        return target != null ? target.getPosition(partial) : sa.origin.add(sa.flatLook().scale(distance));
    }

    private static Vec3 bezier(Vec3 a, Vec3 b, Vec3 c, double k) {
        double j = 1 - k;
        return a.scale(j * j).add(b.scale(2 * j * k)).add(c.scale(k * k));
    }

    private static double rad(double degrees) {
        return Math.toRadians(degrees);
    }

    /** 绕 axis 转 angle。 */
    private static Vec3 turn(Vec3 v, Vec3 axis, double angle) {
        double c = Math.cos(angle), s = Math.sin(angle);
        return v.scale(c).add(axis.cross(v).scale(s)).add(axis.scale(axis.dot(v) * (1 - c)));
    }

    // ---------------------------------------------------------------- 地形

    /** 地面高度，同一 tick 内只查一次方块。 */
    private static final Long2DoubleOpenHashMap TOPS = new Long2DoubleOpenHashMap();
    private static long topsTick;

    /** (x, z) 这一列在 y 附近的方块顶面；找不到（悬空或在墙里）返回 NaN。 */
    private static double top(ClientLevel level, int x, int z, double y) {
        if (topsTick != level.getGameTime()) {
            topsTick = level.getGameTime();
            TOPS.clear();
        }
        int high = Mth.floor(y + 1.3);
        return TOPS.computeIfAbsent(BlockPos.asLong(x, high, z), key -> {
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int i = high; i > high - 4; i--) {
                VoxelShape shape = level.getBlockState(pos.set(x, i, z)).getCollisionShape(level, pos);
                if (!shape.isEmpty()) return i == high ? Double.NaN : i + shape.max(Direction.Axis.Y);
            }
            return Double.NaN;
        });
    }

    private interface Column {
        void draw(int x, int z, double top, double distance);
    }

    /** 以 at 为圆心、radius 为半径，逐格取地面。 */
    private static void columns(Vec3 at, double radius, Column column) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        for (int x = Mth.floor(at.x - radius); x <= Mth.floor(at.x + radius); x++) for (int z = Mth.floor(at.z - radius); z <= Mth.floor(at.z + radius); z++) {
            double distance = Math.sqrt(Mth.square(x + 0.5 - at.x) + Mth.square(z + 0.5 - at.z));
            if (distance > radius + 0.71) continue;
            double top = top(level, x, z, at.y);
            if (!Double.isNaN(top)) column.draw(x, z, top, distance);
        }
    }

    /** 把当前图案贴着地形铺开，高低不平时逐格落在方块顶面。 */
    private static void carpet(Pen pen, Vec3 at, double size, int rgb, float k) {
        if (k <= 0.01F || size <= 0.05) return;
        double x0 = at.x - size / 2, z0 = at.z - size / 2;
        columns(at, size / 2, (x, z, top, distance) -> {
            double a = Math.max(x, x0), b = Math.min(x + 1, x0 + size), c = Math.max(z, z0), d = Math.min(z + 1, z0 + size);
            if (a < b && c < d) pen.patch(a, c, b, d, top + 0.02, (a - x0) / size, (c - z0) / size, (b - x0) / size, (d - z0) / size, rgb, k);
        });
    }

    /** 贴地扩散的一圈，age 从 0 走到 life。 */
    private static void wave(Pen pen, Vec3 at, double from, double to, float age, float life, int color, float k) {
        if (age < 0 || age >= life) return;
        pen.add(RING);
        carpet(pen, at, 2.27 * Mth.lerp(out(age / life), from, to), color, k * (1 - age / life));
    }

    // ---------------------------------------------------------------- 粒子

    private static void shake(SaInstance sa, float amount) {
        if (sa.mine()) BladeVfxShake.add(amount);
    }

    /** 原版粒子：在 at 周围 spread 格内出现，往外散开 speed，往上 lift。 */
    private static void puff(ParticleOptions particle, Vec3 at, int n, double spread, double speed, double lift, RandomSource r) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        for (int i = 0; i < n; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = Math.sqrt(r.nextDouble()), x = Math.cos(a) * d, z = Math.sin(a) * d;
            level.addParticle(particle, at.x + x * spread, at.y + (r.nextDouble() - 0.3) * spread * 0.4, at.z + z * spread,
                    x * speed, lift * (0.5 + r.nextDouble()), z * speed);
        }
    }

    /** 带起 at 脚下方块的碎屑。 */
    private static void dust(SaInstance sa, Vec3 at, int n, double spread, double lift) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        Vec3 ground = floor(sa, at);
        BlockPos pos = BlockPos.containing(ground.x, ground.y - 0.1, ground.z);
        BlockState state = level.getBlockState(pos);
        if (!state.isAir()) puff(new BlockParticleOption(ParticleTypes.BLOCK, state).setPos(pos), ground.add(0, 0.15, 0), n, spread, 0.12, lift, sa.random);
    }

    private static void debris(int cell, boolean additive, Vec3 at, RandomSource r, int n, float speed, float size, int color, int life, float gravity) {
        for (int i = 0; i < n; i++) {
            VfxParticles.P p = VfxParticles.make(cell, additive, VfxParticles.BILLBOARD).at(at)
                    .vel((r.nextDouble() - 0.5) * 2 * speed, r.nextDouble() * speed, (r.nextDouble() - 0.5) * 2 * speed)
                    .size(size * (0.7F + 0.6F * r.nextFloat()), size * 0.5F);
            p.color = color;
            p.life = life + r.nextInt(6);
            p.rot = r.nextFloat() * Mth.TWO_PI;
            p.spin = (r.nextFloat() - 0.5F) * 0.5F;
            p.gravity = gravity;
            p.drag = 0.92F;
            p.fadePow = 1.0F;
            VfxParticles.spawn(p);
        }
    }

    // ---------------------------------------------------------------- 幽匿回响

    /** 刀痕像一道长出幽匿的裂口悬在原地；每次回响，脚下的幽匿就再往外长一圈，幽魂从里面冒出来。 */
    private static final class SculkEcho extends Art {
        SculkEcho() {
            super(BladeVfxStyle.SHADOW, 1, 52);
        }

        @Override
        public void tick(SaInstance sa, int t) {
            if (t == 0) sa.mark = floor(sa, sa.origin.add(sa.flatLook().scale(1.9)));
            if (t != 3 && t != 19 && t != 35) return;
            int n = (t - 3) / 16;
            puff(ParticleTypes.SCULK_CHARGE_POP, front(sa, 1.9), 5 + 3 * n, 1.0 + 0.4 * n, 0.05, 0.02, sa.random);
            puff(ParticleTypes.SCULK_SOUL, sa.mark.add(0, 0.2, 0), 2 + n, 1.0 + 0.5 * n, 0.01, 0.05, sa.random);
            dust(sa, sa.mark, 8 + 4 * n, 1.1 + 0.5 * n, 0.14);
            shake(sa, t == 3 ? 0.2F : 0.35F);
        }

        @Override
        void draw(SaInstance sa, float t, Pen pen, float partial) {
            float fade = clamp((52 - t) / 12);
            if (sa.mark != null) {
                double radius = 1.6 * out((t - 3) / 9) + 1.1 * out((t - 19) / 9) + 1.0 * out((t - 35) / 9);
                for (int part = 0; part < 2; part++) {
                    boolean full = part == 0;
                    pen.tile(full ? SCULK : SCULK_VEIN);
                    columns(sa.mark, radius + 0.3, (x, z, top, distance) -> {
                        // 每格快慢不一地长出来，也快慢不一地退掉
                        double edge = radius + 0.9 * (rnd(sa, x, z) - 0.5) - distance;
                        float k = clamp(edge / 0.4) * clamp(fade * 1.8 - rnd(sa, z, x) * 0.8);
                        if (k > 0.02F && full == edge > 0.95) pen.lit(new Vec3(x + 0.5, top + 0.5, z + 0.5)).patch(x, z, x + 1, z + 1, top + 0.012, 0, 0, 1, 1, WHITE, k);
                    });
                }
            }
            Vec3 c = sa.origin.add(0, eye(sa), 0), f = sa.flatLook(), r = right(f);
            Vec3 x = r.scale(Math.cos(0.2)).add(UP.scale(Math.sin(0.2)));
            float shown = show(t, 3, 1.5F, 50, 10);
            double to = Mth.lerp(out((t - 3) / 2), rad(20), rad(166)), open = 0.35 + 0.65 * clamp((50 - t) / 8);
            Vec3 lift = UP.scale(0.80 * open), base = c.subtract(lift.scale(0.5));
            pen.lit(c.add(f)).alpha(SCAR).arc(base, x, f, 2.1 - 0.3 * open, 2.1 + 0.3 * open, lift, rad(14), to, 0, 1, 0, 26, WHITE, shown);
            pen.add(SCAR).arc(base, x, f, 2.1 - 0.3 * open, 2.1 + 0.3 * open, lift, rad(14), to, 0, 1, 0, 26, WHITE, shown * 0.35F);
            for (int n = 0; n < 3; n++) {
                float age = t - (3 + 16 * n);
                if (age < 0 || age > 10) continue;
                double grow = out(age / 9);
                pen.add(SLASH).arc(c.add(0, -0.35, 0), x, f, 1.3 + grow * (0.5 + n * 0.8), 2.6 + grow * (0.5 + n), UP.scale(0.45), rad(10), rad(170), 0, 1, 0.1F, 26, 0x24807E, 0.6F * (1 - age / 10));
                if (sa.mark == null) continue;
                pen.add(ECHO);
                carpet(pen, sa.mark, (1.8 + n) * 2.5 * grow, WHITE, 0.55F * (1 - age / 10));
            }
        }
    }

    // ---------------------------------------------------------------- 五瓣梅

    /** 每一刀长出一瓣，第五刀后花蕊绽开；花瓣随后散落，飘到地上才慢慢消失。 */
    private static final class FivePetalPlum extends Art {
        FivePetalPlum() {
            super(BladeVfxStyle.MOON, 1, 48);
        }

        private static Vec3 heart(SaInstance sa) {
            return front(sa, 2.2).add(0, 0.2, 0);
        }

        private static Vec3 petal(SaInstance sa, int i, double spin) {
            Vec3 r = right(sa.look), u = r.cross(sa.look);
            double a = rad(90 + 72 * i) + spin;
            return r.scale(Math.cos(a)).add(u.scale(Math.sin(a)));
        }

        @Override
        public void tick(SaInstance sa, int t) {
            Vec3 c = heart(sa);
            if (t == 0) sa.mark = floor(sa, c);
            if (t >= 2 && t <= 10 && t % 2 == 0) {
                SaFx.star(c.add(petal(sa, (t - 2) / 2, 0).scale(0.8)), 0.8F, 0xC8D2E6, 4, false, sa.random);
                shake(sa, 0.08F);
            }
            if (t == 14) {
                SaFx.flash(c, 1.5F, 0xC9D2E8, 5);
                puff(ParticleTypes.END_ROD, c, 2, 0.4, 0.05, 0.02, sa.random);
                dust(sa, c, 6, 0.9, 0.1);
                shake(sa, 0.3F);
            }
        }

        @Override
        void draw(SaInstance sa, float t, Pen pen, float partial) {
            Vec3 c = heart(sa), n = sa.look, side = right(n);
            float bloom = out((t - 14) / 5), fall = Math.max(0, t - 21), fade = clamp((36 - t) / 8);
            double spin = 0.35 * bloom;
            pen.lit(c);
            for (int pass = 0; pass < 2; pass++) {
                if (pass == 0) pen.alpha(PETAL);
                else pen.add(PETAL);
                for (int i = 0; i < 5; i++) {
                    float age = t - (2 + 2 * i);
                    if (age < 0) continue;
                    double length = 1.15 * out(age / 2.5) * (1 + 0.25 * bloom);
                    Vec3 dir = petal(sa, i, spin), across = dir.cross(n);
                    // 散落：各自往外飘、下坠、翻转
                    double flip = fall * (0.09 + 0.05 * rnd(sa, i, 1));
                    Vec3 at = c.add(dir.scale(0.10 + length * 0.5 + fall * 0.03)).add(0, -0.006 * fall * fall, 0).add(across.scale(0.22 * Math.sin(fall * 0.25 + i)));
                    pen.quad(at, turn(across, dir, flip).scale(length * 0.5), turn(dir, across, flip * 0.6).scale(length * 0.5), WHITE,
                            fade * (pass == 0 ? 1 : 0.35F * clamp(1 - age / 5)));
                }
            }
            if (t > 13) pen.alpha(STAMEN).quad(c.subtract(n.scale(0.05)), petal(sa, 0, spin).scale(0.6 * bloom), petal(sa, 0, spin + Math.PI / 2).scale(0.6 * bloom), WHITE, clamp((30 - t) / 6));
            if (t <= 14 || sa.mark == null) return;
            pen.alpha(PETAL);
            float age = t - 14, gone = clamp((48 - t) / 8);
            for (int i = 0; i < 18; i++) {
                double a = rnd(sa, i, 2) * Math.PI * 2, d = 0.4 + 0.10 * age * (0.4 + rnd(sa, i, 3)) * (1 - age * 0.012), s = 0.20 + 0.10 * rnd(sa, i, 5);
                double y = c.y + Math.sin(a) * d * 0.8 - (0.0035 + 0.002 * rnd(sa, i, 6)) * age * age;
                Vec3 at = new Vec3(c.x, y, c.z).add(side.scale(Math.cos(a) * d + 0.14 * Math.sin(age * 0.3 + i))).add(n.scale((rnd(sa, i, 4) - 0.5) * 1.6));
                // 落到地上就平躺着
                if (y < sa.mark.y + 0.03) pen.ground(new Vec3(at.x, sa.mark.y + 0.025 + 0.001 * i, at.z), s, i, WHITE, gone);
                else pen.sprite(at, s * Math.cos(age * 0.3 + i), s, age * 0.12 + i, WHITE, gone);
            }
        }
    }

    // ---------------------------------------------------------------- 幻影刃·结月

    /** 前方浮起一弯月，盈到满月时被第二道刃竖劈成两半；月光落在地上。 */
    private static final class YuzukiDrive extends Art {
        YuzukiDrive() {
            super(BladeVfxStyle.MOON, 1, 36);
        }

        @Override
        public void tick(SaInstance sa, int t) {
            if (t == 0) sa.mark = ahead(sa, 7, 3.4);
            if (t == 14) {
                puff(ParticleTypes.END_ROD, sa.mark, 6, 0.7, 0.06, 0.01, sa.random);
                shake(sa, 0.2F);
            }
            if (t != 3 && t != 10) return;
            Vec3 at = sa.userPos(1).add(0, eye(sa), 0).add(sa.look.scale(1.2));
            SaFx.flash(at, 1.0F, 0xA9A2C4, 4);
            SaFx.sparks(at, sa.look, 5, 0.6F, 0.35F, 0xB9B0D8, sa.random);
            dust(sa, sa.userPos(1).add(sa.flatLook()), 5, 0.6, 0.1);
            shake(sa, 0.2F);
        }

        @Override
        void draw(SaInstance sa, float t, Pen pen, float partial) {
            if (sa.mark == null) return;
            Vec3 f = sa.flatLook(), r = right(f);
            float shown = show(t, 0, 4, 34, 14);
            Vec3 moon = sa.mark.add(0, -1.2 * (1 - out(t / 8)), 0), a = r.scale(1.25), b = UP.scale(1.25);
            double gap = Math.max(0, t - 14), slide = 0.06 * gap;
            pen.add(POOL).quad(moon, a.scale(2.2), b.scale(2.2), 0x4A5270, shown * (t < 9 ? 0.35F : clamp(1 - gap / 10)));
            pen.fire(t < 9 ? CRESCENT : MOON);
            for (int half = 0; half < 2; half++) {
                Vec3 at = moon.add(r.scale((half * 2 - 1) * slide)).add(0, (half == 0 ? -0.0035 : -0.0015) * gap * gap, 0);
                pen.slice(at, a, b, half * 0.5F, half * 0.5F + 0.5F, 0xDCE6FF, shown * 0.92F);
            }
            pen.add(POOL);
            carpet(pen, new Vec3(sa.mark.x, sa.origin.y, sa.mark.z), 8, 0x5C6A92, shown * 0.6F);
            // 幻影刃每 tick 飞 2 格，经过处荡开一圈淡淡的波纹
            Vec3 u = r.cross(sa.look);
            pen.add(RING);
            for (int drive = 0; drive < 2; drive++) for (int i = 0; i < 3; i++) {
                double d = 3 + i * 4;
                float age = t - ((drive == 0 ? 3 : 10) + (float) d / 2);
                if (age < 0 || age > 7) continue;
                double size = 0.7 + 0.8 * out(age / 7);
                pen.quad(front(sa, d), right(sa.look).scale(size), u.scale(size), 0x8E88AC, 0.45F * (1 - age / 7));
            }
        }
    }

    // ---------------------------------------------------------------- 褪色二式

    /** 两笔枯墨横贯身前，笔锋带一点金，很快褪尽；墨点溅开、慢慢飘散，第二笔落下时施放者眼前的颜色一并褪掉。 */
    private static final class FadedTwofold extends Art {
        FadedTwofold() {
            super(BladeVfxStyle.STEEL, 1, 30);
        }

        @Override
        public void tick(SaInstance sa, int t) {
            if (t != 4 && t != 10) return;
            Vec3 at = front(sa, 2.0);
            SaFx.star(at, 0.9F, 0xC9A866, 4, false, sa.random);
            puff(ParticleTypes.SMOKE, at, 8, 1.0, 0.05, 0.02, sa.random);
            dust(sa, at, 7, 1.0, 0.12);
            shake(sa, t == 4 ? 0.2F : 0.35F);
            if (t == 10 && sa.mine()) BladeVfxScreen.impact(5, 0.6F, 0.0F, at);
        }

        @Override
        void draw(SaInstance sa, float t, Pen pen, float partial) {
            Vec3 c = sa.origin.add(0, eye(sa), 0), f = sa.flatLook(), r = right(f);
            pen.lit(c.add(f));
            for (int pass = 0; pass < 2; pass++) for (int i = 0; i < 2; i++) {
                float age = t - (3.4F + 6 * i);
                if (age < 0 || age > 16) continue;
                double tilt = i == 0 ? rad(-20) : rad(27), dir = i == 0 ? 1 : -1;
                Vec3 x = r.scale(Math.cos(tilt) * dir).add(UP.scale(Math.sin(tilt) * dir));
                // 行笔 2.5 tick，停住，再从起笔处开始消失
                double from = Mth.lerp(smooth((age - 8) / 8), rad(-8), rad(150)), to = Mth.lerp(out(age / 2.5), rad(-4), rad(188));
                if (to <= from) continue;
                float uFrom = (float) ((from - rad(-8)) / rad(196)), uTo = (float) ((to - rad(-8)) / rad(196));
                if (pass == 0) pen.alpha(INK).arc(c, x, f, 1.5, 2.9, UP.scale(0.12 * dir), from, to, uFrom, uTo, 0, 30, 0x808086, 0.95F * clamp((16 - age) / 6));
                else pen.add(SLASH).arc(c, x, f, 1.8, 2.98, UP.scale(0.12 * dir), from, to, uFrom, uTo, 0.1F, 30, 0xB98A3C, 0.8F * clamp(1 - age / 4));
            }
            pen.alpha(INK_SPLASH);
            for (int i = 0; i < 14; i++) {
                float age = t - 5 - (float) rnd(sa, i, 1) * 7;
                if (age < 0 || age > 16) continue;
                double a = rnd(sa, i, 2) * Math.PI, d = 1.6 + 1.2 * rnd(sa, i, 3), size = 0.22 + 0.3 * rnd(sa, i, 5);
                Vec3 at = c.add(r.scale(Math.cos(a) * d)).add(f.scale(Math.sin(a) * d))
                        .add(0.1 * Math.sin(age * 0.4 + i), 0.5 * (rnd(sa, i, 4) - 0.5) + 0.05 * age - 0.006 * age * age, 0);
                pen.sprite(at, size, size, i, 0x808086, 0.85F * (1 - age / 16));
            }
        }
    }

    // ---------------------------------------------------------------- 落叶

    /** 八片银杏叶在目标上方依次张开，绕圈悬着，再打着旋落下，落到地上铺成一圈。 */
    private static final class GinkgoFall extends Art {
        GinkgoFall() {
            super(BladeVfxStyle.LIFE, 2, 56);
        }

        @Override
        public void tick(SaInstance sa, int t) {
            if (t < 16 || t > 30 || t % 2 != 0) return;
            Entity target = sa.targetEntity();
            Vec3 at = target == null ? foot(sa, 1, 5).add(0, 0.4, 0) : center(target, 1);
            SaFx.flash(at, 0.7F, 0xB59A50, 4);
            debris(BladeVfxTextures.LEAF, false, at, sa.random, 3, 0.12F, 0.16F, 0xD2A63A, 16, 0.014F);
            shake(sa, 0.06F);
        }

        @Override
        void draw(SaInstance sa, float t, Pen pen, float partial) {
            Entity target = sa.targetEntity();
            Vec3 foot = foot(sa, partial, 5);
            double height = target == null ? 1.8 : target.getBbHeight();
            Vec3 top = foot.add(0, height + 1.25, 0), aim = foot.add(0, height * 0.5, 0);
            pen.lit(top).solid(GINKGO);
            for (int i = 0; i < 8; i++) {
                double born = i * 1.1, a = i * Math.PI / 4 + t * 0.055;
                float unfold = out((t - born) / 5), drop = (t - (10 + 2 * i)) / 6;
                if (unfold <= 0) continue;
                Vec3 outward = new Vec3(Math.cos(a), 0, Math.sin(a)), side = new Vec3(-outward.z, 0, outward.x);
                if (drop < 1) {
                    double k = clamp(drop), fall = k * k;
                    double swirl = a + fall * 5.0, radius = 1.55 * (1 - fall);
                    Vec3 at = new Vec3(Mth.lerp(fall, top.x, aim.x) + Math.cos(swirl) * radius,
                            Mth.lerp(fall, top.y + 0.12 * Math.sin(t * 0.25 + i), aim.y), Mth.lerp(fall, top.z, aim.z) + Math.sin(swirl) * radius);
                    // 叶柄朝下、叶面朝外，悬着时微微摇晃，下落时翻滚
                    Vec3 stem = turn(UP.scale(0.92).add(outward.scale(0.38)), side, k * 7.0 + 0.12 * Math.sin(t * 0.3 + i * 2)), face = turn(side, stem.normalize(), k * 6.0);
                    double size = 0.62 * unfold;
                    pen.quad(at, face.scale(size * (0.25 + 0.75 * unfold)), stem.scale(size), WHITE, unfold);
                } else {
                    double d = 0.5 + 1.5 * rnd(sa, i, 1), b = rnd(sa, i, 2) * Math.PI * 2;
                    float k = clamp((56 - t) / 10) * clamp(t - (16 + 2 * i));
                    pen.ground(floor(sa, foot.add(Math.cos(b) * d, 0.3, Math.sin(b) * d)).add(0, 0.02 + 0.003 * i, 0), 0.85, b * 3, WHITE, k);
                }
            }
        }
    }

    // ---------------------------------------------------------------- 鄂噬

    /** 巨蛇的上下颚从血雾里张开，竖瞳在上方睁着；被拽来的敌人落进口中时合拢。 */
    private static final class OrochiBite extends Art {
        private static final ParticleOptions BLOOD_MIST = new DustParticleOptions(new Vector3f(0.23F, 0.06F, 0.07F), 1.8F);

        OrochiBite() {
            super(BladeVfxStyle.BLOOD, 2, 24);
        }

        private static Vec3 mouth(SaInstance sa, float partial) {
            if (sa.mark != null) return sa.mark;
            Entity e = sa.userEntity();
            return e == null ? front(sa, 2.0) : e.getPosition(partial).add(0, eye(sa), 0).add(e.getViewVector(partial).scale(2.0));
        }

        @Override
        public void tick(SaInstance sa, int t) {
            RandomSource r = sa.random;
            Vec3 m = mouth(sa, 1), f = sa.flatLook(), side = right(f);
            if (t < 12 && t % 2 == 0) for (int i = 0; i < 3; i++) {
                double a = rad(r.nextDouble() * 220 - 110);
                puff(BLOOD_MIST, m.add(f.scale(Math.cos(a) * 1.6)).add(side.scale(Math.sin(a) * 1.9)).add(0, 1.2 + r.nextDouble() * 0.8, 0), 2, 0.4, 0.02, 0.01, r);
            }
            if (t >= 2 && t <= 7) dust(sa, m.add(f.scale(2.2)), 3, 1.2, 0.05);
            if (t != 9) return;
            sa.mark = m;
            SaFx.flash(m, 1.0F, 0xA8544A, 4);
            SaFx.star(m, 2.0F, 0xC9A090, 4, true, r);
            puff(ParticleTypes.CRIT, m, 14, 0.4, 0.5, 0.15, r);
            dust(sa, m, 16, 1.3, 0.2);
            shake(sa, 0.6F);
        }

        @Override
        void draw(SaInstance sa, float t, Pen pen, float partial) {
            Vec3 m = mouth(sa, partial), f = sa.flatLook(), r = right(f);
            float shown = show(t, 0.5F, 3, 22, 8);
            // 张开 → 第 9 tick 咬合 → 轻微回弹
            double open = t < 6.5 ? out((t - 0.5) / 4) : t < 9 ? 1 - Math.pow((t - 6.5) / 2.5, 3) : 0.10 * Math.sin(Math.min(Math.PI, (t - 9) * 0.9));
            Vec3 x = f.scale(1.45), y = r.scale(1.75);
            pen.lit(m);
            for (int part = 0; part < 2; part++) {
                pen.solid(part == 0 ? JAW : FANG);
                for (int jaw = 0; jaw < 2; jaw++) {
                    double sign = jaw == 0 ? 1 : -1;
                    Vec3 root = m.add(0, sign * (0.50 + open * (jaw == 0 ? 1.45 : 1.15)), 0);
                    if (part == 0) {
                        pen.arc(root, x, y, 1.0, 1.12, UP.scale(sign * 1.05), rad(-112), rad(112), 0, 2, 0.16F, 24, WHITE, shown);
                        continue;
                    }
                    int teeth = jaw == 0 ? 11 : 10;
                    for (int i = 0; i < teeth; i++) {
                        double a = rad((i - (teeth - 1) * 0.5) * 19), length = 1.02 - 0.34 * Math.abs(a) + (i % 2 == 0 ? 0.12 : 0);
                        Vec3 at = root.add(x.scale(Math.cos(a))).add(y.scale(Math.sin(a)));
                        Vec3 along = x.scale(-Math.sin(a)).add(y.scale(Math.cos(a))).normalize();
                        pen.quad(at.add(0, -sign * (length * 0.5 - 0.06), 0), along.scale(length * 0.36), UP.scale(sign * length * 0.5), WHITE, shown);
                    }
                }
            }
            for (int n = 0; n < 4; n++) {
                int side = n % 2 * 2 - 1;
                if (n == 0) pen.bright().solid(EYE);
                else if (n == 2) pen.add(EYE);
                Vec3 at = m.add(f.scale(0.7)).add(r.scale(side * 0.62)).add(0, 1.95 + 0.80 * open, 0);
                pen.quad(at, r.scale(0.44).add(UP.scale(side * 0.17)), UP.scale(0.34).subtract(r.scale(side * 0.10)), WHITE, show(t, 1, 3, 19, 6) * (n < 2 ? 1 : 0.25F));
            }
        }
    }

    // ---------------------------------------------------------------- 鬼哭

    /** 三圈灵魂火贴着地面接连往外烧，哭脸夹在火里一起飘走。 */
    private static final class GhostWail extends Art {
        GhostWail() {
            super(BladeVfxStyle.SHADOW, 2, 30);
        }

        @Override
        public void tick(SaInstance sa, int t) {
            if (t != 4 && t != 10 && t != 16) return;
            Vec3 at = sa.userPos(1).add(0, 0.3, 0);
            for (int i = 0; i < 4; i++) {
                double a = (i + sa.random.nextDouble()) * Math.PI / 2;
                puff(ParticleTypes.SOUL, at.add(Math.cos(a) * 2.4, 0, Math.sin(a) * 2.4), 1, 0.3, 0.02, 0.07, sa.random);
                puff(ParticleTypes.SOUL_FIRE_FLAME, at.add(Math.cos(a) * 1.5, 0, Math.sin(a) * 1.5), 2, 0.4, 0.05, 0.03, sa.random);
            }
            dust(sa, at, 6, 1.0, 0.1);
            shake(sa, 0.22F);
        }

        @Override
        void draw(SaInstance sa, float t, Pen pen, float partial) {
            ClientLevel level = Minecraft.getInstance().level;
            if (level == null) return;
            Vec3 c = sa.userPos(partial);
            for (int pass = 0; pass < 2; pass++) for (int ring = 0; ring < 3; ring++) {
                float age = t - (4 + 6 * ring);
                if (age < 0 || age > 10) continue;
                double radius = 0.9 + 0.9 * Math.min(age, 7) + 0.15 * Math.max(0, age - 7);
                float k = clamp((10 - age) / 4);
                if (pass == 1) {
                    pen.fire(GHOST);
                    for (int i = 0; i < 3; i++) {
                        double a = i * Math.PI * 2 / 3 + ring * 0.8 + 0.12 * Math.sin(age * 0.6 + i), size = 0.35 + 0.09 * age;
                        Vec3 at = c.add(Math.cos(a) * radius * 0.96, 1.15 + 0.06 * age + 0.12 * Math.sin(age * 0.9 + i * 2), Math.sin(a) * radius * 0.96);
                        pen.sprite(at, size, size * 1.25, 0.2 * Math.sin(age * 0.7 + i), WHITE, k * 0.85F);
                    }
                    continue;
                }
                int count = Math.max(8, (int) (Math.PI * 2 * radius / 0.8));
                double height = 1.3 * out(age / 2) * (1 - 0.35 * age / 10);
                for (int n = 0; n < count; n++) {
                    // 先画完一张贴图再换另一张
                    int half = (count + 1) / 2, i = n < half ? n * 2 : (n - half) * 2 + 1;
                    if (n == 0 || n == half) pen.fire(SOUL_FIRE[i & 1]);
                    double a = Math.PI * 2 * i / count + ring * 0.9, x = c.x + Math.cos(a) * radius, z = c.z + Math.sin(a) * radius;
                    double top = top(level, Mth.floor(x), Mth.floor(z), c.y);
                    if (Double.isNaN(top)) continue;
                    double h = height * (0.8 + 0.4 * rnd(sa, i, ring)) * 0.5;
                    pen.quad(new Vec3(x, top + h, z), new Vec3(-Math.sin(a) * 0.55, 0, Math.cos(a) * 0.55), new Vec3(0, h, 0), WHITE, k * 0.9F);
                }
            }
            for (int ring = 0; ring < 3; ring++) wave(pen, c, 0.9, 7.6, t - 4 - 6 * ring, 10, 0x2C8C86, 0.6F);
        }
    }

    // ---------------------------------------------------------------- 鸦羽

    /** 背后展开黑翼借力后跃，羽毛一枚枚射出；起跳处惊起几只乌鸦往前飞散，落羽慢慢飘下。 */
    private static final class CrowFeathers extends Art {
        CrowFeathers() {
            super(BladeVfxStyle.SHADOW, 2, 44);
        }

        @Override
        public void tick(SaInstance sa, int t) {
            if (t == 1) {
                puff(ParticleTypes.SMOKE, sa.origin.add(0, 0.4, 0), 8, 0.6, 0.05, 0.02, sa.random);
                dust(sa, sa.origin, 12, 0.6, 0.14);
                shake(sa, 0.2F);
            }
            Entity target = sa.targetEntity(), user = sa.userEntity();
            if (target == null || user == null) return;
            int flight = EarlyBladeArts.flight(user, target);
            if (t >= 5 + flight && t < 14 + flight) burst(sa, center(target, 1));
        }

        static void burst(SaInstance sa, Vec3 at) {
            SaFx.flash(at, 0.6F, 0x5B5278, 3);
            debris(BladeVfxTextures.LEAF, false, at, sa.random, 2, 0.10F, 0.16F, 0x16131F, 16, 0.010F);
        }

        @Override
        void draw(SaInstance sa, float t, Pen pen, float partial) {
            Vec3 f = sa.flatLook(), r = right(f), back = sa.userPos(partial).add(0, 1.25, 0).subtract(f.scale(0.18));
            float wing = out(t / 3) * clamp((14 - t) / 4);
            pen.lit(back).solid(FEATHER);
            if (wing > 0) for (int side = -1; side <= 1; side += 2) for (int i = 0; i < 8; i++) {
                double beat = 0.32 * Math.sin(t * 0.75), a = Mth.lerp(i / 7.0, rad(48), rad(-62)) * wing + beat;
                Vec3 dir = r.scale(side * Math.cos(a)).add(UP.scale(Math.sin(a))).subtract(f.scale(0.30)).normalize();
                double length = 1.75 - 0.11 * i;
                Vec3 at = back.add(r.scale(side * 0.12)).add(dir.scale(0.18 + length * 0.5)).subtract(f.scale(0.012 * i));
                plume(pen, at, dir, dir.cross(f).normalize(), length * wing, wing);
            }
            flying(sa, t, back, partial, (at, ahead, age, k) -> plume(pen, at, ahead, turn(right(ahead), ahead, age * 0.8), 0.8, k));
            double ground = sa.origin.y + 0.03;
            for (int i = 0; i < 10; i++) {
                float age = t - 2 - (float) rnd(sa, i, 1) * 4;
                if (age < 0 || age > 38) continue;
                double a = rnd(sa, i, 2) * Math.PI * 2, d = 0.3 + 1.3 * rnd(sa, i, 3) + 0.02 * age, sway = Math.sin(age * 0.22 + i);
                Vec3 at = sa.origin.add(Math.cos(a) * d + 0.25 * sway, 1.9 + rnd(sa, i, 4) * 0.9 - 0.07 * age, Math.sin(a) * d);
                float k = clamp((38 - age) / 10);
                if (at.y < ground) pen.ground(new Vec3(at.x, ground + 0.002 * i, at.z), 0.4, i, WHITE, k);
                else pen.sprite(at, 0.4, 0.4, 1.2 * sway + i, WHITE, k);
            }
            pen.solid(CROW);
            for (int i = 0; i < 4; i++) {
                float age = t - 1 - i * 1.2F;
                if (age < 0 || age > 24) continue;
                double a = Math.atan2(f.z, f.x) + (i - 1.5) * 0.55, d = 0.9 + 0.20 * age, flap = 0.42 + 0.58 * Math.abs(Math.cos(age * 0.62 + i));
                Vec3 at = sa.origin.add(Math.cos(a) * d, 0.7 + 0.19 * age + 0.1 * Math.sin(age * 0.5), Math.sin(a) * d);
                pen.sprite(at, 0.62 * flap, 0.48, 0.25 * Math.sin(age * 0.2 + i), WHITE, clamp(age / 2) * clamp((24 - age) / 8));
            }
            // 羽毛带起的一缕风，暗处也看得出去向
            pen.add(POOL);
            flying(sa, t, back, partial, (at, ahead, age, k) -> pen.quad(at.subtract(ahead.scale(0.7)), ahead.scale(0.9), right(ahead).scale(0.10), 0x4C4470, 0.6F * k));
        }

        private interface Feather {
            void draw(Vec3 at, Vec3 ahead, float age, float k);
        }

        /** 正在飞的 9 枚羽毛；ahead 是飞行方向。 */
        private static void flying(SaInstance sa, float t, Vec3 back, float partial, Feather feather) {
            Entity target = sa.targetEntity(), user = sa.userEntity();
            int flight = target == null || user == null ? 8 : EarlyBladeArts.flight(user, target);
            Vec3 r = right(sa.flatLook());
            for (int i = 0; i < 9; i++) {
                float age = t - (5 + i);
                if (age < 0 || age > flight) continue;
                Vec3 lane = sa.look.yRot((i - 4) * -0.16F), start = back.add(r.scale((i - 4) * 0.30)).add(0, 0.9 - 0.10 * Math.abs(i - 4), 0);
                double k = age / flight;
                if (target == null) {
                    feather.draw(start.add(lane.scale(k * 16)), lane, age + i, clamp((1 - k) * 4));
                    continue;
                }
                Vec3 end = center(target, partial), via = start.add(lane.scale(start.distanceTo(end) * 0.55)).add(0, 0.5, 0), at = bezier(start, via, end, k);
                feather.draw(at, bezier(start, via, end, k + 0.02).subtract(at).normalize(), age + i, 1);
            }
        }

        /** 羽尖朝 dir 的一枚羽毛。 */
        private static void plume(Pen pen, Vec3 at, Vec3 dir, Vec3 side, double length, float k) {
            pen.quad(at, side.scale(length * 0.5), dir.scale(length * 0.5), WHITE, k);
        }
    }

    /** 没有锁定时，羽毛打中别的敌人。 */
    private static final class FeatherHit extends Art {
        FeatherHit() {
            super(BladeVfxStyle.SHADOW, 2, 2);
        }

        @Override
        public void tick(SaInstance sa, int t) {
            if (t == 0 && sa.targetEntity() != null) CrowFeathers.burst(sa, center(sa.targetEntity(), 1));
        }

        @Override
        void draw(SaInstance sa, float t, Pen pen, float partial) {
        }
    }

    // ---------------------------------------------------------------- 丛云

    /** 目标上空卷起乌云，投下影子和雨；雨剑逐把落下激起水花，最后一道落雷照亮四周。 */
    private static final class GatheringClouds extends Art {
        GatheringClouds() {
            super(BladeVfxStyle.THUNDER, 2, 56);
        }

        private static Vec3 cloud(SaInstance sa, Vec3 foot) {
            Entity target = sa.targetEntity();
            return foot.add(0, Math.max(4.2, (target == null ? 1.8 : target.getBbHeight()) + 2.2), 0);
        }

        private static Vec3 spot(SaInstance sa, int i) {
            double a = i * 2.4 + rnd(sa, 0, 7) * 6, d = 0.35 + 1.75 * rnd(sa, i, 8);
            return new Vec3(Math.cos(a) * d, 0, Math.sin(a) * d);
        }

        @Override
        public void tick(SaInstance sa, int t) {
            RandomSource r = sa.random;
            Vec3 foot = foot(sa, 1, 6);
            if (t >= 10 && t < 46) puff(ParticleTypes.RAIN, floor(sa, foot).add(0, 0.1, 0), 4, 2.6, 0, 0, r);
            if (t >= 15 && t <= 33 && t % 2 == 1) {
                puff(ParticleTypes.SPLASH, foot.add(spot(sa, (t - 15) / 2)).add(0, 0.15, 0), 9, 0.25, 0.12, 0.12, r);
                shake(sa, 0.05F);
            }
            if (t != 38) return;
            ClientLevel level = Minecraft.getInstance().level;
            if (level != null) level.setSkyFlashTime(2);
            SaFx.flash(foot.add(0, 0.8, 0), 2.2F, 0xB9C6E2, 5);
            puff(ParticleTypes.ELECTRIC_SPARK, foot.add(0, 0.6, 0), 12, 0.6, 0.6, 0.3, r);
            dust(sa, foot, 16, 1.1, 0.22);
            shake(sa, 0.6F);
        }

        @Override
        void draw(SaInstance sa, float t, Pen pen, float partial) {
            Vec3 foot = foot(sa, partial, 6), top = cloud(sa, foot);
            float shown = show(t, 0, 10, 56, 14);
            double size = 2 + 5.2 * out(t / 13) + 1.6 * out((t - 38) / 12);
            pen.lit(foot.add(0, 0.5, 0)).alpha(POOL);
            carpet(pen, foot, size * 1.15, 0x04060A, shown * 0.6F);
            // 雨帘用原版的下雨贴图，每 4 格重复一次
            float rain = show(t, 9, 5, 50, 8);
            if (rain > 0) for (int i = 0; i < 14; i++) {
                double a = i * 2.4, d = 2.7 * Math.sqrt((i + 0.5) / 14), height = top.y - 0.3 - foot.y, fall = -t / 32.0 * (3 + rnd(sa, i, 3)) % 1.0;
                pen.texture(RAIN, false, 0, (float) (height * 0.25 + fall), 1, (float) (-height * 0.25))
                        .beam(foot.add(Math.cos(a) * d, 0, Math.sin(a) * d), UP, height, 1.0, WHITE, rain * 0.7F);
            }
            pen.lit(top).solid(CLOUD);
            for (int i = 0; i < 7; i++) {
                double a = i * Math.PI * 2 / 7 + t * 0.03;
                pen.sprite(top.add(Math.cos(a) * size * 0.30, 0.10 * Math.sin(t * 0.1 + i * 2), Math.sin(a) * size * 0.30),
                        size * 0.52, size * 0.30, i, WHITE, shown * 0.85F);
            }
            // 平视时水平的云层会露出盘子似的边，让位给朝向镜头的云团
            float flat = shown * 0.92F * clamp(pen.steep(top) * 2.5);
            for (int layer = 0; layer < 3; layer++) {
                pen.ground(top.add(0, -0.22 + layer * 0.26, 0), size * (1 - 0.14 * layer), t * 0.02 * (layer % 2 == 0 ? 1 : -1) + layer, WHITE, flat);
            }
            float glimmer = t < 8 ? 0 : shown * (t > 36 && t < 42 ? 1.1F : 0.5F);
            pen.add(CLOUD_LIGHT).ground(top.add(0, -0.30, 0), size * 0.95, 0.4, WHITE, glimmer);
            pen.sprite(top, size * 0.8, size * 0.42, 0.3, WHITE, glimmer * 0.8F);
            pen.lit(foot.add(0, 1, 0));
            for (int pass = 0; pass < 2; pass++) {
                if (pass == 0) pen.alpha(RAIN_BLADE);
                else pen.add(RAIN_BLADE);
                for (int i = 0; i < 10; i++) {
                    float age = t - (12 + 2 * i);
                    if (age < 0 || age > 9) continue;
                    Vec3 end = foot.add(spot(sa, i));
                    double y = Mth.lerp(clamp(age / 3), top.y - 1.4, end.y - 0.15);
                    pen.beam(new Vec3(end.x, y, end.z), UP, 2.2, 2.2, WHITE, clamp((9 - age) / 5) * (pass == 0 ? 1 : 0.22F));
                }
            }
            pen.add(RIPPLE);
            for (int i = 0; i < 10; i++) {
                float age = t - (15 + 2 * i);
                if (age >= 0 && age <= 10) carpet(pen, foot.add(spot(sa, i)), 0.5 + 1.8 * out(age / 9), 0xA9C4DC, 0.55F * (1 - age / 10));
            }
            float strike = t - 38;
            if (strike >= 0 && strike < 5) {
                // 每 2 tick 换一次走向，像原版的闪电那样闪
                long seed = sa.start + (long) (strike / 2);
                float k = 1 - strike / 5;
                pen.bolt(top, foot, seed, 0.10, 0.7, k);
                for (int i = 0; i < 2; i++) pen.bolt(top.add(0, -0.4, 0), top.add((rnd(sa, i, 11) - 0.5) * 4, -2.2, (rnd(sa, i, 12) - 0.5) * 4), seed + 7 + i, 0.05, 0.5, k * 0.7F);
            }
            wave(pen, foot, 0.5, 4.2, strike, 12, 0x8C9AB0, 0.45F);
        }
    }

    // ---------------------------------------------------------------- 狐火

    /** 狐火分两遍画：半透明打底，再叠一层淡淡的光。 */
    private static void foxPass(Pen pen, int pass) {
        if (pass == 0) pen.fire(FOX_FLAME);
        else pen.add(FOX_FLAME);
    }

    /** 一团狐火；第 i 团左右错开，看着不重样。 */
    private static void foxFlame(Pen pen, int pass, Vec3 at, double size, int i, float k) {
        pen.sprite(at, size * (i % 2 == 0 ? 0.80 : -0.72), size, 0, WHITE, k * (pass == 0 ? 0.92F : 0.25F));
    }

    /** 六团狐火绕身一周后依次飞走，照亮脚下的地面；火光里隐约聚成一张狐脸。 */
    private static final class FoxFire extends Art {
        FoxFire() {
            super(BladeVfxStyle.FOX, 2, 30);
        }

        @Override
        public void tick(SaInstance sa, int t) {
            if (t == 0) sa.mark = ahead(sa, 3.6, 2.6);
            if (t > 16 || t % 3 != 1) return;
            for (int i = t / 3 % 2; i < 6; i += 2) puff(ParticleTypes.SMOKE, orbit(sa.userPos(1), i, t).add(0, 0.4, 0), 1, 0.1, 0.01, 0.02, sa.random);
        }

        /** 第 i 团在时刻 t 的位置：16 tick 绕一周。 */
        static Vec3 orbit(Vec3 user, int i, double t) {
            double a = i * Math.PI / 3 + Math.PI * 2 * smooth(t / 16), d = 1.55 * out(t / 4);
            return user.add(Math.cos(a) * d, 1.05 + 0.18 * Math.sin(t * 0.4 + i * 2), Math.sin(a) * d);
        }

        @Override
        void draw(SaInstance sa, float t, Pen pen, float partial) {
            Vec3 user = sa.userPos(partial);
            pen.add(POOL);
            carpet(pen, user, 6, 0x33507F, show(t, 0, 5, 28, 12) * (0.75F + 0.1F * Mth.sin(t * 1.3F)));
            if (sa.mark != null) {
                float shown = show(t, 1, 6, 24, 10) * (0.85F + 0.15F * Mth.sin(t * 0.9F));
                double size = 1.05 + 0.012 * t;
                Vec3 at = sa.mark.add(0, 0.02 * t, 0), a = right(sa.flatLook()).scale(size), b = UP.scale(size);
                pen.bright().alpha(FOX_SPIRIT).quad(at, a, b, WHITE, shown * 0.5F);
                pen.add(FOX_SPIRIT).quad(at, a, b, WHITE, shown * 0.35F);
            }
            for (int pass = 0; pass < 2; pass++) {
                foxPass(pen, pass);
                for (int i = 0; i < 6; i++) {
                    if (t > 16 + 2 * i) continue;
                    for (int ghost = 2; ghost >= 0; ghost--) {
                        foxFlame(pen, pass, orbit(user, i, Math.min(t, 16) - ghost * 0.7), (0.80 - 0.20 * ghost) * out(t / 4), i, ghost == 0 ? 1 : 0.35F / ghost);
                    }
                }
            }
        }
    }

    /** 飞出去的狐火：type 的每一位代表一团，都飞向同一个目标；没有目标时向上飘散。 */
    private static final class FoxFireFly extends Art {
        FoxFireFly() {
            super(BladeVfxStyle.FOX, 2, 26);
        }

        @Override
        public void tick(SaInstance sa, int t) {
            Entity target = sa.targetEntity();
            if (target == null || t < 6 || t > 16 || t % 2 != 0 || (sa.type >> (t - 6) / 2 & 1) == 0) return;
            Vec3 at = center(target, 1);
            SaFx.flash(at, 0.9F, 0x6F8FC4, 4);
            puff(ParticleTypes.SOUL_FIRE_FLAME, at, 5, 0.3, 0.08, 0.04, sa.random);
            puff(ParticleTypes.SMOKE, at, 2, 0.3, 0.02, 0.03, sa.random);
            shake(sa, 0.08F);
        }

        @Override
        void draw(SaInstance sa, float t, Pen pen, float partial) {
            Entity target = sa.targetEntity();
            for (int n = 0; n < 12; n++) {
                int pass = n / 6, i = n % 6;
                if (i == 0) foxPass(pen, pass);
                float age = t - 2 * i;
                if ((sa.type >> i & 1) == 0 || age < 0 || age > 13) continue;
                Vec3 from = FoxFire.orbit(sa.userPos(partial), i, 16);
                if (target == null) {
                    foxFlame(pen, pass, from.add(0, 0.12 * age, 0), 0.80 * (1 - age / 14), i, clamp((12 - age) / 6));
                    continue;
                }
                Vec3 end = center(target, partial), via = from.add(from.subtract(sa.userPos(partial)).multiply(1, 0, 1)).add(0, 1.4, 0);
                if (age <= 6) {
                    for (int ghost = 2; ghost >= 0; ghost--) {
                        double k = (age - ghost * 0.5) / 6;
                        if (k >= 0) foxFlame(pen, pass, bezier(from, via, end, k * k * (1.6 - 0.6 * k)), 0.80 - 0.20 * ghost, i, ghost == 0 ? 1 : 0.35F / ghost);
                    }
                } else {
                    // 命中后炸开又缩回的一团火
                    float burst = age - 6;
                    foxFlame(pen, pass, end.add(0.25 * Math.sin(i * 2.4), 0.12 * burst, 0.25 * Math.cos(i * 2.4)), 1.2 * out(burst / 2) * (1 - burst / 9), i, clamp((7 - burst) / 4));
                }
            }
        }
    }

    // ---------------------------------------------------------------- 进化

    /** 光环从脚下荡开，三刀沿途带起这种属性自己的东西：火苗、水花、电火花、雪、落叶、念力碎光、黑烟、花瓣。 */
    private static final class Evolution extends Art {
        /** 火、水、雷、冰、草、超能、恶、妖精。 */
        private static final int[] COLOR = {0xC8683A, 0x4C86B8, 0xC8B45A, 0x9CC4D4, 0x7FA862, 0xB078A4, 0x5A4C78, 0xC99AB0};
        private static final int[] BEAT = {1, 6, 13};

        Evolution() {
            super(BladeVfxStyle.PRISM, 2, 30);
        }

        private static ParticleOptions[] matter(int element) {
            return switch (element) {
                case EarlyBladeArts.FIRE -> new ParticleOptions[]{ParticleTypes.FLAME, ParticleTypes.SMOKE};
                case EarlyBladeArts.WATER -> new ParticleOptions[]{ParticleTypes.SPLASH, ParticleTypes.FALLING_WATER};
                case EarlyBladeArts.THUNDER -> new ParticleOptions[]{ParticleTypes.ELECTRIC_SPARK, ParticleTypes.ELECTRIC_SPARK};
                case EarlyBladeArts.ICE -> new ParticleOptions[]{ParticleTypes.SNOWFLAKE, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ICE.defaultBlockState())};
                case EarlyBladeArts.GRASS -> new ParticleOptions[]{new BlockParticleOption(ParticleTypes.BLOCK, Blocks.AZALEA_LEAVES.defaultBlockState()), ParticleTypes.COMPOSTER};
                case EarlyBladeArts.PSYCHIC -> new ParticleOptions[]{ParticleTypes.REVERSE_PORTAL, ParticleTypes.WITCH};
                case EarlyBladeArts.DARK -> new ParticleOptions[]{ParticleTypes.SMOKE, ParticleTypes.LARGE_SMOKE};
                default -> new ParticleOptions[]{ParticleTypes.CHERRY_LEAVES, ParticleTypes.END_ROD};
            };
        }

        /** 第 i 刀的横轴：前两刀交叉，第三刀竖劈。 */
        private static Vec3 across(Vec3 r, int i) {
            double tilt = i == 0 ? rad(-24) : i == 1 ? rad(30) : rad(-72), dir = i == 1 ? -1 : 1;
            return r.scale(Math.cos(tilt) * dir).add(UP.scale(Math.sin(tilt) * dir));
        }

        @Override
        public void tick(SaInstance sa, int t) {
            int e = Mth.clamp(sa.type, 0, 7), beat = t == BEAT[0] ? 0 : t == BEAT[1] ? 1 : t == BEAT[2] ? 2 : -1;
            if (beat < 0) return;
            Vec3 c = sa.userPos(1).add(0, eye(sa), 0), f = sa.flatLook(), x = across(right(f), beat), at = c.add(sa.look.scale(1.9));
            ParticleOptions[] matter = matter(e);
            for (int i = 0; i < (beat == 2 ? 14 : 9); i++) {
                // 沿刀锋扫过的弧洒出来
                double a = rad(25 + 130 * sa.random.nextDouble()), d = 1.7 + 1.1 * sa.random.nextDouble();
                puff(matter[i % 3 == 0 ? 1 : 0], c.add(x.scale(Math.cos(a) * d)).add(f.scale(Math.sin(a) * d)), 1, 0.15, 0.05, 0.05, sa.random);
            }
            SaFx.star(at, beat == 2 ? 1.6F : 0.9F, BladeVfxStyle.mix(COLOR[e], WHITE, 0.3F), 4, beat == 2, sa.random);
            dust(sa, at, beat == 2 ? 10 : 4, 0.9, 0.12);
            shake(sa, beat == 2 ? 0.4F : 0.15F);
        }

        @Override
        void draw(SaInstance sa, float t, Pen pen, float partial) {
            int e = Mth.clamp(sa.type, 0, 7), color = COLOR[e];
            Vec3 user = sa.userPos(partial), f = sa.flatLook(), r = right(f), c = user.add(0, eye(sa), 0);
            wave(pen, user, 0.4, 3.0, t, 12, color, 0.8F);
            for (int pass = 0; pass < 2; pass++) for (int i = 0; i < 3; i++) {
                float age = t - BEAT[i] + 0.5F;
                if (age < 0 || age > 9) continue;
                double reach = i == 2 ? 3.4 : 2.9;
                Vec3 x = across(r, i), lift = x.cross(f).scale(i == 1 ? -0.7 : 0.7), base = c.subtract(lift.scale(0.5));
                double to = Mth.lerp(out(age / 2.5), rad(0), rad(196)), from = Mth.lerp(smooth((age - 3) / 6), rad(-14), rad(150));
                if (to <= from) continue;
                float k = clamp((9 - age) / 5);
                if (pass == 0) pen.lit(c.add(f)).alpha(SLASH).arc(base, x, f, reach * 0.45, reach, lift, from, to, 0, 1, 0.12F, 28, color, k * 0.55F);
                else pen.add(SLASH).arc(base, x, f, reach * 0.45, reach, lift, from, to, 0, 1, 0.12F, 28, color, k * 0.8F);
            }
            float strike = t - BEAT[2];
            if (e == EarlyBladeArts.THUNDER && strike >= 0 && strike < 5) {
                Vec3 at = floor(sa, front(sa, 1.9));
                pen.bolt(at.add(0, 5, 0), at, sa.start + (long) (strike / 2), 0.07, 0.6, 1 - strike / 5);
            }
        }
    }
}
