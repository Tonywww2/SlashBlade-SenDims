package com.tonywww.slashblade_sendims.client.bladevfx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.bladevfx.BladeVfxTable;
import com.tonywww.slashblade_sendims.client.performance.IrisShadowPass;
import com.tonywww.slashblade_sendims.config.SenDimsConfig;
import mods.flammpfeil.slashblade.client.renderer.model.obj.WavefrontObject;
import mods.flammpfeil.slashblade.item.ItemSlashBlade;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * 刀轨迹：拔刀剑每次画刀身（{@code BladeRenderState.renderOverrided} 的 "blade" 部件）时记下丝带两端的位置，
 * 攻击时连成一条渐隐的丝带。
 * <p>
 * 丝带只盖刀刃：从刀尖往回到按刀的外形定的位置（{@link BladeShape}，宽刃的刀更厚），不会落到护手和刀柄上。
 * 刀在鞘里（收刀、拔刀、带鞘挥打）时不记：拔刀剑先画刀身再画刀鞘，刀身的采样先挂起，画刀鞘时看刀身是否落在
 * 「收在鞘里时刀身该在的位置」上，在就丢掉这个采样并断开轨迹。
 * <p>
 * 第三人称在世界坐标里记，AFTER_PARTICLES 统一画；第一人称在手部空间里记，紧接着刀身在同一个手部绘制阶段画。
 * 只在刀处于攻击招式、且刀尖相对持刀者移动够快时记点，走路不会留轨迹。挥动中途短暂变慢再加速时接在同一条
 * 轨迹上，开始和停下的位置也记进去，两次采样之间总是连着的。
 */
public final class BladeTrailClient {
    /** 轨迹最长保留的时长（tick）；每把刀实际的留存见 {@link BladeVfxVariation#life()}。 */
    private static final double LIFE = 4.0;
    /** 相邻采样至少隔多少 tick。 */
    private static final double MIN_GAP = 0.25;
    /** 刀尖相对持刀者的速度（格/tick）高于这个开始记，低于下一个停止。 */
    private static final double SWING_START = 0.32, SWING_STOP = 0.16;
    /** 停下后多久（tick）内再挥动仍接在同一条轨迹上。 */
    private static final double JOIN = 3.0;
    /** 判断刀在鞘里：刀身与鞘的夹角余弦下限，刀尖离鞘的轴线的距离上限（占刀身全长）。 */
    private static final float SHEATH_COS = 0.94F, SHEATH_DIST = 0.08F;

    private static final Map<Integer, Trail> TRAILS = new HashMap<>();
    private static final Trail FIRST_PERSON = new Trail(-1);

    private static LivingEntity layerEntity;
    private static boolean firstPerson;
    private static boolean worldPass;
    private static final Matrix3f VIEW_INVERSE = new Matrix3f();
    // 采样用的临时向量（只在渲染线程用）
    private static final Vector4f BASE = new Vector4f(), TIP = new Vector4f(), S0 = new Vector4f(), S1 = new Vector4f();
    private static final Vector3f WB = new Vector3f(), WT = new Vector3f();
    private static final Pending PENDING = new Pending();
    private static final Matrix4f IDENTITY = new Matrix4f();
    private static final Matrix3f IDENTITY_NORMAL = new Matrix3f();
    private static Vec3 cameraPos = Vec3.ZERO;

    private BladeTrailClient() {
    }

    // ------------------------------------------------------------------ 渲染上下文（由混入调用）

    public static void beginLayer(LivingEntity entity) {
        layerEntity = entity;
    }

    /** Shared by hand-model animations, independently of whether trails are enabled. */
    static LivingEntity currentHolder(ItemStack stack) {
        LivingEntity holder = layerEntity;
        if (holder == null && firstPerson) holder = Minecraft.getInstance().player;
        if (holder == null || holder.getMainHandItem() != stack || holder.isRemoved()
                || !holder.isAlive() || holder.isSpectator() || holder.level() != Minecraft.getInstance().level)
            return null;
        return holder;
    }

    public static void endLayer() {
        flush(false);
        layerEntity = null;
    }

    public static void beginFirstPerson() {
        firstPerson = true;
    }

    /** 第一人称刀身画完：在同一个手部阶段画第一人称轨迹。 */
    public static void endFirstPerson(PoseStack pose, MultiBufferSource buffers) {
        flush(false);
        firstPerson = false;
        if (!active() || FIRST_PERSON.samples.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !BladeVfxTextures.ensure()) return;
        double now = now(mc);
        FIRST_PERSON.expire(now);
        if (FIRST_PERSON.samples.size() < 2 || FIRST_PERSON.palette == null) return;
        TrailMesh.draw(FIRST_PERSON, now, IDENTITY, IDENTITY_NORMAL, 0, 0, 0, buffers, 12);
    }

    /** 世界绘制开始：记下这一帧的镜头，供把实体渲染矩阵换回世界坐标。 */
    public static void beginWorld(PoseStack viewPose, Vec3 camera) {
        worldPass = true;
        VIEW_INVERSE.set(viewPose.last().normal()).transpose();
        cameraPos = camera;
    }

    /** 世界层画完（AFTER_LEVEL）：之后的渲染（物品栏里的人物等）不再记点。 */
    public static void endWorld() {
        flush(false);
        worldPass = false;
        layerEntity = null;
    }

    private static boolean active() {
        return BladeVfxTable.enabled() && SenDimsConfig.BLADE_VFX_TRAILS.get();
    }

    // ------------------------------------------------------------------ 采样

    /** {@code BladeRenderState.renderOverrided} 开头调用。 */
    public static void capture(ItemStack stack, WavefrontObject model, String target, PoseStack pose) {
        if (model == null || !active()) return;
        boolean damaged = "blade_damaged".equals(target);
        if (!damaged && !"blade".equals(target)) {
            if ("sheath".equals(target)) checkSheath(stack, pose);
            return;
        }
        if (!firstPerson && (!worldPass || IrisShadowPass.isActive())) return;
        flush(false);
        LivingEntity entity = layerEntity;
        // 有的模组（如自定义玩家模型）不经过拔刀剑的渲染层直接画刀：按手里的物品找回是谁的刀
        if (entity == null && !firstPerson) entity = holderOf(stack);
        if (entity == null || stack != entity.getMainHandItem()) return;
        BladeVfxTable.Entry entry = BladeVfxTable.lookup(stack);
        if (entry == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        BladeShape shape = BladeShape.of(model, target);
        if (shape == null) return;
        // 丝带从刃上按刀的外形定的位置开始，一直到刀尖
        float start = shape.ribbonStart(entry, damaged);

        Matrix4f m = pose.last().pose();
        Vector4f base = m.transform(BASE.set(shape.ax * start, shape.ay * start, shape.az * start, 1.0F));
        Vector4f tip = m.transform(TIP.set(shape.ax * shape.max, shape.ay * shape.max, shape.az * shape.max, 1.0F));
        Pending p = PENDING;
        p.set = true;
        p.firstPerson = firstPerson;
        p.entity = entity;
        p.stack = stack;
        p.entry = entry;
        p.shape = shape;
        p.now = now(mc);
        p.attacking = attacking(stack);
        p.bx = base.x;
        p.by = base.y;
        p.bz = base.z;
        p.tx = tip.x;
        p.ty = tip.y;
        p.tz = tip.z;
    }

    /**
     * 画刀鞘时：把刀身的轴套上刀鞘的变换，得到「收在鞘里时刀身该在的位置」，挂起的刀身与它平行且刀尖落在上面，
     * 就是刀在鞘里（收刀、拔刀、带鞘挥打）。
     */
    private static void checkSheath(ItemStack stack, PoseStack pose) {
        Pending p = PENDING;
        if (!p.set || p.stack != stack) return;
        BladeShape shape = p.shape;
        Matrix4f m = pose.last().pose();
        Vector4f s0 = m.transform(S0.set(shape.ax * shape.min, shape.ay * shape.min, shape.az * shape.min, 1.0F));
        Vector4f s1 = m.transform(S1.set(shape.ax * shape.max, shape.ay * shape.max, shape.az * shape.max, 1.0F));
        float sx = s1.x - s0.x, sy = s1.y - s0.y, sz = s1.z - s0.z;
        float sl = Mth.sqrt(sx * sx + sy * sy + sz * sz);
        float bx = p.tx - p.bx, by = p.ty - p.by, bz = p.tz - p.bz;
        float bl = Mth.sqrt(bx * bx + by * by + bz * bz);
        boolean sheathed = false;
        if (sl > 1.0E-5F && bl > 1.0E-5F && (sx * bx + sy * by + sz * bz) / (sl * bl) > SHEATH_COS) {
            // 刀尖到鞘的轴线（线段）的距离
            float wx = p.tx - s0.x, wy = p.ty - s0.y, wz = p.tz - s0.z;
            float t = Mth.clamp((wx * sx + wy * sy + wz * sz) / (sl * sl), 0, 1);
            float dx = wx - sx * t, dy = wy - sy * t, dz = wz - sz * t;
            float limit = SHEATH_DIST * sl;
            sheathed = dx * dx + dy * dy + dz * dz < limit * limit;
        }
        flush(sheathed);
    }

    /** 把挂起的刀身采样记进轨迹。 */
    private static void flush(boolean sheathed) {
        Pending p = PENDING;
        if (!p.set) return;
        p.set = false;
        LivingEntity entity = p.entity;
        p.entity = null;
        p.stack = null;
        if (p.firstPerson) {
            FIRST_PERSON.push(p.entry, p.now, p.attacking, sheathed, p.bx, p.by, p.bz, p.tx, p.ty, p.tz, 0, 0, 0);
            return;
        }
        Vector3f b = VIEW_INVERSE.transform(WB.set(p.bx, p.by, p.bz));
        Vector3f t = VIEW_INVERSE.transform(WT.set(p.tx, p.ty, p.tz));
        Vec3 origin = entity.position();
        Trail trail = TRAILS.computeIfAbsent(entity.getId(), Trail::new);
        trail.push(p.entry, p.now, p.attacking, sheathed,
                b.x + cameraPos.x, b.y + cameraPos.y, b.z + cameraPos.z,
                t.x + cameraPos.x, t.y + cameraPos.y, t.z + cameraPos.z,
                origin.x, origin.y, origin.z);
    }

    /** 画完刀身、还没画刀鞘的那一个采样（只在渲染线程用）。 */
    private static final class Pending {
        boolean set, firstPerson, attacking;
        LivingEntity entity;
        ItemStack stack;
        BladeVfxTable.Entry entry;
        BladeShape shape;
        double now;
        float bx, by, bz, tx, ty, tz;
    }

    private static LivingEntity holderOf(ItemStack stack) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return null;
        for (net.minecraft.world.entity.player.Player player : mc.level.players()) {
            if (player.getMainHandItem() == stack) return player;
        }
        return null;
    }

    private static boolean attacking(ItemStack stack) {
        ResourceLocation combo = stack.getCapability(ItemSlashBlade.BLADESTATE).map(s -> s.getComboSeq()).orElse(null);
        if (combo == null) return false;
        String path = combo.getPath();
        return !path.equals("none") && !path.equals("standby") && !path.endsWith("sheath");
    }

    static double now(Minecraft mc) {
        return mc.level.getGameTime() + (double) mc.getFrameTime();
    }

    // ------------------------------------------------------------------ 更新与绘制

    public static void tick() {
        flush(false);
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            TRAILS.clear();
            FIRST_PERSON.samples.clear();
            return;
        }
        double now = now(mc);
        Iterator<Trail> it = TRAILS.values().iterator();
        while (it.hasNext()) {
            Trail trail = it.next();
            trail.expire(now);
            if (trail.samples.isEmpty() && now - trail.lastSeen > 40) it.remove();
        }
    }

    /**
     * 实体手中刀身最近的位置：{刀根 x, y, z, 刀尖 x, y, z}（世界坐标）。maxAge tick 内没画过刀（第一人称、
     * 简化渲染、看不见）时返回 null。SA 的蓄力能量刃沿它长出来。
     */
    public static double[] bladePose(int entityId, double maxAge) {
        Trail trail = TRAILS.get(entityId);
        Minecraft mc = Minecraft.getInstance();
        if (trail == null || mc.level == null || trail.poseTime < 0 || now(mc) - trail.poseTime > maxAge) return null;
        return trail.pose;
    }

    /** 有没有要画的第三人称轨迹。 */
    public static boolean hasTrails() {
        flush(false);
        for (Trail trail : TRAILS.values()) if (trail.samples.size() >= 2) return true;
        return false;
    }

    /** AFTER_PARTICLES：画全部第三人称轨迹。 */
    public static void renderWorld(Matrix4f pose, Matrix3f normal, Vec3 camera, MultiBufferSource buffers) {
        flush(false);
        if (TRAILS.isEmpty() || !active()) return;
        Minecraft mc = Minecraft.getInstance();
        double now = now(mc);
        double max = SenDimsConfig.BLADE_VFX_MAX_DISTANCE.get();
        for (Trail trail : TRAILS.values()) {
            trail.expire(now);
            if (trail.samples.size() < 2 || trail.palette == null) continue;
            Sample head = trail.samples.peekLast();
            if (head.tx - camera.x > max || camera.x - head.tx > max || head.tz - camera.z > max
                    || camera.z - head.tz > max) continue;
            // 自己的轨迹在第一人称下不画（第一人称另有一份）
            if (mc.player != null && trail.entityId == mc.player.getId()
                    && mc.options.getCameraType().isFirstPerson()) continue;
            // 远处少补点：24 格内每段最多 12 个横截面，再远 4 个
            double dx = head.tx - camera.x, dz = head.tz - camera.z;
            int detail = dx * dx + dz * dz < 24 * 24 ? 12 : 4;
            TrailMesh.draw(trail, now, pose, normal, camera.x, camera.y, camera.z, buffers, detail);
        }
    }

    /** 一个点：丝带的两端（刀刃上的起点 b、刀尖 t，世界或手部坐标），时间，以及是否与前一个点断开。 */
    record Sample(double time, double bx, double by, double bz, double tx, double ty, double tz, boolean cut) {
    }

    static final class Trail {
        final int entityId;
        final ArrayDeque<Sample> samples = new ArrayDeque<>();
        BladeVfxStyle.Palette palette;
        BladeVfxTable.Entry entry;
        boolean swinging;
        /** 下一个采样必须另起一段（刀进过鞘、断帧、换了刀）。 */
        boolean pendingCut = true;
        /** 上一帧刀在不在鞘里。 */
        boolean lastSheathed = true;
        double lastSeen;
        double lastRx = Double.NaN, lastRy, lastRz, lastTime;
        /** 最近一次画刀时的丝带两端（世界坐标），不论是否在挥。 */
        final double[] pose = new double[6];
        double poseTime = -1;

        Trail(int entityId) {
            this.entityId = entityId;
        }

        void push(BladeVfxTable.Entry entry, double now, boolean attacking, boolean sheathed, double bx, double by,
                double bz, double tx, double ty, double tz, double ox, double oy, double oz) {
            if (this.entry != entry) {
                this.entry = entry;
                this.palette = BladeVfxStyle.Palette.of(entry);
                pendingCut = true;
            }
            lastSeen = now;
            // 时间倒退（换了存档或服务器）：从头记
            if (!Double.isNaN(lastRx) && now < lastTime - 1.0) {
                samples.clear();
                lastRx = Double.NaN;
                swinging = false;
                pendingCut = true;
            }
            // 同一帧画了两次（描边、光影）只记一次
            if (!Double.isNaN(lastRx) && now <= lastTime) return;
            // 上一帧的位置：新的一段从这里开始
            double pbx = pose[0], pby = pose[1], pbz = pose[2], ptx = pose[3], pty = pose[4], ptz = pose[5];
            double prevTime = poseTime;
            boolean prevSheathed = lastSheathed;
            pose[0] = bx; pose[1] = by; pose[2] = bz; pose[3] = tx; pose[4] = ty; pose[5] = tz;
            poseTime = now;
            lastSheathed = sheathed;

            double rx = tx - ox, ry = ty - oy, rz = tz - oz;
            double speed = 0;
            if (!Double.isNaN(lastRx) && now > lastTime) {
                double dx = rx - lastRx, dy = ry - lastRy, dz = rz - lastRz;
                speed = Math.sqrt(dx * dx + dy * dy + dz * dz) / (now - lastTime);
            }
            boolean gap = Double.isNaN(lastRx) || now - lastTime > 2.0;
            lastRx = rx;
            lastRy = ry;
            lastRz = rz;
            lastTime = now;
            if (gap || sheathed) pendingCut = true;

            boolean was = swinging;
            swinging = attacking && !sheathed && !gap && (was ? speed > SWING_STOP : speed > SWING_START);
            if (!swinging) {
                // 停下：把停下的位置也记上，轨迹一直到刀停住的地方；之后在 JOIN 内再挥动就接着画
                if (was && !sheathed && !gap) append(new Sample(now, bx, by, bz, tx, ty, tz, false));
                return;
            }
            Sample last = samples.peekLast();
            boolean join = !pendingCut && last != null && now - last.time() <= JOIN;
            if (join) {
                append(new Sample(now, bx, by, bz, tx, ty, tz, false));
            } else {
                // 新的一段：上一帧刀还在外面的话，从上一帧的位置起头，不留开头那一截空白
                boolean anchor = !was && !prevSheathed && prevTime > 0 && now - prevTime <= 1.0
                        && (last == null || prevTime > last.time());
                if (anchor) {
                    samples.addLast(new Sample(prevTime, pbx, pby, pbz, ptx, pty, ptz, true));
                    samples.addLast(new Sample(now, bx, by, bz, tx, ty, tz, false));
                } else {
                    samples.addLast(new Sample(now, bx, by, bz, tx, ty, tz, true));
                }
                pendingCut = false;
            }
            while (samples.size() > 64) samples.removeFirst();
        }

        /**
         * 接在当前这一段后面。高帧率下不必每帧一个采样：最新的点离它前一个还不到 MIN_GAP tick 时，只把它挪到刀的
         * 当前位置，相邻采样因此至少隔 MIN_GAP（留存 4 tick 最多约 16 个），平滑交给 Catmull-Rom 补点。
         * 一段的第一个点、停顿前的最后一个点（转折处）不挪。
         */
        private void append(Sample sample) {
            Sample last = samples.peekLast();
            if (last != null && !last.cut() && samples.size() >= 2 && sample.time() - last.time() < MIN_GAP
                    && last.time() - secondLast().time() < MIN_GAP) {
                samples.removeLast();
            }
            samples.addLast(sample);
        }

        private Sample secondLast() {
            java.util.Iterator<Sample> it = samples.descendingIterator();
            it.next();
            return it.next();
        }

        void expire(double now) {
            while (!samples.isEmpty() && now - samples.peekFirst().time > LIFE) samples.removeFirst();
        }
    }
}
