package com.tonywww.slashblade_sendims.client.bladevfx;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.client.bladevfx.sa.SaScript;
import com.tonywww.slashblade_sendims.client.bladevfx.sa.SlashArtVfxClient;
import com.tonywww.slashblade_sendims.config.SenDimsConfig;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL30;

/**
 * 早期刀剑技的图案画布，做法与仪式、天顶刀身相同：着色器 {@code sa_motif} 在世界绘制之前把图案画进离屏画布，
 * 世界里的面片用原版材质贴画布，开着光影包时由光影照常接管。实物按环境光照亮，也可以直接贴原版的方块、天气贴图。
 * <p>
 * 静态图案只画一次（分到几帧里画完，带 mipmap）；动画图案每格 256×256，只有前两帧内用到的才重画，没有剑技时零开销。
 */
@Mod.EventBusSubscriber(modid = SenDims.MOD_ID, value = Dist.CLIENT)
public final class ArtCanvas {
    public static final int PETAL = 0, STAMEN = 1, INK = 2, INK_SPLASH = 3, GINKGO = 4, FANG = 5, JAW = 6, EYE = 7,
            FEATHER = 8, CROW = 9, RAIN_BLADE = 10, RIPPLE = 11, ECHO = 12, FOX_SPIRIT = 13, GHOST = 14, SLASH = 15,
            RING = 16, POOL = 17, MOON = 18, CRESCENT = 19;
    /** 32 起是逐帧重画的动画图案。 */
    public static final int SCAR = 32, CLOUD = 33, CLOUD_LIGHT = 34, FOX_FLAME = 35;

    private static final int CELL = 256, STILL_COUNT = 20, STILL_PER_FRAME = 4, LIVE = 32, LIVE_COUNT = 4;
    private static final ResourceLocation STILL_ID = SenDims.prefix("dynamic/art/still");
    private static final ResourceLocation LIVE_ID = SenDims.prefix("dynamic/art/live");
    private static final Sheet STILL_SHEET = new Sheet(8, 3, true), LIVE_SHEET = new Sheet(2, 2, false);
    private static final RenderType[] ADD = new RenderType[2], ALPHA = new RenderType[2], SOLID = new RenderType[2];
    private static final long[] LAST_USE = new long[LIVE_COUNT];
    /** 光影包会给发光层再加亮度，先压低一些，颜色才不会发白；近白的火光还会偏粉，再减一点红和绿。 */
    private static final float PACK_ADD = 0.6F, PACK_FIRE = 0.8F, FIRE_RED = 0.78F, FIRE_GREEN = 0.92F;

    private static RenderType tileLit, tileGlow;
    private static ShaderInstance shader;
    private static boolean registered, failed;
    private static int stillDone;
    private static long frame;

    private ArtCanvas() {
    }

    /** 着色器注册在模组总线。 */
    @Mod.EventBusSubscriber(modid = SenDims.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Shaders {
        private Shaders() {
        }

        @SubscribeEvent
        public static void register(RegisterShadersEvent event) {
            shader = null;
            stillDone = 0;
            failed = false;
            try {
                event.registerShader(new ShaderInstance(event.getResourceProvider(), SenDims.prefix("sa_motif"),
                        DefaultVertexFormat.POSITION), loaded -> shader = loaded);
            } catch (Exception | LinkageError error) {
                SenDims.LOGGER.warn("Slash Art motif shader failed to load; early blade arts lose their visuals", error);
            }
        }
    }

    // ---------------------------------------------------------------- 烘焙

    @SubscribeEvent
    public static void bake(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.START || shader == null || failed || Minecraft.getInstance().level == null) return;
        frame++;
        boolean still = stillDone < STILL_COUNT && SlashArtVfxClient.enabled(), live = false;
        for (long used : LAST_USE) live |= frame - used <= 2;
        if (!still && !live) return;
        try {
            RenderSystem.disableBlend();
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.setShader(() -> shader);
            shader.safeGetUniform("Time").set((Util.getMillis() % 600_000L) / 1000.0F);
            if (still) {
                STILL_SHEET.begin();
                for (int i = 0; i < STILL_PER_FRAME && stillDone < STILL_COUNT; i++) STILL_SHEET.draw(stillDone, stillDone++);
                if (stillDone == STILL_COUNT) STILL_SHEET.mipmap();
            }
            if (live) {
                LIVE_SHEET.begin();
                for (int i = 0; i < LIVE_COUNT; i++) if (frame - LAST_USE[i] <= 2) LIVE_SHEET.draw(LIVE + i, i);
            }
        } catch (RuntimeException error) {
            failed = true;
            SenDims.LOGGER.warn("Slash Art motif canvas failed; early blade arts lose their visuals for this session", error);
        } finally {
            Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(true);
        }
    }

    /** 一张画布：cols × rows 格，按格设视口后画全屏三角形。 */
    private static final class Sheet extends AbstractTexture {
        final int cols, rows;
        final boolean mipmapped;
        TextureTarget target;

        Sheet(int cols, int rows, boolean mipmapped) {
            this.cols = cols;
            this.rows = rows;
            this.mipmapped = mipmapped;
        }

        /** 画布第一次用到时创建，然后设为绘制目标。 */
        void begin() {
            if (target == null) {
                target = new TextureTarget(cols * CELL, rows * CELL, false, Minecraft.ON_OSX);
                target.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
                target.clear(Minecraft.ON_OSX);
                GlStateManager._bindTexture(target.getColorTextureId());
                GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER,
                        mipmapped ? GL11.GL_LINEAR_MIPMAP_LINEAR : GL11.GL_LINEAR);
                GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
                GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MAX_LEVEL, mipmapped ? 3 : 0);
                if (mipmapped) GL30.glGenerateMipmap(GL11.GL_TEXTURE_2D);
                GlStateManager._bindTexture(0);
            }
            target.bindWrite(false);
        }

        void draw(int motif, int cell) {
            shader.safeGetUniform("Cell").set((float) motif);
            RenderSystem.viewport(cell % cols * CELL, cell / cols * CELL, CELL, CELL);
            BufferBuilder builder = Tesselator.getInstance().getBuilder();
            builder.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION);
            builder.vertex(-1.0D, -1.0D, 0.0D).endVertex();
            builder.vertex(3.0D, -1.0D, 0.0D).endVertex();
            builder.vertex(-1.0D, 3.0D, 0.0D).endVertex();
            BufferUploader.drawWithShader(builder.end());
        }

        void mipmap() {
            GlStateManager._bindTexture(target.getColorTextureId());
            GL30.glGenerateMipmap(GL11.GL_TEXTURE_2D);
            GlStateManager._bindTexture(0);
        }

        @Override
        public void load(ResourceManager manager) {
        }

        @Override
        public int getId() {
            return target == null ? 0 : target.getColorTextureId();
        }

        /** 过滤方式由画布自己定，忽略材质的设置。 */
        @Override
        public void setFilter(boolean blur, boolean mipmap) {
        }

        @Override
        public void releaseId() {
        }
    }

    // ---------------------------------------------------------------- 绘制

    /** 受环境光、不写深度的半透明材质，给原版贴图用。 */
    public static RenderType lit(String name, ResourceLocation texture) {
        return VfxShaders.litTranslucent("art_" + name, texture);
    }

    /** 本帧的画笔；图案还没画好时返回 null。 */
    public static Pen pen(SaScript.Ctx ctx) {
        if (failed || stillDone < STILL_COUNT) return null;
        if (!registered) {
            registered = true;
            ResourceLocation[] ids = {STILL_ID, LIVE_ID};
            Minecraft.getInstance().getTextureManager().register(STILL_ID, STILL_SHEET);
            Minecraft.getInstance().getTextureManager().register(LIVE_ID, LIVE_SHEET);
            for (int i = 0; i < 2; i++) {
                ADD[i] = RenderType.eyes(ids[i]);
                ALPHA[i] = lit("canvas_" + i, ids[i]);
                SOLID[i] = RenderType.entityTranslucent(ids[i]);
            }
            tileLit = lit("blocks", InventoryMenu.BLOCK_ATLAS);
            tileGlow = RenderType.eyes(InventoryMenu.BLOCK_ATLAS);
        }
        return new Pen(ctx);
    }

    /** 往材质里写面片。位置用世界坐标，内部换成相对镜头；先选图案和混合方式，再画。 */
    public static final class Pen {
        private static final float PAD = 0.75F / CELL;
        private final SaScript.Ctx ctx;
        private final Vec3 camera;
        private final Vector3f left, up;
        private final float intensity;
        private final boolean pack;
        private VertexConsumer out;
        private boolean additive;
        private float u0, v0, du, dv, red, green, blue;
        private int light = LightTexture.FULL_BRIGHT;
        private boolean shaded;
        private float nx, ny, nz;

        private Pen(SaScript.Ctx ctx) {
            this.ctx = ctx;
            this.camera = ctx.camera().getPosition();
            this.left = ctx.camera().getLeftVector();
            this.up = ctx.camera().getUpVector();
            this.pack = VfxShaders.packInUse();
            this.intensity = SenDimsConfig.BLADE_VFX_INTENSITY.get().floatValue();
        }

        /** 之后画的实物按 at 处的环境光照亮、按朝向分明暗；剑技自带一点光，全黑的地方也看得见。 */
        public Pen lit(Vec3 at) {
            shaded = true;
            int packed = LevelRenderer.getLightColor(Minecraft.getInstance().level, BlockPos.containing(at));
            light = LightTexture.pack(Math.max(6, LightTexture.block(packed)), LightTexture.sky(packed));
            return this;
        }

        /** 之后画的都是满亮度。 */
        public Pen bright() {
            shaded = false;
            light = LightTexture.FULL_BRIGHT;
            return this;
        }


        /** 从镜头看 at 处的水平面有多正：正上方、正下方是 1，平视是 0。 */
        public double steep(Vec3 at) {
            return Math.abs(at.y - camera.y) / Math.max(0.1, at.distanceTo(camera));
        }

        /** 半透明。 */
        public Pen alpha(int motif) {
            return canvas(motif, false, ALPHA);
        }

        /** 火焰、幽灵这类自己发光的东西：平时按满亮度画，光影包下交给发光层，不会被太阳照白。 */
        public Pen fire(int motif) {
            return pack ? canvas(motif, true, ADD).flame() : bright().solid(motif);
        }

        public Pen fire(ResourceLocation sprite) {
            return pack ? tile(sprite, tileGlow, true).flame() : bright().tile(sprite);
        }

        /** 发光层在光影包下偏暗偏暖，按火光的比例补回来；没开光影时不变。 */
        public Pen flame() {
            if (!pack) return this;
            blue = PACK_FIRE * intensity;
            red = blue * FIRE_RED;
            green = blue * FIRE_GREEN;
            return this;
        }

        /** 半透明并写深度，给悬在空中的图案用：原版的云在特效之后才画，不写深度会盖到它们前面。 */
        public Pen solid(int motif) {
            return canvas(motif, false, pack ? ALPHA : SOLID);
        }

        /** 加色发光。 */
        public Pen add(int motif) {
            return canvas(motif, true, ADD);
        }

        /** 方块贴图集里的一张贴图；每帧重新取一次，只播放可见动画的优化才会让它动起来。 */
        public Pen tile(ResourceLocation sprite) {
            return tile(sprite, tileLit, false);
        }

        private Pen tile(ResourceLocation sprite, RenderType type, boolean add) {
            TextureAtlasSprite s = Minecraft.getInstance().getModelManager().getAtlas(InventoryMenu.BLOCK_ATLAS).getSprite(sprite);
            return texture(type, add, s.getU0(), s.getV1(), s.getU1() - s.getU0(), s.getV0() - s.getV1());
        }

        /** 任意材质；(u, v) 是图案左下角，宽高可以为负或超过一张。 */
        public Pen texture(RenderType type, boolean add, float u, float v, float width, float height) {
            out = ctx.buffers().getBuffer(type);
            additive = add;
            red = green = blue = add ? intensity * (pack ? PACK_ADD : 1.0F) : 1.0F;
            u0 = u;
            v0 = v;
            du = width;
            dv = height;
            return this;
        }

        private Pen canvas(int motif, boolean add, RenderType[] types) {
            int sheet = motif >= LIVE ? 1 : 0, cell = sheet == 1 ? motif - LIVE : motif;
            if (sheet == 1) LAST_USE[cell] = frame;
            Sheet s = sheet == 1 ? LIVE_SHEET : STILL_SHEET;
            return texture(types[sheet], add, (cell % s.cols + PAD) / s.cols, (cell / s.cols + PAD) / s.rows,
                    (1 - 2 * PAD) / s.cols, (1 - 2 * PAD) / s.rows);
        }

        private void vertex(double x, double y, double z, float u, float v, int rgb, float k) {
            float px = (float) (x - camera.x), py = (float) (y - camera.y), pz = (float) (z - camera.z);
            Matrix4f m = ctx.pose();
            // 加色：亮度乘进颜色，光照填 0（原版不看，光影包会拿满亮度当火把光，把颜色染暖）；半透明：强度就是 alpha
            float c = (additive ? k : 1.0F) / 255.0F;
            out.vertex(m.m00() * px + m.m10() * py + m.m20() * pz + m.m30(), m.m01() * px + m.m11() * py + m.m21() * pz + m.m31(),
                    m.m02() * px + m.m12() * py + m.m22() * pz + m.m32(), Math.min(1.0F, (rgb >> 16 & 255) * c * red), Math.min(1.0F, (rgb >> 8 & 255) * c * green), Math.min(1.0F, (rgb & 255) * c * blue),
                    additive ? 1.0F : Math.min(1.0F, k), u0 + u * du, v0 + v * dv, OverlayTexture.NO_OVERLAY,
                    additive ? 0 : light, nx, ny, nz);
        }

        /** 依次给出四个角的位置和图案坐标，kl、kr 是左右两边的强度；加色材质剔除背面，两面都画。 */
        private void face(double[] p, float[] uv, int rgb, float kl, float kr) {
            Matrix3f n = ctx.normal();
            float x = 0, y = 1, z = 0;
            boolean back = false;
            if (shaded && !additive) {
                // 面片真正的法线，取朝向镜头的那一面；顶点顺序也跟着翻，光影包按正反面再判断一次
                double ax = p[3] - p[0], ay = p[4] - p[1], az = p[5] - p[2], bx = p[9] - p[0], by = p[10] - p[1], bz = p[11] - p[2];
                double cx = ay * bz - az * by, cy = az * bx - ax * bz, cz = ax * by - ay * bx, length = Math.sqrt(cx * cx + cy * cy + cz * cz);
                if (length > 1.0E-6) {
                    back = cx * (camera.x - p[0]) + cy * (camera.y - p[1]) + cz * (camera.z - p[2]) < 0;
                    if (back) length = -length;
                    x = (float) (cx / length);
                    y = (float) (cy / length);
                    z = (float) (cz / length);
                }
            }
            nx = n.m00() * x + n.m10() * y + n.m20() * z;
            ny = n.m01() * x + n.m11() * y + n.m21() * z;
            nz = n.m02() * x + n.m12() * y + n.m22() * z;
            if (!back) for (int i = 0; i < 4; i++) corner(p, uv, i, rgb, kl, kr);
            if (back || additive) for (int i = 3; i >= 0; i--) corner(p, uv, i, rgb, kl, kr);
        }

        private void corner(double[] p, float[] uv, int i, int rgb, float kl, float kr) {
            vertex(p[i * 3], p[i * 3 + 1], p[i * 3 + 2], uv[i * 2], uv[i * 2 + 1], rgb, i == 0 || i == 3 ? kl : kr);
        }

        /** 中心 at，半宽向量 a，半高向量 b（b 指向图案上方）。 */
        public void quad(Vec3 at, Vec3 a, Vec3 b, int rgb, float k) {
            slice(at, a, b, 0, 1, rgb, k);
        }

        /** 只画图案横向 from～to 的一段，位置与整张图案对齐。 */
        public void slice(Vec3 at, Vec3 a, Vec3 b, float from, float to, int rgb, float k) {
            if (k <= 0.004F) return;
            Vec3 l = at.add(a.scale(from * 2 - 1)), r = at.add(a.scale(to * 2 - 1));
            face(new double[]{l.x - b.x, l.y - b.y, l.z - b.z, r.x - b.x, r.y - b.y, r.z - b.z,
                    r.x + b.x, r.y + b.y, r.z + b.z, l.x + b.x, l.y + b.y, l.z + b.z}, new float[]{from, 0, to, 0, to, 1, from, 1}, rgb, k, k);
        }

        /** 朝向镜头。 */
        public void sprite(Vec3 at, double width, double height, double roll, int rgb, float k) {
            double c = Math.cos(roll), s = Math.sin(roll), w = width * 0.5, h = height * 0.5;
            Vec3 l = new Vec3(-left.x(), -left.y(), -left.z()), u = new Vec3(up.x(), up.y(), up.z());
            quad(at, l.scale(c * w).add(u.scale(s * w)), u.scale(c * h).subtract(l.scale(s * h)), rgb, k);
        }

        /** 平放。 */
        public void ground(Vec3 at, double size, double spin, int rgb, float k) {
            double c = Math.cos(spin) * size * 0.5, s = Math.sin(spin) * size * 0.5;
            quad(at, new Vec3(c, 0, s), new Vec3(s, 0, -c), rgb, k);
        }

        /** 平放的一块矩形，只画图案里 (ua, va)～(ub, vb) 的部分。 */
        public void patch(double x0, double z0, double x1, double z1, double y, double ua, double va, double ub, double vb, int rgb, float k) {
            face(new double[]{x0, y, z0, x1, y, z0, x1, y, z1, x0, y, z1},
                    new float[]{(float) ua, (float) va, (float) ub, (float) va, (float) ub, (float) vb, (float) ua, (float) vb}, rgb, k, k);
        }

        /** 沿 axis 立着、绕轴朝向镜头；图案下端在 base，上端在 base + axis × length。 */
        public void beam(Vec3 base, Vec3 axis, double length, double width, int rgb, float k) {
            Vec3 mid = base.add(axis.scale(length * 0.5));
            Vec3 side = axis.cross(mid.subtract(camera));
            if (side.lengthSqr() < 1.0E-8) return;
            quad(mid, side.normalize().scale(width * 0.5), axis.scale(length * 0.5), rgb, k);
        }

        /**
         * 圆弧条带：图案的横向沿弧（from → to，按比例 u 取 uFrom → uTo，超过 1 就重复），纵向从内缘到外缘，两头各有 ends 比例的长度淡出。
         * x、y 为弧所在平面的单位向量；lift 让外缘沿法线抬起，可以做成锥面。
         */
        public void arc(Vec3 center, Vec3 x, Vec3 y, double inner, double outer, Vec3 lift, double from, double to,
                float uFrom, float uTo, float ends, int segments, int rgb, float k) {
            if (k <= 0.004F) return;
            double[] p = new double[12];
            float[] uv = new float[8];
            float last = 0, before = uFrom;
            for (int i = 0; i <= segments; i++) {
                double f = i / (double) segments, a = Mth.lerp(f, from, to), c = Math.cos(a), s = Math.sin(a);
                double dx = x.x * c + y.x * s, dy = x.y * c + y.y * s, dz = x.z * c + y.z * s;
                float u = (float) Mth.lerp(f, uFrom, uTo), now = ends <= 0 ? k : k * (float) Math.min(1, Math.min(f, 1 - f) / ends);
                if (i > 0) {
                    // 上一条边留在 0、3，新的一条边写到 1、2
                    set(p, 3, center, dx, dy, dz, inner, Vec3.ZERO);
                    set(p, 6, center, dx, dy, dz, outer, lift);
                    int tile = Mth.floor((before + u) * 0.5F);
                    uv[0] = uv[6] = before - tile;
                    uv[2] = uv[4] = u - tile;
                    uv[5] = uv[7] = 1;
                    face(p, uv, rgb, last, now);
                }
                set(p, 0, center, dx, dy, dz, inner, Vec3.ZERO);
                set(p, 9, center, dx, dy, dz, outer, lift);
                before = u;
                last = now;
            }
        }

        private static void set(double[] p, int i, Vec3 c, double dx, double dy, double dz, double r, Vec3 lift) {
            p[i] = c.x + dx * r + lift.x;
            p[i + 1] = c.y + dy * r + lift.y;
            p[i + 2] = c.z + dz * r + lift.z;
        }

        /** 闪电：和原版一样用几层套在一起的方柱，沿折线往下。 */
        public void bolt(Vec3 from, Vec3 to, long seed, double width, double jitter, float k) {
            VertexConsumer lightning = ctx.buffers().getBuffer(RenderType.lightning());
            RandomSource random = RandomSource.create(seed);
            Vec3 a = from.subtract(camera);
            int steps = Math.max(3, (int) (from.distanceTo(to) * 1.4));
            for (int i = 1; i <= steps; i++) {
                double f = i / (double) steps, j = i == steps ? 0 : jitter;
                Vec3 b = from.lerp(to, f).subtract(camera).add((random.nextDouble() - 0.5) * j, 0, (random.nextDouble() - 0.5) * j);
                for (int shell = 1; shell <= 3; shell++) {
                    double w = width * shell * 0.33;
                    for (int side = 0; side < 4; side++) {
                        double sx = side == 0 || side == 3 ? -w : w, sz = side < 2 ? -w : w, ex = side < 2 ? w : -w, ez = side == 0 || side == 3 ? -w : w;
                        strand(lightning, a.x + sx, a.y, a.z + sz, k);
                        strand(lightning, a.x + ex, a.y, a.z + ez, k);
                        strand(lightning, b.x + ex, b.y, b.z + ez, k);
                        strand(lightning, b.x + sx, b.y, b.z + sz, k);
                    }
                }
                a = b;
            }
        }

        private void strand(VertexConsumer lightning, double x, double y, double z, float k) {
            lightning.vertex(ctx.pose(), (float) x, (float) y, (float) z).color(0.45F, 0.45F, 0.5F, 0.3F * k).endVertex();
        }
    }
}
