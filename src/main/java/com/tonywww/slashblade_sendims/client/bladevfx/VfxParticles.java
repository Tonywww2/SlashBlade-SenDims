package com.tonywww.slashblade_sendims.client.bladevfx;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tonywww.slashblade_sendims.config.SenDimsConfig;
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

import java.util.ArrayList;
import java.util.List;

/**
 * 刀特效自己的轻量粒子：不走原版粒子管理器，客户端每 tick 更新，AFTER_PARTICLES 一次画完。
 * 命中反馈和 SA 特效共用。总数受 {@code particleBudget} 限制，满了丢弃新的。
 */
public final class VfxParticles {
    /** 朝向镜头的面片。 */
    public static final int BILLBOARD = 0;
    /** 沿速度拉长的面片（火花）。 */
    public static final int VELOCITY = 1;
    /** 固定在某个平面上的面片（地面冲击环、法阵）。 */
    public static final int FLAT = 2;
    /** 沿固定轴拉长、绕轴朝向镜头的面片（光柱、能量刃、速度线）。 */
    public static final int AXIS = 3;
    /** 闪烁的锯齿电弧。 */
    public static final int ARC = 4;

    private static final List<P> LIVE = new ArrayList<>();
    /** 每 tick 最多新生成多少颗，防止一次打中大群怪时尖峰。 */
    private static final int SPAWN_PER_TICK = 260;
    private static int spawnedThisTick;
    private static ClientLevel level;

    private VfxParticles() {
    }

    /** 一颗粒子。字段直接改，生成后交给 {@link #spawn}。 */
    public static final class P {
        public int cell = BladeVfxTextures.DOT;
        public boolean additive = true;
        public int mode = BILLBOARD;
        public double x, y, z;
        double ox, oy, oz;
        public double vx, vy, vz;
        public float size0 = 0.2F, size1 = 0.2F;
        public int color = 0xFFFFFF;
        public float alpha = 1.0F;
        /** 淡出指数：越大越早变暗。 */
        public float fadePow = 1.5F;
        /** 前多少比例的寿命淡入。 */
        public float fadeIn = 0.0F;
        public int age, life = 10;
        public int delay;
        public float rot, spin;
        public float gravity, drag = 1.0F;
        /** VELOCITY：长度 = size × stretch + 速度 × 2；AXIS：长度 = size × stretch。 */
        public float stretch = 1.0F;
        /** FLAT 的法线、AXIS 的轴。 */
        public float nx, ny = 1.0F, nz;
        /** AXIS：true 表示从 (x,y,z) 往轴向长出去，false 表示以它为中心。 */
        public boolean anchored;
        public float flicker;
        /** 跟随的实体 ID，-1 不跟随；跟随时 (x,y,z) 是相对实体脚下的偏移。 */
        public int follow = -1;
        /** ARC 的终点（相对起点）。 */
        public float ax, ay, az;
        float[] arc;
        float seed;

        public P at(double x, double y, double z) {
            this.x = this.ox = x;
            this.y = this.oy = y;
            this.z = this.oz = z;
            return this;
        }

        public P at(Vec3 p) {
            return at(p.x, p.y, p.z);
        }

        public P vel(double x, double y, double z) {
            vx = x;
            vy = y;
            vz = z;
            return this;
        }

        public P size(float a, float b) {
            size0 = a;
            size1 = b;
            return this;
        }

        public P axis(float x, float y, float z) {
            float l = Mth.sqrt(x * x + y * y + z * z);
            if (l < 1.0E-5F) l = 1;
            nx = x / l;
            ny = y / l;
            nz = z / l;
            return this;
        }
    }

    public static P make(int cell, boolean additive, int mode) {
        P p = new P();
        p.cell = cell;
        p.additive = additive;
        p.mode = mode;
        return p;
    }

    public static boolean hasRoom(int count) {
        return LIVE.size() + count <= SenDimsConfig.BLADE_VFX_PARTICLE_BUDGET.get();
    }

    public static void spawn(P p) {
        if (spawnedThisTick >= SPAWN_PER_TICK || LIVE.size() >= SenDimsConfig.BLADE_VFX_PARTICLE_BUDGET.get()) return;
        spawnedThisTick++;
        p.ox = p.x;
        p.oy = p.y;
        p.oz = p.z;
        p.seed = (float) Math.random() * 1000F;
        LIVE.add(p);
    }

    public static int count() {
        return LIVE.size();
    }

    public static void clear() {
        LIVE.clear();
    }

    public static void tick() {
        spawnedThisTick = 0;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != level) {
            LIVE.clear();
            level = mc.level;
        }
        if (level == null || mc.isPaused()) return;
        // 特效关掉后不再留着上一段的粒子
        if (!com.tonywww.slashblade_sendims.bladevfx.BladeVfxTable.enabled()) {
            LIVE.clear();
            return;
        }
        RandomSource random = level.random;
        for (int i = LIVE.size() - 1; i >= 0; i--) {
            P p = LIVE.get(i);
            if (p.delay > 0) {
                p.delay--;
                continue;
            }
            p.ox = p.x;
            p.oy = p.y;
            p.oz = p.z;
            p.x += p.vx;
            p.y += p.vy;
            p.z += p.vz;
            p.vy -= p.gravity;
            p.vx *= p.drag;
            p.vy *= p.drag;
            p.vz *= p.drag;
            p.rot += p.spin;
            if (p.mode == ARC) p.arc = null;
            if (++p.age >= p.life) {
                int last = LIVE.size() - 1;
                LIVE.set(i, LIVE.get(last));
                LIVE.remove(last);
            }
        }
    }

    /** 画全部粒子；pose 是 AFTER_PARTICLES 的视图矩阵（只含镜头旋转）。 */
    public static void render(Matrix4f pose, Matrix3f normal, Camera camera, float partialTick,
            MultiBufferSource buffers) {
        if (LIVE.isEmpty() || level == null) return;
        Vec3 cam = camera.getPosition();
        Vector3f left = camera.getLeftVector();
        Vector3f up = camera.getUpVector();
        VertexConsumer add = buffers.getBuffer(BladeVfxTextures.atlasAdd());
        VertexConsumer alpha = buffers.getBuffer(BladeVfxTextures.atlasAlpha());
        float intensity = SenDimsConfig.BLADE_VFX_INTENSITY.get().floatValue();
        double maxDistance = SenDimsConfig.BLADE_VFX_MAX_DISTANCE.get();
        double maxSqr = maxDistance * maxDistance;
        for (P p : LIVE) {
            if (p.delay > 0) continue;
            float t = Mth.clamp((p.age + partialTick) / p.life, 0, 1);
            double px = Mth.lerp(partialTick, p.ox, p.x);
            double py = Mth.lerp(partialTick, p.oy, p.y);
            double pz = Mth.lerp(partialTick, p.oz, p.z);
            if (p.follow >= 0) {
                Entity e = level.getEntity(p.follow);
                if (e == null) continue;
                Vec3 base = e.getPosition(partialTick);
                px += base.x;
                py += base.y;
                pz += base.z;
            }
            double rx = px - cam.x, ry = py - cam.y, rz = pz - cam.z;
            if (rx * rx + ry * ry + rz * rz > maxSqr) continue;
            float a = p.alpha * (float) Math.pow(1.0F - t, p.fadePow);
            if (p.fadeIn > 0 && t < p.fadeIn) a *= t / p.fadeIn;
            if (p.flicker > 0) {
                float f = (float) Math.sin((p.age + partialTick) * 2.3F + p.seed) * 0.5F + 0.5F;
                a *= 1.0F - p.flicker * f;
            }
            if (a <= 0.003F) continue;
            float size = Mth.lerp(1 - (1 - t) * (1 - t), p.size0, p.size1);
            VertexConsumer out = p.additive ? add : alpha;
            float k = p.additive ? a * intensity : a;
            switch (p.mode) {
                case VELOCITY -> velocity(out, pose, normal, p, (float) rx, (float) ry, (float) rz, size, k, partialTick);
                case FLAT -> flat(out, pose, normal, p, (float) rx, (float) ry, (float) rz, size, k);
                case AXIS -> axis(out, pose, normal, p, (float) rx, (float) ry, (float) rz, size, k);
                case ARC -> arc(out, pose, normal, p, (float) rx, (float) ry, (float) rz, size, k);
                default -> billboard(out, pose, normal, p, (float) rx, (float) ry, (float) rz, size, k, left, up);
            }
        }
    }

    private static void emit(VertexConsumer out, Matrix4f pose, Matrix3f normal, P p, float x, float y, float z,
            float u, float v, float k) {
        if (p.additive) VfxDraw.add(out, pose, normal, x, y, z, u, v, p.color, k);
        else VfxDraw.alpha(out, pose, normal, x, y, z, u, v, p.color, k);
    }

    /** 四个角：c ± a ± b。加色材质有背面剔除，正反两面都画。 */
    private static void quad(VertexConsumer out, Matrix4f pose, Matrix3f normal, P p, float cx, float cy, float cz,
            float ax, float ay, float az, float bx, float by, float bz, float k) {
        float u0 = BladeVfxTextures.u0(p.cell), v0 = BladeVfxTextures.v0(p.cell);
        float u1 = BladeVfxTextures.u1(p.cell), v1 = BladeVfxTextures.v1(p.cell);
        emit(out, pose, normal, p, cx - ax - bx, cy - ay - by, cz - az - bz, u0, v1, k);
        emit(out, pose, normal, p, cx + ax - bx, cy + ay - by, cz + az - bz, u1, v1, k);
        emit(out, pose, normal, p, cx + ax + bx, cy + ay + by, cz + az + bz, u1, v0, k);
        emit(out, pose, normal, p, cx - ax + bx, cy - ay + by, cz - az + bz, u0, v0, k);
        if (p.additive) {
            emit(out, pose, normal, p, cx - ax + bx, cy - ay + by, cz - az + bz, u0, v0, k);
            emit(out, pose, normal, p, cx + ax + bx, cy + ay + by, cz + az + bz, u1, v0, k);
            emit(out, pose, normal, p, cx + ax - bx, cy + ay - by, cz + az - bz, u1, v1, k);
            emit(out, pose, normal, p, cx - ax - bx, cy - ay - by, cz - az - bz, u0, v1, k);
        }
    }

    private static void billboard(VertexConsumer out, Matrix4f pose, Matrix3f normal, P p, float x, float y, float z,
            float size, float k, Vector3f left, Vector3f up) {
        float c = Mth.cos(p.rot), s = Mth.sin(p.rot);
        float h = size * 0.5F;
        float w = h * p.stretch;
        float ax = (left.x() * c + up.x() * s) * w, ay = (left.y() * c + up.y() * s) * w, az = (left.z() * c + up.z() * s) * w;
        float bx = (-left.x() * s + up.x() * c) * h, by = (-left.y() * s + up.y() * c) * h, bz = (-left.z() * s + up.z() * c) * h;
        quad(out, pose, normal, p, x, y, z, ax, ay, az, bx, by, bz, k);
    }

    private static void velocity(VertexConsumer out, Matrix4f pose, Matrix3f normal, P p, float x, float y, float z,
            float size, float k, float partialTick) {
        float dx = (float) p.vx, dy = (float) p.vy, dz = (float) p.vz;
        float speed = Mth.sqrt(dx * dx + dy * dy + dz * dz);
        if (speed < 1.0E-4F) {
            dx = 0;
            dy = 1;
            dz = 0;
            speed = 1.0E-4F;
        }
        dx /= speed;
        dy /= speed;
        dz /= speed;
        float len = size * p.stretch + speed * 2.0F;
        // 宽度方向 = 速度 × 视线
        float sx = dy * z - dz * y, sy = dz * x - dx * z, sz = dx * y - dy * x;
        float sl = Mth.sqrt(sx * sx + sy * sy + sz * sz);
        if (sl < 1.0E-5F) return;
        float h = size * 0.5F / sl;
        float half = len * 0.5F;
        // 头在前、尾在后：中心往回退半个长度
        quad(out, pose, normal, p, x - dx * half, y - dy * half, z - dz * half,
                dx * half, dy * half, dz * half, sx * h, sy * h, sz * h, k);
    }

    private static void flat(VertexConsumer out, Matrix4f pose, Matrix3f normal, P p, float x, float y, float z,
            float size, float k) {
        // 平面内两个基向量
        float ax, ay, az;
        if (Math.abs(p.ny) < 0.9F) {
            ax = p.nz;
            ay = 0;
            az = -p.nx;
        } else {
            ax = 1;
            ay = 0;
            az = 0;
        }
        float al = Mth.sqrt(ax * ax + ay * ay + az * az);
        ax /= al;
        ay /= al;
        az /= al;
        float bx = p.ny * az - p.nz * ay, by = p.nz * ax - p.nx * az, bz = p.nx * ay - p.ny * ax;
        float c = Mth.cos(p.rot), s = Mth.sin(p.rot);
        float h = size * 0.5F;
        float w = h * p.stretch;
        float ux = (ax * c + bx * s) * w, uy = (ay * c + by * s) * w, uz = (az * c + bz * s) * w;
        float vx = (-ax * s + bx * c) * h, vy = (-ay * s + by * c) * h, vz = (-az * s + bz * c) * h;
        quad(out, pose, normal, p, x, y, z, ux, uy, uz, vx, vy, vz, k);
    }

    private static void axis(VertexConsumer out, Matrix4f pose, Matrix3f normal, P p, float x, float y, float z,
            float size, float k) {
        float len = size * p.stretch;
        float half = len * 0.5F;
        float cx = x, cy = y, cz = z;
        if (p.anchored) {
            cx += p.nx * half;
            cy += p.ny * half;
            cz += p.nz * half;
        }
        float sx = p.ny * cz - p.nz * cy, sy = p.nz * cx - p.nx * cz, sz = p.nx * cy - p.ny * cx;
        float sl = Mth.sqrt(sx * sx + sy * sy + sz * sz);
        if (sl < 1.0E-5F) return;
        float h = size * 0.5F / sl;
        // 贴图的 v 方向沿轴：v0 在轴的正方向一端
        quad(out, pose, normal, p, cx, cy, cz, sx * h, sy * h, sz * h, p.nx * half, p.ny * half, p.nz * half, k);
    }

    private static void arc(VertexConsumer out, Matrix4f pose, Matrix3f normal, P p, float x, float y, float z,
            float size, float k) {
        int n = 7;
        if (p.arc == null) {
            p.arc = new float[(n + 1) * 3];
            RandomSource r = RandomSource.create();
            for (int i = 0; i <= n; i++) {
                float f = i / (float) n;
                float j = (i == 0 || i == n) ? 0 : 0.18F;
                float lx = p.ax * f + (r.nextFloat() - 0.5F) * 2 * j * Mth.sqrt(p.ax * p.ax + p.ay * p.ay + p.az * p.az);
                float ly = p.ay * f + (r.nextFloat() - 0.5F) * 2 * j * Mth.sqrt(p.ax * p.ax + p.ay * p.ay + p.az * p.az);
                float lz = p.az * f + (r.nextFloat() - 0.5F) * 2 * j * Mth.sqrt(p.ax * p.ax + p.ay * p.ay + p.az * p.az);
                p.arc[i * 3] = lx;
                p.arc[i * 3 + 1] = ly;
                p.arc[i * 3 + 2] = lz;
            }
        }
        for (int i = 0; i < n; i++) {
            float x0 = x + p.arc[i * 3], y0 = y + p.arc[i * 3 + 1], z0 = z + p.arc[i * 3 + 2];
            float x1 = x + p.arc[i * 3 + 3], y1 = y + p.arc[i * 3 + 4], z1 = z + p.arc[i * 3 + 5];
            float dx = x1 - x0, dy = y1 - y0, dz = z1 - z0;
            float mx = (x0 + x1) * 0.5F, my = (y0 + y1) * 0.5F, mz = (z0 + z1) * 0.5F;
            float sx = dy * mz - dz * my, sy = dz * mx - dx * mz, sz = dx * my - dy * mx;
            float sl = Mth.sqrt(sx * sx + sy * sy + sz * sz);
            if (sl < 1.0E-6F) continue;
            float h = size * 0.5F / sl;
            quad(out, pose, normal, p, mx, my, mz, sx * h, sy * h, sz * h, dx * 0.5F, dy * 0.5F, dz * 0.5F, k);
        }
    }
}
