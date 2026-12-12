package com.tonywww.slashblade_sendims.client.bladevfx;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tonywww.slashblade_sendims.config.SenDimsConfig;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;


/**
 * 把轨迹采样连成丝带：相邻采样之间用 Catmull-Rom 插值补成平滑弧线，
 * 横截面从刀根到刀尖分几段，用顶点色做出「内侧暗、主体主色、刃口白芯、外缘细刃线」的层次。
 * 主体用半透明材质，白芯用加色材质；两层分两遍画（每把刀的贴图各不相同，同一缓冲不能交错写）。
 * 每把刀的 {@link BladeVfxVariation} 调整层的位置、透明度、留存时长、条纹采样和沿轨迹的起伏。
 */
final class TrailMesh {
    private static final float[] BODY_A = {0.0F, 0.22F, 0.42F, 0.55F, 0.70F, 0.45F};
    private static final float[] DARK_A = {0.0F, 0.38F, 0.58F, 0.68F, 0.75F, 0.5F};

    private TrailMesh() {
    }

    // 复用的缓冲（只在渲染线程用），避免每帧为每条轨迹分配对象
    private static double[] sb = new double[0], st = new double[0], stime = new double[0];
    private static boolean[] scut = new boolean[0];
    private static double[] rb = new double[0], rt = new double[0], rtime = new double[0];
    private static int[] stripStart = new int[8], stripEnd = new int[8];

    private static void ensureSamples(int n) {
        if (stime.length < n) {
            sb = new double[n * 3];
            st = new double[n * 3];
            stime = new double[n];
            scut = new boolean[n];
        }
    }

    private static void ensureRows(int n) {
        if (rtime.length < n) {
            int cap = Math.max(n, rtime.length * 2);
            rb = java.util.Arrays.copyOf(rb, cap * 3);
            rt = java.util.Arrays.copyOf(rt, cap * 3);
            rtime = java.util.Arrays.copyOf(rtime, cap);
        }
    }

    /**
     * @param detail 每段最多补几个横截面（近处 12，远处少）
     */
    static void draw(BladeTrailClient.Trail trail, double now, Matrix4f pose, Matrix3f normal,
            double cx, double cy, double cz, MultiBufferSource buffers, int detail) {
        BladeVfxStyle.Palette pal = trail.palette;
        int n = trail.samples.size();
        ensureSamples(n);
        int i = 0;
        for (BladeTrailClient.Sample s : trail.samples) {
            sb[i * 3] = s.bx(); sb[i * 3 + 1] = s.by(); sb[i * 3 + 2] = s.bz();
            st[i * 3] = s.tx(); st[i * 3 + 1] = s.ty(); st[i * 3 + 2] = s.tz();
            stime[i] = s.time();
            scut[i] = s.cut();
            i++;
        }
        // 断开处分段，每段补点后存进行缓冲
        int strips = 0, rows = 0, start = 0;
        for (i = 1; i <= n; i++) {
            if (i == n || scut[i]) {
                if (i - start >= 2) {
                    if (strips == stripStart.length) {
                        stripStart = java.util.Arrays.copyOf(stripStart, strips * 2);
                        stripEnd = java.util.Arrays.copyOf(stripEnd, strips * 2);
                    }
                    stripStart[strips] = rows;
                    rows = subdivide(start, i, rows, detail);
                    stripEnd[strips] = rows;
                    strips++;
                }
                start = i;
            }
        }
        if (strips == 0) return;
        Ctx ctx = new Ctx(pal, now, (trail.entityId & 15) / 16.0F, pose, normal, cx, cy, cz);
        ctx.prepare(rows);
        VertexConsumer body = buffers.getBuffer(BladeVfxTextures.trailBody(pal));
        for (int k = 0; k < strips; k++) ctx.body(stripStart[k], stripEnd[k], body);
        VertexConsumer core = buffers.getBuffer(BladeVfxTextures.trailCore(pal));
        for (int k = 0; k < strips; k++) ctx.core(stripStart[k], stripEnd[k], core);
    }

    /** 一条轨迹最多多少个横截面（再长就把补点放稀）。 */
    private static final int ROW_BUDGET = 56;

    /** Catmull-Rom 补点：刀尖每段大约 0.12 格一个横截面（整条超出预算时放稀）。返回写完后的行数。 */
    private static int subdivide(int from, int to, int rows, int detail) {
        int n = to - from;
        double total = 0;
        for (int i = from; i < to - 1; i++) total += dist(i, i + 1);
        double step = Math.max(0.12, total / ROW_BUDGET);
        ensureRows(rows + (n - 1) * detail + 1);
        for (int i = from; i < to - 1; i++) {
            int i0 = Math.max(from, i - 1), i1 = i, i2 = i + 1, i3 = Math.min(to - 1, i + 2);
            int k = Mth.clamp((int) Math.ceil(dist(i1, i2) / step), 1, detail);
            for (int j = 0; j < k; j++) {
                double t = j / (double) k;
                for (int c = 0; c < 3; c++) {
                    rb[rows * 3 + c] = cr(sb[i0 * 3 + c], sb[i1 * 3 + c], sb[i2 * 3 + c], sb[i3 * 3 + c], t);
                    rt[rows * 3 + c] = cr(st[i0 * 3 + c], st[i1 * 3 + c], st[i2 * 3 + c], st[i3 * 3 + c], t);
                }
                rtime[rows] = Mth.lerp(t, stime[i1], stime[i2]);
                rows++;
            }
        }
        int last = to - 1;
        for (int c = 0; c < 3; c++) {
            rb[rows * 3 + c] = sb[last * 3 + c];
            rt[rows * 3 + c] = st[last * 3 + c];
        }
        rtime[rows] = stime[last];
        return rows + 1;
    }

    private static double dist(int a, int b) {
        double dx = st[b * 3] - st[a * 3], dy = st[b * 3 + 1] - st[a * 3 + 1], dz = st[b * 3 + 2] - st[a * 3 + 2];
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private static double cr(double p0, double p1, double p2, double p3, double t) {
        double t2 = t * t, t3 = t2 * t;
        return 0.5 * ((2 * p1) + (-p0 + p2) * t + (2 * p0 - 5 * p1 + 4 * p2 - p3) * t2 + (-p0 + 3 * p1 - 3 * p2 + p3) * t3);
    }

    /** 一条轨迹一帧的绘制参数。 */
    private static final class Ctx {
        final BladeVfxStyle.Palette pal;
        final BladeVfxVariation var;
        final boolean dark, prism;
        final double now, life;
        final float scroll, intensity;
        final Matrix4f pose;
        final Matrix3f normal;
        final double cx, cy, cz;
        final float[] bodyV, coreV;

        Ctx(BladeVfxStyle.Palette pal, double now, float scroll, Matrix4f pose, Matrix3f normal,
                double cx, double cy, double cz) {
            this.pal = pal;
            this.var = pal.var();
            this.dark = pal.style().darkBody;
            this.prism = pal.style() == BladeVfxStyle.PRISM;
            this.now = now;
            this.life = var.life();
            this.scroll = scroll;
            this.intensity = SenDimsConfig.BLADE_VFX_INTENSITY.get().floatValue() * var.coreBoost();
            this.pose = pose;
            this.normal = normal;
            this.cx = cx;
            this.cy = cy;
            this.cz = cz;
            float e = var.edgeShift();
            this.bodyV = new float[]{0.0F, 0.45F + e, 0.78F + e, 0.92F + e * 0.5F, 1.0F - var.rimWidth(), 1.0F};
            this.coreV = new float[]{0.55F + e, 0.80F + e, 0.93F + e * 0.5F, 0.985F, 1.0F};
        }

        // 每个横截面算一次的量（只在渲染线程用）
        private static float[] rowFade = new float[0], rowWobble = new float[0], rowU = new float[0], rowAge = new float[0];
        private static int[] rowPrimary = new int[0];
        /** 非棱彩风格时各层颜色固定，事先算好。 */
        private final int[] bodyCols = new int[6], coreCols = new int[5];

        void prepare(int rows) {
            if (rowFade.length < rows) {
                int cap = Math.max(rows, rowFade.length * 2);
                rowFade = new float[cap];
                rowWobble = new float[cap];
                rowU = new float[cap];
                rowAge = new float[cap];
                rowPrimary = new int[cap];
            }
            for (int r = 0; r < rows; r++) {
                float age = (float) Mth.clamp((now - rtime[r]) / life, 0, 1);
                rowAge[r] = age;
                rowFade[r] = fade(age);
                rowWobble[r] = 1.0F + var.wobbleAmp() * Mth.sin(age * var.wobbleFreq() + var.wobblePhase());
                rowU[r] = age * 0.9F * var.uScale() + scroll;
                rowPrimary[r] = prism ? BladeVfxStyle.hue((float) (now * 0.02 + age * 0.9)) : pal.primary();
            }
            if (!prism) {
                for (int b = 0; b < bodyCols.length; b++) bodyCols[b] = bodyColor(b, pal.primary());
                for (int b = 0; b < coreCols.length; b++) coreCols[b] = coreColor(b, pal.primary());
            }
        }

        private int body(int stop, int r) {
            return prism ? bodyColor(stop, rowPrimary[r]) : bodyCols[stop];
        }

        private int core(int stop, int r) {
            return prism ? coreColor(stop, rowPrimary[r]) : coreCols[stop];
        }

        void body(int from, int to, VertexConsumer out) {
            float[] alphas = dark ? DARK_A : BODY_A;
            float k = var.bodyAlpha();
            for (int i = from; i < to - 1; i++) {
                int r0 = i, r1 = i + 1;
                if (rowAge[r0] >= 1 && rowAge[r1] >= 1) continue;
                float f0 = rowFade[r0] * k, f1 = rowFade[r1] * k;
                float w0 = rowWobble[r0], w1 = rowWobble[r1];
                float u0 = rowU[r0], u1 = rowU[r1];
                for (int b = 0; b < bodyV.length - 1; b++) {
                    float va = bodyV[b], vb = bodyV[b + 1];
                    float aa0 = alphas[b] * f0, ab0 = alphas[b + 1] * f0, aa1 = alphas[b] * f1, ab1 = alphas[b + 1] * f1;
                    if (aa0 + ab0 + aa1 + ab1 < 0.004F) continue;
                    vert(out, r0, va, w0, u0, body(b, r0), aa0, false);
                    vert(out, r1, va, w1, u1, body(b, r1), aa1, false);
                    vert(out, r1, vb, w1, u1, body(b + 1, r1), ab1, false);
                    vert(out, r0, vb, w0, u0, body(b + 1, r0), ab0, false);
                }
            }
        }

        void core(int from, int to, VertexConsumer out) {
            for (int i = from; i < to - 1; i++) {
                int r0 = i, r1 = i + 1;
                float a0 = rowAge[r0], a1 = rowAge[r1];
                if (a0 >= 1 && a1 >= 1) continue;
                float k0 = rowFade[r0] * intensity * (a0 < 0.1F ? 1.25F : 1.0F);
                float k1 = rowFade[r1] * intensity * (a1 < 0.1F ? 1.25F : 1.0F);
                if (k0 + k1 < 0.004F) continue;
                float w0 = rowWobble[r0], w1 = rowWobble[r1];
                float u0 = rowU[r0], u1 = rowU[r1];
                for (int b = 0; b < coreV.length - 1; b++) {
                    float va = coreV[b], vb = coreV[b + 1];
                    int ca0 = core(b, r0), cb0 = core(b + 1, r0);
                    int ca1 = core(b, r1), cb1 = core(b + 1, r1);
                    if ((ca0 | cb0 | ca1 | cb1) == 0) continue;
                    vert(out, r0, va, w0, u0, ca0, k0, true);
                    vert(out, r1, va, w1, u1, ca1, k1, true);
                    vert(out, r1, vb, w1, u1, cb1, k1, true);
                    vert(out, r0, vb, w0, u0, cb0, k0, true);
                    vert(out, r0, vb, w0, u0, cb0, k0, true);
                    vert(out, r1, vb, w1, u1, cb1, k1, true);
                    vert(out, r1, va, w1, u1, ca1, k1, true);
                    vert(out, r0, va, w0, u0, ca0, k0, true);
                }
            }
        }

        private void vert(VertexConsumer out, int r, float v, float wobble, float u, int rgb, float k, boolean add) {
            // 刃口 (v=1) 固定在刀尖轨迹上，往内按起伏收放
            float f = 1.0F - (1.0F - v) * wobble;
            int o = r * 3;
            float x = (float) (rb[o] + (rt[o] - rb[o]) * f - cx);
            float y = (float) (rb[o + 1] + (rt[o + 1] - rb[o + 1]) * f - cy);
            float z = (float) (rb[o + 2] + (rt[o + 2] - rb[o + 2]) * f - cz);
            if (add) VfxDraw.add(out, pose, normal, x, y, z, u, v, rgb, k);
            else VfxDraw.alpha(out, pose, normal, x, y, z, u, v, rgb, k);
        }

        int bodyColor(int stop, int primary) {
            int s = pal.secondary();
            if (dark) {
                return switch (stop) {
                    case 0, 1 -> s;
                    case 2 -> BladeVfxStyle.mix(s, primary, 0.3F);
                    case 3 -> BladeVfxStyle.mix(s, primary, 0.55F);
                    default -> primary;
                };
            }
            return switch (stop) {
                case 0 -> s;
                case 1 -> BladeVfxStyle.mix(s, primary, 0.6F);
                case 2 -> primary;
                case 3 -> BladeVfxStyle.mix(primary, 0xFFFFFF, 0.45F);
                default -> s;
            };
        }

        int coreColor(int stop, int primary) {
            return switch (stop) {
                case 0 -> 0;
                case 1 -> BladeVfxStyle.scale(primary, dark ? 0.12F : 0.28F);
                case 2 -> dark ? BladeVfxStyle.scale(primary, 0.6F) : BladeVfxStyle.scale(pal.core(), 0.75F);
                case 3 -> dark ? BladeVfxStyle.scale(pal.core(), 0.85F) : pal.core();
                default -> BladeVfxStyle.scale(primary, 0.35F);
            };
        }
    }

    private static float fade(float age) {
        float k = 1.0F - age;
        return k <= 0 ? 0 : (float) Math.pow(k, 1.4);
    }
}
