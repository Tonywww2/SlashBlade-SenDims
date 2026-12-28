package com.tonywww.slashblade_sendims.client.zenith;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.client.performance.IrisShadowPass;
import com.tonywww.slashblade_sendims.config.SenDimsConfig;
import com.tonywww.slashblade_sendims.network.ZenithRiftPacket;
import com.tonywww.slashblade_sendims.sa.ZenithRiftArts;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Random;

/**
 * 真·次元斩的客户端：接收阶段包，在相邻节拍之间播放世界层斩痕，并把屏幕层交给 {@link ZenithRiftScreen}。
 * <p>
 * 乱斩的斩击全部画在世界里：每条斩痕是绕自身轴线朝向镜头的细长面片，有透视、会被方块挡住，
 * 外面再套一层更宽更暗的光晕面片。用原版 {@link RenderType#eyes} 在 AFTER_PARTICLES 画（开光影时由 Iris 接管），
 * 光影的阴影阶段跳过。真·次元斩与 SE 裂空使用同一渐变曲线，真·次元斩有更宽的光晕。时间按客户端 tick 计数，暂停时一起停。
 */
@Mod.EventBusSubscriber(modid = SenDims.MOD_ID, value = Dist.CLIENT)
public final class ZenithRiftClient {
    private static final int MAX_RIFTS = 4;
    private static final int SLASH_COUNT = 16 * 4;
    private static final ResourceLocation RIFT_TEXTURE = SenDims.prefix("zenith_rift/rift_light");
    private static final ResourceLocation SLASH_TEXTURE = SenDims.prefix("zenith_rift/slash");

    private static final LinkedHashMap<Long, Rift> RIFTS = new LinkedHashMap<>();
    /** SE「裂空」的空间斩：几道交叉的斩痕，约半秒。与真·次元斩分开存放，数量多时不会挤掉进行中的 SA。 */
    private static final LinkedHashMap<Long, Rift> CUTS = new LinkedHashMap<>();
    private static final int MAX_CUTS = 24;
    private static final int CUT_LIFE = 9;
    private static MultiBufferSource.BufferSource buffers;
    private static RenderType slashType, riftType;
    private static boolean textureReady;
    private static boolean failed;

    private ZenithRiftClient() {
    }

    /** 一条斩痕：起点、方向、长度、宽度，出现的 tick 和存活时长。 */
    record Slash(double x, double y, double z, double dx, double dy, double dz, double length, double width,
            int spawn, int life) {
        boolean primary() { return width >= .23; }

        /** 已划开的比例（0–1）。 */
        float grow(double t) {
            return (float) smooth((t - spawn) / (primary() ? .82 : 2.0));
        }

        /** 亮度：划开后保持，最后 2 tick 淡出；第 40 tick 时还在的斩痕定格到第 60 tick。 */
        float brightness(double t) {
            double age = t - spawn;
            if (age < 0) return 0.0F;
            if (t >= ZenithRiftArts.FREEZE) {
                if (t >= ZenithRiftArts.SHATTER || !frozen()) return 0.0F;
                age = ZenithRiftArts.FREEZE - spawn;
                return (float) Math.min(1.3, fade(age) * 1.25);
            }
            return (float) fade(age);
        }

        boolean frozen() {
            return spawn < ZenithRiftArts.FREEZE && spawn + life > ZenithRiftArts.FREEZE;
        }

        private double fade(double age) {
            return age >= life ? 0.0 : Math.min(1.0, (life - age) / 2.0);
        }

        double grownAt(double t) {
            return t >= ZenithRiftArts.FREEZE ? grow(ZenithRiftArts.FREEZE) : grow(t);
        }
    }

    static final class Rift {
        final long id;
        final ClientLevel level;
        final int caster;
        final Vec3 origin;
        final float radius;
        final long seed;
        final Slash[] slashes;
        final boolean cut;
        int confirmed;
        long received;
        final Vec3 focus;
        boolean ended;

        Rift(ZenithRiftPacket packet, ClientLevel level) {
            this.cut = packet.stage() == ZenithRiftPacket.Stage.CUT;
            this.id = packet.id();
            this.level = level;
            this.caster = packet.caster();
            this.origin = new Vec3(packet.x(), packet.y(), packet.z());
            this.radius = packet.radius();
            this.seed = packet.seed();
            this.received = level.getGameTime();
            this.focus = origin.add(packet.focusOffset());
            this.slashes = cut ? cutSlashes(origin, seed) : slashes(origin, radius, seed,
                    Vec3.directionFromRotation(0, packet.yaw()), focus);
        }

        double time(float partialTick) {
            double age = confirmed + Math.max(0L, level.getGameTime() - received) + (double) partialTick;
            return cut ? age : Math.min(ZenithRiftPacket.nextBeat(confirmed) - .001, age);
        }

        void sync(int tick) {
            if (confirmed >= tick) return;
            confirmed = tick;
            received = level.getGameTime();
        }

        boolean finished() {
            long elapsed = level.getGameTime() - received;
            if (cut) return elapsed >= CUT_LIFE;
            return ended || elapsed >= (confirmed == ZenithRiftArts.SHATTER
                    ? ZenithRiftArts.DURATION - ZenithRiftArts.SHATTER : 100);
        }

        /** 当前 tick 是否有斩痕要画。 */
        boolean drawing(double t) {
            return cut ? t < CUT_LIFE : t >= ZenithRiftArts.SLASH_START && t < ZenithRiftArts.SHATTER + 13;
        }
    }

    /** 「裂空」：三道穿过中心附近、方向各异的斩痕，依次划开。 */
    private static Slash[] cutSlashes(Vec3 origin, long seed) {
        Random random = new Random(seed ^ 0x6A09E667F3BCC909L);
        Slash[] out = new Slash[3];
        double baseYaw = random.nextDouble() * Math.PI;
        for (int i = 0; i < out.length; i++) {
            double length = 4.5 + random.nextDouble() * 3.0;
            double yaw = baseYaw + i * Math.PI / 3.0 + (random.nextDouble() - 0.5) * 0.4;
            double pitch = (random.nextDouble() - 0.5) * Math.toRadians(100.0);
            double dx = Math.cos(yaw) * Math.cos(pitch);
            double dy = Math.sin(pitch);
            double dz = Math.sin(yaw) * Math.cos(pitch);
            double cx = origin.x + (random.nextDouble() - 0.5) * 0.8;
            double cy = origin.y + (random.nextDouble() - 0.5) * 0.8;
            double cz = origin.z + (random.nextDouble() - 0.5) * 0.8;
            out[i] = new Slash(cx - dx * length * 0.5, cy - dy * length * 0.5, cz - dz * length * 0.5, dx, dy, dz,
                    length, 0.10 + random.nextDouble() * 0.08, i == 2 ? 1 : 0, 5 + random.nextInt(2));
        }
        return out;
    }

    /** 所有观看者用同一个种子，看到的斩痕相同。 */
    private static Slash[] slashes(Vec3 origin, float radius, long seed, Vec3 front, Vec3 focus) {
        Random random = new Random(seed ^ 0x2F6B1D7C93A5E48BL);
        Slash[] out = new Slash[SLASH_COUNT];
        Vec3 right = front.cross(new Vec3(0,1,0));
        double[] axes = {.16,-.51,.91,.27};
        for (int i = 0; i < out.length; i++) {
            int hit = i / 4, lane = i % 4;
            boolean main = lane == 0, accent = hit%4 == 0 || hit == 15;
            double tilt = axes[hit/4]*(hit%4==2 ? -.86 : 1) + (hit%4==3 ? .27 : 0);
            if (hit==15) tilt=.12;
            if (!main) tilt += (random.nextDouble()-.5)*1.8;
            double yaw = main ? (hit%4-1.5)*.125 : random.nextDouble()*Math.PI;
            Vec3 dir = right.scale(Math.cos(yaw)*Math.cos(tilt))
                    .add(front.scale(Math.sin(yaw)*Math.cos(tilt))).add(0,Math.sin(tilt),0);
            if ((hit&1)!=0) dir = dir.reverse();
            Vec3 center = main ? focus.add(front.scale((hit % 3 - 1) * .48)).add(0, .22 * Math.sin(hit * 3.8), 0)
                    : origin.add(front.scale((random.nextDouble()-.5)*radius*1.3))
                    .add(right.scale((random.nextDouble()-.5)*radius*1.3)).add(0,random.nextDouble()*7-2,0);
            double length = main ? 18 : 10+random.nextDouble()*11;
            Vec3 start = center.subtract(dir.scale(length*.5));
            out[i] = new Slash(start.x,start.y,start.z,dir.x,dir.y,dir.z,length,
                    main ? (accent ? .39 : .24) : .085, ZenithRiftArts.SLASH_START+hit*2+(lane>1?1:0),
                    main ? 7 : 4+random.nextInt(3));
        }
        return out;
    }

    public static void accept(ZenithRiftPacket packet) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || !level.dimension().location().equals(packet.dimension())) return;
        if (packet.stage() == ZenithRiftPacket.Stage.END) {
            ArtDirection.end(ArtDirection.Art.CUT, packet.id());
            Rift rift = RIFTS.get(packet.id());
            if (rift != null) {
                rift.ended = true;
                ZenithRiftScreen.stop(rift);
            }
            return;
        }
        if (packet.stage() != ZenithRiftPacket.Stage.START && packet.stage() != ZenithRiftPacket.Stage.CUT) {
            int beat = packet.stage().tick;
            var tracked = RIFTS.get(packet.id());
            if (tracked != null && tracked.confirmed >= beat) return;
            if (tracked != null) tracked.sync(beat);
            var entity = level.getEntity(packet.caster());
            if (entity != null) ArtDirection.accept(ArtDirection.Art.CUT, packet.id(), entity.getUUID(),
                    new Vec3(packet.x(), packet.y(), packet.z()), Vec3.directionFromRotation(0,packet.yaw()), beat);
            return;
        }
        if (packet.stage() == ZenithRiftPacket.Stage.START && mc.player != null && packet.caster() == mc.player.getId())
            ArtDirection.accept(ArtDirection.Art.CUT, packet.id(), mc.player.getUUID(),
                    new Vec3(packet.x(),packet.y(),packet.z()), Vec3.directionFromRotation(0,packet.yaw()), 0);
        if (!SenDimsConfig.ZENITH_ENABLED.get()) return;
        if (packet.stage() == ZenithRiftPacket.Stage.CUT) {
            if (CUTS.containsKey(packet.id())) return;
            while (CUTS.size() >= MAX_CUTS) {
                Iterator<Rift> it = CUTS.values().iterator();
                it.next();
                it.remove();
            }
            CUTS.put(packet.id(), new Rift(packet, level));
            return;
        }
        if (RIFTS.containsKey(packet.id())) return;
        while (RIFTS.size() >= MAX_RIFTS) {
            Rift oldest = null;
            for (Rift other : RIFTS.values()) {
                if (mc.player == null || other.caster != mc.player.getId()) {
                    oldest = other;
                    break;
                }
            }
            if (oldest == null) oldest = RIFTS.values().iterator().next();
            ZenithRiftScreen.stop(oldest);
            RIFTS.remove(oldest.id);
        }
        Rift rift = new Rift(packet, level);
        RIFTS.put(rift.id, rift);
        if (mc.player != null && rift.caster == mc.player.getId() && SenDimsConfig.ZENITH_SCREEN_EFFECTS.get()) ZenithRiftScreen.start(rift);
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || RIFTS.isEmpty() && CUTS.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused()) return;
        CUTS.values().removeIf(cut -> cut.finished() || cut.level != mc.level);
        Iterator<Rift> it = RIFTS.values().iterator();
        while (it.hasNext()) {
            Rift rift = it.next();
            if (rift.finished() || rift.level != mc.level) {
                ZenithRiftScreen.stop(rift);
                it.remove();
            }
        }
    }

    @SubscribeEvent
    public static void loggedOut(ClientPlayerNetworkEvent.LoggingOut event) {
        RIFTS.clear();
        CUTS.clear();
        ZenithRiftScreen.disconnect();
    }

    /**
     * 施放者被定身（移动速度属性归零）时，原版会按移动速度把视野缩到一半。施放期间施放者的视野保持不变。
     */
    @SubscribeEvent
    public static void fov(ComputeFovModifierEvent event) {
        if (RIFTS.isEmpty()) return;
        int self = event.getPlayer().getId();
        for (Rift rift : RIFTS.values()) {
            if (!rift.ended && rift.caster == self && rift.time(0) < ZenithRiftArts.RELEASE + 2) {
                event.setNewFovModifier(1.0F);
                return;
            }
        }
    }

    static Iterable<Rift> rifts() {
        return RIFTS.values();
    }

    // ---------------------------------------------------------------- 世界层

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || IrisShadowPass.isActive()) return;
        ZenithRiftScreen.captureCamera(event.getProjectionMatrix(), event.getPoseStack().last().pose(),
                event.getCamera().getPosition());
        if (RIFTS.isEmpty() && CUTS.isEmpty() || !SenDimsConfig.ZENITH_ENABLED.get()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        if (buffers == null) buffers = MultiBufferSource.immediate(new BufferBuilder(1 << 16));
        Vec3 camera = event.getCamera().getPosition();
        PoseStack poses = event.getPoseStack();
        Matrix4f pose = poses.last().pose();
        Matrix3f normal = poses.last().normal();
        float partialTick = event.getPartialTick();
        Slashes slashes = new Slashes(event, pose, normal, camera, partialTick);
        for (Rift rift : RIFTS.values()) slashes.draw(rift);
        for (Rift rift : CUTS.values()) slashes.draw(rift);
        buffers.endBatch();
    }

    /** 一帧的斩痕绘制：真·次元斩与「裂空」共用。 */
    private static final class Slashes {
        final RenderLevelStageEvent event;
        final Matrix4f pose;
        final Matrix3f normal;
        final Vec3 camera;
        final float partialTick;
        Slashes(RenderLevelStageEvent event, Matrix4f pose, Matrix3f normal, Vec3 camera, float partialTick) {
            this.event = event;
            this.pose = pose;
            this.normal = normal;
            this.camera = camera;
            this.partialTick = partialTick;
        }

        void draw(Rift rift) {
            if (rift.ended || rift.level != Minecraft.getInstance().level) return;
            double t = rift.time(partialTick);
            if (!rift.drawing(t)) return;
            double r = rift.radius + 8.0;
            AABB bounds = new AABB(rift.origin.x - r, rift.origin.y - 12.0, rift.origin.z - r,
                    rift.origin.x + r, rift.origin.y + 14.0, rift.origin.z + r);
            if (!event.getFrustum().isVisible(bounds)) return;
            if (!ensureResources()) return;
            VertexConsumer out = buffers.getBuffer(rift.cut ? slashType : riftType);
            if (!rift.cut && t >= ZenithRiftArts.SHATTER) {
                splinters(rift, out, t - ZenithRiftArts.SHATTER);
                return;
            }
            for (Slash slash : rift.slashes) {
                float light = slash.brightness(t);
                if (light <= 0.01F) continue;
                float grow = (float) slash.grownAt(t);
                if (rift.cut) {
                    ribbon(out, pose, normal, slash, grow, light * .3F, 3.2, camera);
                    ribbon(out, pose, normal, slash, grow, light, 1, camera);
                } else {
                    // Keep the hot core narrow. The wider pass lights up on the draw, then settles.
                    boolean main = slash.primary();
                    float pulse = (float) (1.0 - smooth((t - slash.spawn) / 2.0));
                    float halo = main ? .50F + .16F * pulse : .34F + .10F * pulse;
                    ribbon(out, pose, normal, slash, grow, light * halo, main ? 6.4 : 5.2, camera);
                    ribbon(out, pose, normal, slash, grow, light * (main ? 1F : .82F), 1.25, camera);
                }
            }
        }

        /** Other clients see the fragments in-world, never a frozen copy of their own screen. */
        private void splinters(Rift rift, VertexConsumer out, double age) {
            int stride = camera.distanceToSqr(rift.focus) < 32 * 32 ? 2 : 6;
            // The existing secondary slash vectors supply the same launch pattern on every client.
            for (int i = 1; i < rift.slashes.length; i += stride) {
                Slash blade = rift.slashes[i];
                double step = age - (i % 3) * .39;
                double life = 8 + i % 5;
                if (step <= 0 || step >= life) continue;
                Vec3 dir = new Vec3(blade.dx, blade.dy, blade.dz);
                double turn = step * (.19 + .06 * (i % 6));
                double distance = .23 + step * (.24 + .038 * (i % 7));
                Vec3 at = rift.focus.add(dir.scale(distance)).add(0, step * (.18 - .026 * step), 0);
                Vec3 axis = dir.yRot((float) turn).xRot((float) (turn * .58));
                double length = .32 + .104 * (i % 5);
                Vec3 start = at.subtract(axis.scale(length * .5));
                float gain = (float) ((1 - step / life) * (.54 + .45 * Math.abs(Math.cos(turn))));
                ribbon(out, pose, normal, start.x, start.y, start.z, axis.x, axis.y, axis.z, length,
                        .18 + .17 * Math.abs(Math.sin(turn)), 1F, gain, camera);
            }
        }
    }

    /** 绕斩痕轴线朝向镜头的面片，正反两面都画（原版发光材质开着背面剔除）。 */
    private static void ribbon(VertexConsumer out, Matrix4f pose, Matrix3f normal, Slash slash, float grow,
            float light, double widthScale, Vec3 camera) {
        ribbon(out, pose, normal, slash.x, slash.y, slash.z, slash.dx, slash.dy, slash.dz,
                slash.length * grow, slash.width * widthScale, grow, light, camera);
    }

    private static void ribbon(VertexConsumer out, Matrix4f pose, Matrix3f normal,
            double x, double y, double z, double dx, double dy, double dz, double length, double width,
            float grow, float light, Vec3 camera) {
        if (length < 0.05) return;
        double ax = x - camera.x;
        double ay = y - camera.y;
        double az = z - camera.z;
        double bx = ax + dx * length;
        double by = ay + dy * length;
        double bz = az + dz * length;
        double mx = (ax + bx) * 0.5;
        double my = (ay + by) * 0.5;
        double mz = (az + bz) * 0.5;
        // side = dir × view
        double sx = dy * mz - dz * my;
        double sy = dz * mx - dx * mz;
        double sz = dx * my - dy * mx;
        double sl = Math.sqrt(sx * sx + sy * sy + sz * sz);
        if (sl < 1.0E-6) return;
        double half = width * (0.6 + 0.4 * Math.min(1.0F, light)) * 0.5 / sl;
        sx *= half;
        sy *= half;
        sz *= half;
        float nx = (float) -mx;
        float ny = (float) -my;
        float nz = (float) -mz;
        float u1 = grow;
        int c = Mth.clamp((int) (light * 255.0F), 0, 255);
        vertex(out, pose, normal, ax + sx, ay + sy, az + sz, 0.0F, 0.0F, c, nx, ny, nz);
        vertex(out, pose, normal, bx + sx, by + sy, bz + sz, u1, 0.0F, c, nx, ny, nz);
        vertex(out, pose, normal, bx - sx, by - sy, bz - sz, u1, 1.0F, c, nx, ny, nz);
        vertex(out, pose, normal, ax - sx, ay - sy, az - sz, 0.0F, 1.0F, c, nx, ny, nz);
        vertex(out, pose, normal, ax - sx, ay - sy, az - sz, 0.0F, 1.0F, c, nx, ny, nz);
        vertex(out, pose, normal, bx - sx, by - sy, bz - sz, u1, 1.0F, c, nx, ny, nz);
        vertex(out, pose, normal, bx + sx, by + sy, bz + sz, u1, 0.0F, c, nx, ny, nz);
        vertex(out, pose, normal, ax + sx, ay + sy, az + sz, 0.0F, 0.0F, c, nx, ny, nz);
    }

    private static void vertex(VertexConsumer out, Matrix4f pose, Matrix3f normal, double x, double y, double z,
            float u, float v, int c, float nx, float ny, float nz) {
        out.vertex(pose, (float) x, (float) y, (float) z).color(c, c, c, c).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
                .normal(normal, nx, ny, nz).endVertex();
    }

    private static boolean ensureResources() {
        if (textureReady) return true;
        if (failed) return false;
        try {
            slashType = createRibbon(SLASH_TEXTURE, 32);
            // A broader halo needs finer samples across the ribbon, especially in close-ups.
            riftType = createRibbon(RIFT_TEXTURE, 128);
            textureReady = true;
        } catch (RuntimeException error) {
            failed = true;
            SenDims.LOGGER.warn("True Judgement Cut slash texture failed; world slashes are disabled for this session", error);
            return false;
        }
        return true;
    }

    /** 斩痕贴图：沿长度方向（u）两端收尖，横向（v）亮白的芯加冷色的边，带细噪声。颜色已预乘。 */
    private static RenderType createRibbon(ResourceLocation texture, int h) {
        int w = 128;
        NativeImage image = new NativeImage(w, h, false);
        Random random = new Random(0x51A5L);
        for (int x = 0; x < w; x++) {
            double u = (x + 0.5) / w;
            double taper = smooth(u / 0.1) * smooth((1.0 - u) / 0.04);
            double grain = 0.85 + 0.15 * random.nextDouble();
            for (int y = 0; y < h; y++) {
                double v = ((y + 0.5) / h - 0.5) * 2.0;
                double core = Math.exp(-v * v / 0.012);
                double edge = Math.exp(-v * v / 0.18) * 0.75;
                double k = taper * grain;
                int r = clamp255((core * 1.0 + edge * 0.35) * k);
                int g = clamp255((core * 1.0 + edge * 0.55) * k);
                int b = clamp255((core * 1.0 + edge * 1.0) * k);
                int a = clamp255(Math.max(core, edge) * k);
                image.setPixelRGBA(x, y, a << 24 | b << 16 | g << 8 | r);
            }
        }
        Minecraft.getInstance().getTextureManager().register(texture, new DynamicTexture(image));
        return RenderType.eyes(texture);
    }

    private static int clamp255(double value) {
        return Mth.clamp((int) Math.round(value * 255.0), 0, 255);
    }

    static double smooth(double k) {
        k = Mth.clamp(k, 0.0, 1.0);
        return k * k * (3.0 - 2.0 * k);
    }
}
