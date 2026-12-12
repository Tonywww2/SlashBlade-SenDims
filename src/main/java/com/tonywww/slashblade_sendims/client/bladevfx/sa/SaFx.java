package com.tonywww.slashblade_sendims.client.bladevfx.sa;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tonywww.slashblade_sendims.client.bladevfx.BladeVfxStyle;
import com.tonywww.slashblade_sendims.client.bladevfx.BladeVfxTextures;
import com.tonywww.slashblade_sendims.client.bladevfx.VfxDraw;
import com.tonywww.slashblade_sendims.config.SenDimsConfig;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import static com.tonywww.slashblade_sendims.client.bladevfx.BladeVfxTextures.*;
import static com.tonywww.slashblade_sendims.client.bladevfx.VfxParticles.*;

/**
 * SA 特效的组件：闪光、星芒、地面冲击环、光柱、散景光点、地面速度线、尘土、火花，以及逐帧画的蓄力能量刃。
 * 各 SA 的时间轴用这些拼出来；前期 SA 只用两三个，后期按参考片段的「蓄力→挥斩→冲击帧→爆闪→光柱」全套编排。
 */
public final class SaFx {
    private SaFx() {
    }

    public static void flash(Vec3 at, float size, int color, int life) {
        P p = make(FLASH, true, BILLBOARD).at(at).size(size * 0.5F, size);
        p.color = color;
        p.life = life;
        p.fadePow = 1.6F;
        spawn(p);
        P hot = make(FLASH, true, BILLBOARD).at(at).size(size * 0.25F, size * 0.45F);
        hot.color = 0xFFFFFF;
        hot.life = Math.max(2, life / 2);
        spawn(hot);
    }

    public static void star(Vec3 at, float size, int color, int life, boolean flare, RandomSource r) {
        P p = make(flare ? FLARE : STAR, true, BILLBOARD).at(at).size(size * 0.6F, size);
        p.color = color;
        p.rot = r.nextFloat() * Mth.TWO_PI;
        p.life = life;
        p.fadePow = 1.2F;
        spawn(p);
    }

    /** 贴地的冲击环（法线朝上）。 */
    public static void groundRing(Vec3 at, float r0, float r1, int color, int life, int delay, int cell, float alpha) {
        P p = make(cell, true, FLAT).at(at.x, at.y + 0.06, at.z).size(r0 * 2, r1 * 2);
        p.color = color;
        p.life = life;
        p.delay = delay;
        p.alpha = alpha;
        p.fadePow = 1.3F;
        spawn(p);
    }

    /** 朝向镜头的扩散环。 */
    public static void ring(Vec3 at, float r0, float r1, int color, int life, int delay) {
        P p = make(SHOCK, true, BILLBOARD).at(at).size(r0 * 2, r1 * 2);
        p.color = color;
        p.life = life;
        p.delay = delay;
        p.fadePow = 1.3F;
        spawn(p);
    }

    /** 从 base 往上的光柱：外层宽而淡、内层细而亮，先快速变宽再收细淡出。 */
    public static void pillar(Vec3 base, float width, float height, int color, int life, int delay) {
        P outer = make(BEAM, true, AXIS).at(base).size(width * 0.4F, width);
        outer.axis(0, 1, 0);
        outer.anchored = true;
        outer.stretch = height / width;
        outer.color = color;
        outer.life = life;
        outer.delay = delay;
        outer.alpha = 0.85F;
        outer.fadePow = 1.1F;
        spawn(outer);
        P inner = make(BEAM, true, AXIS).at(base).size(width * 0.35F, width * 0.2F);
        inner.axis(0, 1, 0);
        inner.anchored = true;
        inner.stretch = height / (width * 0.35F);
        inner.color = 0xFFFFFF;
        inner.life = (int) (life * 0.8F);
        inner.delay = delay;
        spawn(inner);
    }

    /** 周围缓缓上浮的大颗散景光点。 */
    public static void bokeh(Vec3 center, int n, float radius, int color, RandomSource r, int life) {
        for (int i = 0; i < n; i++) {
            double a = r.nextDouble() * Math.PI * 2;
            double d = radius * (0.4 + 0.6 * r.nextDouble());
            P p = make(DOT, true, BILLBOARD).at(center.x + Math.cos(a) * d, center.y + 0.2 + r.nextDouble() * 1.6,
                    center.z + Math.sin(a) * d);
            p.vel((r.nextDouble() - 0.5) * 0.01, 0.01 + r.nextDouble() * 0.02, (r.nextDouble() - 0.5) * 0.01);
            p.size(0.5F + r.nextFloat() * 0.6F, 0.3F);
            p.color = color;
            p.alpha = 0.35F + r.nextFloat() * 0.25F;
            p.life = life + r.nextInt(life / 2 + 1);
            p.fadeIn = 0.25F;
            p.fadePow = 0.8F;
            p.delay = r.nextInt(6);
            spawn(p);
        }
    }

    /** 地面放射状速度线，从 center 往外飞。 */
    public static void speedLines(Vec3 center, int n, float r0, int color, RandomSource r) {
        for (int i = 0; i < n; i++) {
            double a = r.nextDouble() * Math.PI * 2;
            float dx = (float) Math.cos(a), dz = (float) Math.sin(a);
            double d = r0 * (0.6 + 0.6 * r.nextDouble());
            P p = make(STREAK, true, AXIS).at(center.x + dx * d, center.y + 0.1 + r.nextDouble() * 0.3, center.z + dz * d);
            p.axis(dx, 0, dz);
            p.size(0.12F, 0.06F);
            p.stretch = 18 + r.nextFloat() * 18;
            double sp = 0.7 + r.nextDouble() * 0.6;
            p.vel(dx * sp, 0, dz * sp);
            p.drag = 0.82F;
            p.color = color;
            p.life = 7 + r.nextInt(4);
            p.fadePow = 1.1F;
            spawn(p);
        }
    }

    /** 往外翻滚的尘土（半透明）。 */
    public static void dust(Vec3 center, int n, float radius, int color, RandomSource r) {
        for (int i = 0; i < n; i++) {
            double a = r.nextDouble() * Math.PI * 2;
            double d = radius * r.nextDouble();
            P p = make(SMOKE, false, BILLBOARD).at(center.x + Math.cos(a) * d, center.y + 0.3, center.z + Math.sin(a) * d);
            double sp = 0.12 + r.nextDouble() * 0.2;
            p.vel(Math.cos(a) * sp, 0.02 + r.nextDouble() * 0.05, Math.sin(a) * sp);
            p.drag = 0.88F;
            p.size(0.8F, 2.4F + r.nextFloat());
            p.color = color;
            p.alpha = 0.45F;
            p.rot = r.nextFloat() * Mth.TWO_PI;
            p.spin = (r.nextFloat() - 0.5F) * 0.06F;
            p.life = 22 + r.nextInt(12);
            p.fadeIn = 0.1F;
            p.fadePow = 1.0F;
            spawn(p);
        }
    }

    /** 往上飘的余烬。 */
    public static void embers(Vec3 center, int n, float radius, int color, RandomSource r) {
        for (int i = 0; i < n; i++) {
            P p = make(DOT, true, BILLBOARD).at(center.x + (r.nextDouble() - 0.5) * radius * 2,
                    center.y + r.nextDouble() * radius, center.z + (r.nextDouble() - 0.5) * radius * 2);
            p.vel((r.nextDouble() - 0.5) * 0.06, 0.03 + r.nextDouble() * 0.08, (r.nextDouble() - 0.5) * 0.06);
            p.size(0.09F + r.nextFloat() * 0.06F, 0.04F);
            p.color = color;
            p.gravity = -0.002F;
            p.drag = 0.95F;
            p.flicker = 0.5F;
            p.life = 25 + r.nextInt(20);
            p.fadeIn = 0.05F;
            p.fadePow = 1.0F;
            spawn(p);
        }
    }

    /** 沿 dir 方向锥形飞散的火花。 */
    public static void sparks(Vec3 at, Vec3 dir, int n, float speed, float spread, int color, RandomSource r) {
        for (int i = 0; i < n; i++) {
            Vec3 d = new Vec3(dir.x + (r.nextDouble() - 0.5) * 2 * spread, dir.y + (r.nextDouble() - 0.5) * 2 * spread,
                    dir.z + (r.nextDouble() - 0.5) * 2 * spread).normalize();
            double sp = speed * (0.5 + r.nextDouble());
            P p = make(SPARK, true, VELOCITY).at(at).vel(d.x * sp, d.y * sp, d.z * sp);
            p.size(0.07F, 0.03F);
            p.stretch = 2.5F;
            p.color = r.nextFloat() < 0.3F ? 0xFFFFFF : color;
            p.gravity = 0.03F;
            p.drag = 0.86F;
            p.life = 7 + r.nextInt(6);
            spawn(p);
        }
    }

    // ------------------------------------------------------------------ 逐帧几何

    /**
     * 蓄力能量刃：沿刀身方向长出的锯齿状光刃（参考片段里举刀时刀身喷出的巨大光刃）。
     * 绕轴朝向镜头，外层主色、内层白，长度与宽度随 grow 变化并轻微抖动。
     */
    public static void energyBlade(SaScript.Ctx ctx, Vec3 base, Vec3 dir, float length, float width,
            BladeVfxStyle.Palette pal, float intensity, float time) {
        if (length < 0.05F || intensity <= 0.01F) return;
        Vec3 cam = ctx.camera().getPosition();
        VertexConsumer out = ctx.buffers().getBuffer(BladeVfxTextures.atlasAdd());
        float k = intensity * SenDimsConfig.BLADE_VFX_INTENSITY.get().floatValue();
        for (int layer = 0; layer < 3; layer++) {
            float jitter = 1.0F + 0.08F * Mth.sin(time * (3.1F + layer) + layer * 1.7F);
            float w = width * (layer == 0 ? 1.0F : layer == 1 ? 0.6F : 0.28F) * jitter;
            float len = length * (layer == 0 ? 1.0F : layer == 1 ? 0.92F : 0.85F);
            int color = layer == 0 ? pal.primary() : layer == 1 ? BladeVfxStyle.mix(pal.primary(), 0xFFFFFF, 0.5F) : 0xFFFFFF;
            float a = k * (layer == 0 ? 0.8F : layer == 1 ? 0.9F : 1.0F);
            axisQuad(out, ctx.pose(), ctx.normal(), base.subtract(cam), dir, len, w, layer == 2 ? BEAM : SPIKE, color, a,
                    layer == 0 && ((int) (time * 6) & 1) == 1);
        }
    }

    /** 沿 dir、从 base 出发长 len 的面片，绕轴朝向镜头（相对镜头坐标）。flip 左右翻转贴图（抖动用）。 */
    static void axisQuad(VertexConsumer out, Matrix4f pose, Matrix3f normal, Vec3 base, Vec3 dir, float len, float width,
            int cell, int color, float k, boolean flip) {
        double dx = dir.x, dy = dir.y, dz = dir.z;
        double cx = base.x + dx * len * 0.5, cy = base.y + dy * len * 0.5, cz = base.z + dz * len * 0.5;
        double sx = dy * cz - dz * cy, sy = dz * cx - dx * cz, sz = dx * cy - dy * cx;
        double sl = Math.sqrt(sx * sx + sy * sy + sz * sz);
        if (sl < 1.0E-6) return;
        double h = width * 0.5 / sl;
        sx *= h;
        sy *= h;
        sz *= h;
        float u0 = BladeVfxTextures.u0(cell), u1 = BladeVfxTextures.u1(cell);
        float v0 = BladeVfxTextures.v0(cell), v1 = BladeVfxTextures.v1(cell);
        if (flip) {
            float t = u0;
            u0 = u1;
            u1 = t;
        }
        float bx = (float) base.x, by = (float) base.y, bz = (float) base.z;
        float tx = (float) (base.x + dx * len), ty = (float) (base.y + dy * len), tz = (float) (base.z + dz * len);
        // 贴图的 v1 在刀根、v0 在尖端
        float[][] q = {
                {(float) (bx - sx), (float) (by - sy), (float) (bz - sz), u0, v1},
                {(float) (bx + sx), (float) (by + sy), (float) (bz + sz), u1, v1},
                {(float) (tx + sx), (float) (ty + sy), (float) (tz + sz), u1, v0},
                {(float) (tx - sx), (float) (ty - sy), (float) (tz - sz), u0, v0}};
        for (int i = 0; i < 4; i++) VfxDraw.add(out, pose, normal, q[i][0], q[i][1], q[i][2], q[i][3], q[i][4], color, k);
        for (int i = 3; i >= 0; i--) VfxDraw.add(out, pose, normal, q[i][0], q[i][1], q[i][2], q[i][3], q[i][4], color, k);
    }
}
