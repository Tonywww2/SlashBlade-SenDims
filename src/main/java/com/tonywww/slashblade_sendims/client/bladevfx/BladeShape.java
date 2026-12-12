package com.tonywww.slashblade_sendims.client.bladevfx;

import com.tonywww.slashblade_sendims.bladevfx.BladeVfxTable;
import mods.flammpfeil.slashblade.client.renderer.model.obj.Face;
import mods.flammpfeil.slashblade.client.renderer.model.obj.GroupObject;
import mods.flammpfeil.slashblade.client.renderer.model.obj.Vertex;
import mods.flammpfeil.slashblade.client.renderer.model.obj.WavefrontObject;
import net.minecraft.util.Mth;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 刀身部件（"blade" / "blade_damaged"）的外形，决定刀光丝带覆盖刀身的哪一段。
 * <p>
 * 轴：部件里离原点最远的顶点方向为刀尖，全部顶点沿它投影得到范围 [min, max]（min 在刀柄一端）。
 * 刃起点 edge：护手的末端，占 [min, max] 的比例；厚度 trail：丝带从刀尖往回盖住刃长的比例，宽刃的刀更厚。
 * 刀表（blades.json 的 edge / trail，由 tools/blade_vfx/measure_shapes.py 量出并人工校过）优先；
 * 不在表里的刀和断刀用这里按同一算法现量的结果。每个模型只量一次。
 */
final class BladeShape {
    /** 没有明显护手时的刃起点。 */
    static final float DEFAULT_EDGE = 0.25F;
    private static final int BINS = 64;
    private static final Map<WavefrontObject, Map<String, BladeShape>> CACHE = new WeakHashMap<>();
    private static final BladeShape NONE = new BladeShape(0, 0, 0, 0, 0, DEFAULT_EDGE, 0.78F);

    final float ax, ay, az, min, max;
    final float edge, trail;

    private BladeShape(float ax, float ay, float az, float min, float max, float edge, float trail) {
        this.ax = ax;
        this.ay = ay;
        this.az = az;
        this.min = min;
        this.max = max;
        this.edge = edge;
        this.trail = trail;
    }

    /** 部件不存在或退化时返回 null。 */
    static BladeShape of(WavefrontObject model, String target) {
        BladeShape shape = CACHE.computeIfAbsent(model, m -> new HashMap<>())
                .computeIfAbsent(target, t -> measure(model, t));
        return shape == NONE ? null : shape;
    }

    /** 丝带的起点在轴上的投影：表里有这把刀（且刀没断）就用表里的值，否则用现量的。 */
    float ribbonStart(BladeVfxTable.Entry entry, boolean damaged) {
        float e = edge, t = trail;
        if (!damaged && entry != null && !Float.isNaN(entry.edge())) e = entry.edge();
        if (!damaged && entry != null && !Float.isNaN(entry.trail())) t = entry.trail();
        float from = e + (1 - Mth.clamp(t, 0.05F, 1)) * (1 - e);
        return Mth.lerp(from, min, max);
    }

    float length() {
        return max - min;
    }

    // ------------------------------------------------------------------ 量形状

    private static BladeShape measure(WavefrontObject model, String target) {
        GroupObject group = null;
        for (GroupObject g : model.groupObjects) {
            if (g.name != null && g.name.equals(target)) {
                group = g;
                break;
            }
        }
        if (group == null || group.faces.isEmpty()) return NONE;
        // 轴与范围（极值总在顶点上）
        float tx = 0, ty = 0, tz = 0, best = -1;
        for (Face f : group.faces) {
            for (Vertex v : f.vertices) {
                float d = v.x * v.x + v.y * v.y + v.z * v.z;
                if (d > best) {
                    best = d;
                    tx = v.x;
                    ty = v.y;
                    tz = v.z;
                }
            }
        }
        float len = Mth.sqrt(best);
        if (len < 1.0E-4F) return NONE;
        float ax = tx / len, ay = ty / len, az = tz / len;
        float min = Float.MAX_VALUE, max = -Float.MAX_VALUE;
        for (Face f : group.faces) {
            for (Vertex v : f.vertices) {
                float p = v.x * ax + v.y * ay + v.z * az;
                min = Math.min(min, p);
                max = Math.max(max, p);
            }
        }
        if (max - min < 1.0E-4F) return NONE;
        Profile profile = new Profile(group, ax, ay, az, min, max);
        float edge = profile.guardEnd();
        float trail = profile.trail(edge);
        return new BladeShape(ax, ay, az, min, max, edge, trail);
    }

    /**
     * 沿轴分 64 段的截面：每段在刃宽方向 u 与厚度方向 w 上的范围。刃宽方向取刀尖一半截面的主方向。
     * 面上按三角形内的网格取点，避免只有顶点时中段空缺。
     */
    private static final class Profile {
        private static final int GRID = 4;
        final float ax, ay, az, min, max;
        // 垂直于轴的一组基
        final float e1x, e1y, e1z, e2x, e2y, e2z;
        final float[] umin = new float[BINS], umax = new float[BINS], wmin = new float[BINS], wmax = new float[BINS];
        final boolean[] filled = new boolean[BINS];
        float ux, uy;
        // PCA 累加
        double n, sx, sy, sxx, syy, sxy;
        boolean pca;

        Profile(GroupObject group, float ax, float ay, float az, float min, float max) {
            this.ax = ax;
            this.ay = ay;
            this.az = az;
            this.min = min;
            this.max = max;
            float rx = Math.abs(ax) < 0.9F ? 1 : 0, ry = Math.abs(ax) < 0.9F ? 0 : 1;
            // e1 = a × ref
            float cx = ay * 0 - az * ry, cy = az * rx - ax * 0, cz = ax * ry - ay * rx;
            float cl = Mth.sqrt(cx * cx + cy * cy + cz * cz);
            e1x = cx / cl;
            e1y = cy / cl;
            e1z = cz / cl;
            e2x = ay * e1z - az * e1y;
            e2y = az * e1x - ax * e1z;
            e2z = ax * e1y - ay * e1x;
            pca = true;
            walk(group);
            double mx = sx / Math.max(n, 1), my = sy / Math.max(n, 1);
            double cxx = sxx - n * mx * mx, cyy = syy - n * my * my, cxy = sxy - n * mx * my;
            double ang = 0.5 * Math.atan2(2 * cxy, cxx - cyy);
            ux = (float) Math.cos(ang);
            uy = (float) Math.sin(ang);
            pca = false;
            walk(group);
        }

        private void walk(GroupObject group) {
            for (Face f : group.faces) {
                Vertex[] vs = f.vertices;
                if (vs.length < 3) continue;
                for (int k = 1; k < vs.length - 1; k++) {
                    Vertex p0 = vs[0], p1 = vs[k], p2 = vs[k + 1];
                    // 三角形上 4 等分的重心坐标网格（15 个点），与 measure_shapes.py 一致
                    for (int a = 0; a <= GRID; a++) {
                        for (int b = 0; b <= GRID - a; b++) {
                            int c = GRID - a - b;
                            point((p0.x * a + p1.x * b + p2.x * c) / GRID, (p0.y * a + p1.y * b + p2.y * c) / GRID,
                                    (p0.z * a + p1.z * b + p2.z * c) / GRID);
                        }
                    }
                }
            }
        }

        private void point(float x, float y, float z) {
            float t = x * ax + y * ay + z * az;
            float qx = x - t * ax, qy = y - t * ay, qz = z - t * az;
            float px = qx * e1x + qy * e1y + qz * e1z, py = qx * e2x + qy * e2y + qz * e2z;
            if (pca) {
                if (t >= min + 0.5F * (max - min)) {
                    n++;
                    sx += px;
                    sy += py;
                    sxx += (double) px * px;
                    syy += (double) py * py;
                    sxy += (double) px * py;
                }
                return;
            }
            int b = Math.min(BINS - 1, Math.max(0, (int) ((t - min) / (max - min + 1.0E-9F) * BINS)));
            float du = px * ux + py * uy, dw = -px * uy + py * ux;
            if (!filled[b]) {
                filled[b] = true;
                umin[b] = umax[b] = du;
                wmin[b] = wmax[b] = dw;
            } else {
                umin[b] = Math.min(umin[b], du);
                umax[b] = Math.max(umax[b], du);
                wmin[b] = Math.min(wmin[b], dw);
                wmax[b] = Math.max(wmax[b], dw);
            }
        }

        /** 护手末端：刀柄一半里厚度最大的截面，明显厚过刀尖段（2.5 倍）才算护手，往刀尖走到厚度降到一半为止。 */
        float guardEnd() {
            float tmax = -1;
            int at = -1;
            for (int b = (int) (0.05 * BINS); b < (int) (0.65 * BINS); b++) {
                if (!filled[b]) continue;
                float th = wmax[b] - wmin[b];
                if (th >= tmax) {
                    tmax = th;
                    at = b;
                }
            }
            if (at < 0) return DEFAULT_EDGE;
            float[] tip = new float[BINS];
            int m = 0;
            for (int b = (int) (0.7 * BINS); b < BINS; b++) if (filled[b]) tip[m++] = wmax[b] - wmin[b];
            float median = median(tip, m);
            if (tmax <= 2.5F * Math.max(median, 1.0E-6F)) return DEFAULT_EDGE;
            while (at + 1 < BINS && (!filled[at + 1] || wmax[at + 1] - wmin[at + 1] > 0.5F * tmax)) at++;
            return (at + 1) / (float) BINS;
        }

        /** 刀光厚度：刃宽与刃长之比越大（宽刃、大剑）丝带越厚。 */
        float trail(float edge) {
            float[] widths = new float[BINS];
            int m = 0;
            for (int b = (int) (edge * BINS) + 1; b < BINS; b++) if (filled[b]) widths[m++] = umax[b] - umin[b];
            float length = max - min, span = (1 - edge) * length;
            float ratio = span > 1.0E-6F ? median(widths, m) / span : 0;
            // 很小或看不见的模型按普通太刀算
            if (length < 20) ratio = 0.038F;
            return Mth.clamp(0.78F + 4 * (ratio - 0.038F), 0.65F, 1.0F);
        }

        private static float median(float[] values, int count) {
            if (count == 0) return 0;
            float[] v = Arrays.copyOf(values, count);
            Arrays.sort(v);
            return count % 2 == 1 ? v[count / 2] : (v[count / 2 - 1] + v[count / 2]) * 0.5F;
        }
    }
}
