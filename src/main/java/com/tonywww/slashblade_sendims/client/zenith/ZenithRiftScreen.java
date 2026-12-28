package com.tonywww.slashblade_sendims.client.zenith;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.config.SenDimsConfig;
import com.tonywww.slashblade_sendims.sa.ZenithRiftArts;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 在世界最终合成之后、HUD 之前处理本地施术者的画面。
 * <ul>
 *   <li>0–40 tick：斩痕在世界里绘制（{@link ZenithRiftClient}）。屏幕层按镜头投影叠加刀芯、辉光和局部反向错位，
 *       近处的斩痕切开的空间更宽。</li>
 *   <li>40–60 tick：把当时的世界画面拷进定格图，此后显示定格图（褪色、偏冷）。
 *       刀镡入画前，八道主裂纹已从裂心贯穿屏幕。副裂纹在入鞘时补完，沿同一组切线碎裂。</li>
 *   <li>60–80 tick：沿这些裂纹把屏幕切成凸多边形碎片，碎片带着定格画面飞散、坠落，
 *       碎片后面直接是实时画面（不画虚空底色，不黑屏），白光闪过。</li>
 * </ul>
 * 线段数据通过 64×2 的浮点纹理传给着色器。任何一步失败都只关掉屏幕层，不影响伤害和世界层。
 */
public final class ZenithRiftScreen {
    /** 碎裂裂纹最多 24 条；定格画面里看得到的斩痕不足 10 条时（例如背对施放范围），用随机裂纹补足。 */
    private static final int MAX_CUTS = 24;
    private static final int FOCUS_CUTS = 8;
    private static final int MIN_CUTS = 10;
    private static final int MAX_LINES = 64;
    private static final int MAX_WORLD_SEGMENTS = MAX_LINES - MAX_CUTS;
    private static final double CRACK_START = 41.0;
    private static final double SEAL_CRACK_TICKS = 3.0;
    private static final int MAX_SHARDS = 400;
    private static final float NEAR_W = 0.05F;

    private static ZenithRiftClient.Rift rift;
    /** 随机补足用的裂纹（种子决定）：经过的点和像素空间里的角度。 */
    private static final float[] RANDOM_X = new float[MAX_CUTS];
    private static final float[] RANDOM_Y = new float[MAX_CUTS];
    private static final float[] RANDOM_ANGLE = new float[MAX_CUTS];
    private static final float[] CUT_AMP = new float[MAX_CUTS];
    /** 碎裂裂纹：起点（斩痕中点，uv）、方向（uv）、贯穿全屏的两个端点（uv）。 */
    private static final float[] CUT_X = new float[MAX_CUTS];
    private static final float[] CUT_Y = new float[MAX_CUTS];
    private static final float[] CUT_DX = new float[MAX_CUTS];
    private static final float[] CUT_DY = new float[MAX_CUTS];
    private static final float[] CUT_ENDS = new float[MAX_CUTS * 4];
    private static int cutCount;
    /** 定格时的世界斩痕投影：每条 8 个数（a.xy、b.xy、完整度、亮度、错位、宽度）。 */
    private static final float[] FROZEN_SEGMENTS = new float[MAX_WORLD_SEGMENTS * 8];
    private static int frozenSegmentCount;
    private static final float[] LIVE_SEGMENTS = new float[MAX_WORLD_SEGMENTS * 8];
    private static final float[] ROW = new float[8];
    private static final float[] SHARD_X = new float[32];
    private static final float[] SHARD_Y = new float[32];

    private static final Matrix4f PROJECTION = new Matrix4f();
    private static final Matrix4f VIEW = new Matrix4f();
    private static final Vector4f CLIP_A = new Vector4f();
    private static final Vector4f CLIP_B = new Vector4f();
    private static Vec3 camera = Vec3.ZERO;

    private static TextureTarget domainCopy;
    private static boolean domainFailed;
    private static float focusX = .5F, focusY = .5F;
    private static TextureTarget copy;
    private static TextureTarget frozen;
    private static TextureTarget processed;
    private static boolean frozenTaken;
    private static boolean processedReady;
    private static List<Shard> shards;
    private static int lineTexture = -1;
    private static FloatBuffer lineData;
    private static boolean failed;

    private ZenithRiftScreen() {
    }

    /** 一块碎片：屏幕 uv 下的凸多边形，加上飞散参数。 */
    private record Shard(float[] xs, float[] ys, float cx, float cy, float dirX, float dirY, float speed,
            float spin, float gravity, float roll, float depth) {
    }

    static void start(ZenithRiftClient.Rift next) {
        rift = next;
        focusX = focusY = .5F;
        HiltInsert.clear();
        frozenTaken = false;
        processedReady = false;
        frozenSegmentCount = 0;
        cutCount = 0;
        shards = null;
        Random random = new Random(next.seed ^ 0x7C3A9E15D2B4F681L);
        for (int i = 0; i < MAX_CUTS; i++) {
            RANDOM_X[i] = 0.12F + random.nextFloat() * 0.76F;
            RANDOM_Y[i] = 0.12F + random.nextFloat() * 0.76F;
            RANDOM_ANGLE[i] = random.nextFloat() * (float) Math.PI;
            CUT_AMP[i] = (0.0020F + random.nextFloat() * 0.0035F) * (random.nextBoolean() ? 1.0F : -1.0F);
        }
    }

    /** 结束屏幕层；{@code which} 为 null 时无条件结束。 */
    static void stop(ZenithRiftClient.Rift which) {
        if (which != null && which != rift) return;
        rift = null;
        shards = null;
        frozenTaken = false;
        processedReady = false;
        if (!RenderSystem.isOnRenderThread()) return;
        HiltInsert.clear();
        if (copy != null) copy.destroyBuffers();
        if (frozen != null) frozen.destroyBuffers();
        if (processed != null) processed.destroyBuffers();
        copy = frozen = processed = null;
    }

    static void captureCamera(Matrix4f projection, Matrix4f view, Vec3 position) {
        PROJECTION.set(projection);
        VIEW.set(view);
        camera = position;
    }

    static void reloaded() {
        failed = domainFailed = false;
        if (!RenderSystem.isOnRenderThread()) return;
        releaseDomain();
        HiltInsert.clear();
    }

    static void disconnect() {
        stop(null);
        if (!RenderSystem.isOnRenderThread()) return;
        releaseDomain();
        if (lineTexture >= 0) GlStateManager._deleteTexture(lineTexture);
        lineTexture = -1;
        if (lineData != null) MemoryUtil.memFree(lineData);
        lineData = null;
    }

    /** Invoked after the pack's composite, before any HUD draw calls. */
    public static void render(float partialTick) {
        if (rift == null && domainCopy == null && ArtDirection.current() == null) return;
        Minecraft mc = Minecraft.getInstance();
        ArtDirection.Track track = ArtDirection.current();
        if (mc.screen != null || track==null || track.art==ArtDirection.Art.CUT) releaseDomain();
        else {
            if (rift!=null) stop(null);
            drawDomain(mc,track,partialTick);
            return;
        }
        if (rift==null) return;
        ShaderInstance shader = ZenithRiftShaders.screen;
        if (failed || shader==null || track==null || track.id!=rift.id || rift.ended || rift.level!=mc.level) {
            stop(null);
            return;
        }
        if (mc.screen!=null) return;
        double t = track.age(partialTick);
        if (t >= ZenithRiftArts.DURATION) {
            stop(null);
            return;
        }
        try {
            draw(mc, shader, t);
        } catch (RuntimeException error) {
            failed = true;
            stop(null);
            SenDims.LOGGER.warn("True Judgement Cut screen effect failed; screen effects are disabled for this session", error);
        } finally {
            restoreState();
        }
    }

    private static void releaseDomain() {
        if (domainCopy!=null) domainCopy.destroyBuffers();
        domainCopy=null;
    }

    private static boolean project(Vec3 v) {
        CLIP_A.set((float)(v.x-camera.x),(float)(v.y-camera.y),(float)(v.z-camera.z),1);
        VIEW.transform(CLIP_A);
        PROJECTION.transform(CLIP_A);
        return CLIP_A.w>NEAR_W;
    }

    private static void drawDomain(Minecraft mc, ArtDirection.Track a,float partial) {
        var shader=ZenithRiftShaders.domain;
        if(domainFailed || shader==null) return;
        float age=a.age(partial);
        boolean eye=a.art==ArtDirection.Art.VOID;
        double distance=mc.player.position().distanceTo(a.origin);
        float strength=(float)((1-ZenithRiftClient.smooth((distance-(eye?11:15))/4))
                * Math.min(1,SenDimsConfig.BLADE_VFX_INTENSITY.get()));
        if(strength<.002F) { releaseDomain(); return; }
        RenderTarget main=mc.getMainRenderTarget();
        try {
            domainCopy=ensure(domainCopy,main.width,main.height);
            blit(main,domainCopy);
            main.bindWrite(true);
            float fx=.5F,fy=.5F,r=.01F,visible=0;
            if (eye && project(a.local(0,2.4,7.5))) {
                fx=.5F+.5F*CLIP_A.x/CLIP_A.w;
                fy=.5F+.5F*CLIP_A.y/CLIP_A.w;
                r=Math.min(.47F, Math.abs(PROJECTION.m11())*.85F/CLIP_A.w);
                visible=(float)(1-ZenithRiftClient.smooth((Math.max(Math.abs(fx-.5),Math.abs(fy-.5))-.42)/.31));
                fx=Math.max(-.45F,Math.min(1.45F,fx));
                fy=Math.max(-.45F,Math.min(1.45F,fy));
            }
            shader.setSampler("DiffuseSampler",domainCopy.getColorTextureId());
            shader.safeGetUniform("Focus").set(fx,fy,r,visible);
            set(shader,"Aspect",main.width/(float)Math.max(1,main.height));
            set(shader,"Age",age);
            set(shader,"Mode",eye?0:1);
            set(shader,"Ground",mc.player.onGround()?1:0);
            set(shader,"Intensity",strength);
            ArtEdges.bind(shader);
            controls(shader);
            RenderSystem.disableBlend();
            fullscreen(shader);
        } catch (RuntimeException error) {
            domainFailed=true;
            releaseDomain();
            SenDims.LOGGER.warn("Disabling domain post process until resource reload",error);
        } finally {
            restoreState();
        }
    }

    private static void controls(ShaderInstance shader) {
        set(shader,"Blur",SenDimsConfig.SA_BLUR.get().floatValue());
        set(shader,"Invert",SenDimsConfig.SA_INVERSION.get().floatValue());
        set(shader,"Flash",SenDimsConfig.ZENITH_FLASH_INTENSITY.get().floatValue());
    }

    private static void draw(Minecraft mc, ShaderInstance shader, double t) {
        RenderTarget main = mc.getMainRenderTarget();
        int width = main.width;
        int height = main.height;
        float aspect = (float) width / Math.max(1, height);
        if (t < ZenithRiftArts.SHATTER && (t < ZenithRiftArts.FREEZE || !frozenTaken)) {
            copy = ensure(copy, width, height);
            blit(main, copy);
        }
        if (!frozenTaken && t < ZenithRiftArts.SHATTER) {
            if (project(rift.focus)) {
                focusX=Math.max(.28F,Math.min(.72F,.5F+.5F*CLIP_A.x/CLIP_A.w));
                focusY=Math.max(.30F,Math.min(.70F,.5F+.5F*CLIP_A.y/CLIP_A.w));
            } else {
                focusX = focusY = .5F;
            }
        }
        if (t < ZenithRiftArts.FREEZE) {
            int count = fillLines(t, true);
            process(shader, copy, main, t, count, aspect);
        } else if (t < ZenithRiftArts.SHATTER) {
            freezeFrame(aspect);
            int count = fillLines(t, false);
            process(shader, frozen, main, t, count, aspect);
        } else {
            // Render the fully fractured world exactly once. Even a dropped return frame cannot
            // accidentally bake the close-up, HUD or an open menu into flying shards.
            if (!processedReady) {
                processed = ensure(processed, width, height);
                if (frozenTaken) process(shader, frozen, processed, 59.99, fillLines(59.99,false), aspect);
                else blit(main, processed);
                processedReady = true;
                main.bindWrite(true);
            }
            if (shards == null) shards = split(aspect);
            shatter(main, t, width, height);
        }
        flash(t);
    }

    /** 定格：本帧的画面已经由乱斩阶段一直在用的拷贝缓冲接住，直接把它换成定格图，不另建缓冲再拷。 */
    private static void freezeFrame(float aspect) {
        if (frozenTaken) return;
        TextureTarget spare = frozen;
        frozen = copy;
        copy = spare;
        Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
        frozenSegmentCount = projectWorld(ZenithRiftArts.FREEZE - 0.01, FROZEN_SEGMENTS);
        for (int i = 0; i < frozenSegmentCount; i++) {
            FROZEN_SEGMENTS[i * 8 + 5] = 0.35F;
        }
        buildCuts(aspect);
        frozenTaken = true;
    }

    /** 裂纹取定格画面里屏幕上最长的斩痕，沿斩痕方向延长到贯穿全屏；不足时用随机裂纹补足。 */
    private static void buildCuts(float aspect) {
        cutCount = 0;
        for (int i = 0; i < FOCUS_CUTS; i++) {
            double a = i * Math.PI / FOCUS_CUTS + RANDOM_ANGLE[i] * .057;
            addCut(focusX+(RANDOM_X[i]-.5F)*.065F,focusY+(RANDOM_Y[i]-.5F)*.067F,
                    (float)Math.cos(a)/aspect,(float)Math.sin(a));
        }
        Integer[] order = new Integer[frozenSegmentCount];
        float[] length = new float[frozenSegmentCount];
        for (int i = 0; i < frozenSegmentCount; i++) {
            order[i] = i;
            float ex = (FROZEN_SEGMENTS[i * 8 + 2] - FROZEN_SEGMENTS[i * 8]) * aspect;
            float ey = FROZEN_SEGMENTS[i * 8 + 3] - FROZEN_SEGMENTS[i * 8 + 1];
            length[i] = ex * ex + ey * ey;
        }
        java.util.Arrays.sort(order, (a, b) -> Float.compare(length[b], length[a]));
        for (int k = 0; k < order.length && cutCount < MAX_CUTS; k++) {
            int o = order[k] * 8;
            float ax = FROZEN_SEGMENTS[o];
            float ay = FROZEN_SEGMENTS[o + 1];
            float bx = FROZEN_SEGMENTS[o + 2];
            float by = FROZEN_SEGMENTS[o + 3];
            float mx = Math.min(0.98F, Math.max(0.02F, (ax + bx) * 0.5F));
            float my = Math.min(0.98F, Math.max(0.02F, (ay + by) * 0.5F));
            addCut(mx, my, bx - ax, by - ay);
        }
        for (int i = 0; cutCount < MIN_CUTS && i < MAX_CUTS; i++) {
            addCut(RANDOM_X[i], RANDOM_Y[i], (float) Math.cos(RANDOM_ANGLE[i]) / aspect, (float) Math.sin(RANDOM_ANGLE[i]));
        }
    }

    private static void addCut(float x, float y, float dx, float dy) {
        float[] ends = ROW;
        if (!clipLine(x, y, dx, dy, ends)) return;
        CUT_X[cutCount] = x;
        CUT_Y[cutCount] = y;
        CUT_DX[cutCount] = dx;
        CUT_DY[cutCount] = dy;
        System.arraycopy(ends, 0, CUT_ENDS, cutCount * 4, 4);
        cutCount++;
    }

    // ---------------------------------------------------------------- 线段数据

    /**
     * 填写线段纹理，返回线段数。live 为 true 时只有按当前镜头投影的世界斩痕；
     * 定格阶段用定格时的投影，收刀前再加上从斩痕处向两端裂开的裂纹。
     */
    private static int fillLines(double t, boolean live) {
        FloatBuffer data = lineData();
        for (int i = 0; i < data.capacity(); i++) data.put(i, 0.0F);
        int count = 0;
        float[] row = ROW;
        if (!live && t >= CRACK_START) {
            // 伸展距离与折射强度分开。主裂纹分两拍抵达屏幕边缘，保留入鞘时的最后一次错位。
            double elapsed = t - CRACK_START;
            float first = (float) ZenithRiftClient.smooth(elapsed / 7.0);
            float second = (float) ZenithRiftClient.smooth((elapsed - .75) / 8.5);
            float seal = (float) ZenithRiftClient.smooth((t - ZenithRiftArts.SHEATH) / SEAL_CRACK_TICKS);
            float branches = .88F * (float) ZenithRiftClient.smooth((elapsed - 1.25) / 10.5) + .12F * seal;
            float tension = .56F * (float) ZenithRiftClient.smooth(elapsed / 8.0) + .44F * seal;
            for (int i = 0; i < cutCount; i++) {
                boolean primary = i < FOCUS_CUTS;
                boolean leading = (i & 1) == 0;
                float reach = primary ? (leading ? first : second) : branches;
                float x = CUT_X[i];
                float y = CUT_Y[i];
                row[0] = x + (CUT_ENDS[i * 4] - x) * reach;
                row[1] = y + (CUT_ENDS[i * 4 + 1] - y) * reach;
                row[2] = x + (CUT_ENDS[i * 4 + 2] - x) * reach;
                row[3] = y + (CUT_ENDS[i * 4 + 3] - y) * reach;
                row[4] = tension;
                row[5] = .9F + .6F * tension;
                row[6] = CUT_AMP[i] * tension;
                // 正值留给世界刀痕的投影宽度。入鞘后逐步回到原有碎片边缘的细度。
                float weight = primary ? (leading ? 1F : .72F) : .28F;
                row[7] = -weight * reach * (1F - seal);
                put(data, count++, row);
            }
        }
        if (live) {
            int n = projectWorld(t, LIVE_SEGMENTS);
            for (int i = 0; i < n; i++) {
                System.arraycopy(LIVE_SEGMENTS, i * 8, row, 0, 8);
                put(data, count++, row);
            }
        } else {
            for (int i = 0; i < frozenSegmentCount; i++) {
                System.arraycopy(FROZEN_SEGMENTS, i * 8, row, 0, 8);
                put(data, count++, row);
            }
        }
        upload(data);
        return count;
    }

    private static void put(FloatBuffer data, int index, float[] row) {
        for (int k = 0; k < 4; k++) {
            data.put(index * 4 + k, row[k]);
            data.put((MAX_LINES + index) * 4 + k, row[4 + k]);
        }
    }

    /** 经过 (px, py)、方向 (dx, dy) 的直线与屏幕矩形的两个交点（uv）。 */
    private static boolean clipLine(double px, double py, double dx, double dy, float[] out) {
        double lo = Double.NEGATIVE_INFINITY;
        double hi = Double.POSITIVE_INFINITY;
        if (Math.abs(dx) > 1.0E-9) {
            double a = -px / dx;
            double b = (1.0 - px) / dx;
            lo = Math.max(lo, Math.min(a, b));
            hi = Math.min(hi, Math.max(a, b));
        }
        if (Math.abs(dy) > 1.0E-9) {
            double a = -py / dy;
            double b = (1.0 - py) / dy;
            lo = Math.max(lo, Math.min(a, b));
            hi = Math.min(hi, Math.max(a, b));
        }
        if (!(hi > lo) || Double.isInfinite(lo) || Double.isInfinite(hi)) return false;
        out[0] = (float) (px + dx * lo);
        out[1] = (float) (py + dy * lo);
        out[2] = (float) (px + dx * hi);
        out[3] = (float) (py + dy * hi);
        return true;
    }

    /**
     * 把世界斩痕投影到屏幕（只取最新的 40 条），近裁剪面后面的部分裁掉。
     * 宽度按斩痕实际粗细和中点深度做透视：近处的斩痕错位带更宽、更强，远处的细而弱。
     */
    private static int projectWorld(double t, float[] out) {
        int count = 0;
        ZenithRiftClient.Slash[] slashes = rift.slashes;
        for (int i = slashes.length - 1; i >= 0 && count < MAX_WORLD_SEGMENTS; i--) {
            ZenithRiftClient.Slash slash = slashes[i];
            float light = slash.brightness(t);
            if (light <= 0.05F) continue;
            double length = slash.length() * slash.grownAt(t);
            if (length < 0.05) continue;
            CLIP_A.set((float) (slash.x() - camera.x), (float) (slash.y() - camera.y), (float) (slash.z() - camera.z), 1.0F);
            CLIP_B.set((float) (slash.x() + slash.dx() * length - camera.x), (float) (slash.y() + slash.dy() * length - camera.y),
                    (float) (slash.z() + slash.dz() * length - camera.z), 1.0F);
            VIEW.transform(CLIP_A);
            PROJECTION.transform(CLIP_A);
            VIEW.transform(CLIP_B);
            PROJECTION.transform(CLIP_B);
            if (CLIP_A.w < NEAR_W && CLIP_B.w < NEAR_W) continue;
            if (CLIP_A.w < NEAR_W) clipNear(CLIP_A, CLIP_B);
            else if (CLIP_B.w < NEAR_W) clipNear(CLIP_B, CLIP_A);
            float ax = CLIP_A.x / CLIP_A.w * 0.5F + 0.5F;
            float ay = CLIP_A.y / CLIP_A.w * 0.5F + 0.5F;
            float bx = CLIP_B.x / CLIP_B.w * 0.5F + 0.5F;
            float by = CLIP_B.y / CLIP_B.w * 0.5F + 0.5F;
            if (Math.max(ax, bx) < -0.1F || Math.min(ax, bx) > 1.1F || Math.max(ay, by) < -0.1F || Math.min(ay, by) > 1.1F) continue;
            if (Math.abs(bx - ax) + Math.abs(by - ay) < 0.004F) continue;
            float depth = Math.max(NEAR_W, (CLIP_A.w + CLIP_B.w) * 0.5F);
            float width = (float) (slash.width() * Math.abs(PROJECTION.m11()) / (2.0 * depth));
            float strength = Math.min(1.0F, light);
            int o = count * 8;
            out[o] = ax;
            out[o + 1] = ay;
            out[o + 2] = bx;
            out[o + 3] = by;
            out[o + 4] = (float) slash.grownAt(t);
            out[o + 5] = (slash.primary() ? 1F : .62F) * strength;
            out[o + 6] = Math.min(0.02F, Math.max(0.0015F, width * 1.5F)) * strength;
            out[o + 7] = Math.min(.024F, Math.max(.0006F, width * .5F));
            count++;
        }
        return count;
    }

    /** behind 在近裁剪面之后：沿齐次坐标插值到 w = NEAR_W。 */
    private static void clipNear(Vector4f behind, Vector4f front) {
        float k = (NEAR_W - behind.w) / (front.w - behind.w);
        behind.set(behind.x + (front.x - behind.x) * k, behind.y + (front.y - behind.y) * k,
                behind.z + (front.z - behind.z) * k, NEAR_W);
    }

    private static FloatBuffer lineData() {
        if (lineData == null) lineData = MemoryUtil.memAllocFloat(MAX_LINES * 2 * 4);
        return lineData;
    }

    private static void upload(FloatBuffer data) {
        boolean allocate = lineTexture < 0;
        if (allocate) {
            lineTexture = GlStateManager._genTexture();
            GlStateManager._bindTexture(lineTexture);
            GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
            GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
            GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
            GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        } else {
            GlStateManager._bindTexture(lineTexture);
        }
        // 原版上传贴图时会改这几项像素存储参数且不复原
        GlStateManager._pixelStore(GL11.GL_UNPACK_ROW_LENGTH, 0);
        GlStateManager._pixelStore(GL11.GL_UNPACK_SKIP_PIXELS, 0);
        GlStateManager._pixelStore(GL11.GL_UNPACK_SKIP_ROWS, 0);
        GlStateManager._pixelStore(GL11.GL_UNPACK_ALIGNMENT, 4);
        data.clear();
        if (allocate) {
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_RGBA32F, MAX_LINES, 2, 0, GL11.GL_RGBA, GL11.GL_FLOAT, data);
        } else {
            GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, MAX_LINES, 2, GL11.GL_RGBA, GL11.GL_FLOAT, data);
        }
        GlStateManager._bindTexture(0);
    }

    // ---------------------------------------------------------------- 画面处理

    private static void process(ShaderInstance shader, RenderTarget source, RenderTarget target, double t, int count,
            float aspect) {
        target.bindWrite(true);
        boolean frozenPhase = t >= ZenithRiftArts.FREEZE;
        double freezeIn = frozenPhase ? ZenithRiftClient.smooth((t - ZenithRiftArts.FREEZE) / 3.0) : 0.0;
        float darken = (float) (0.45 * ZenithRiftClient.smooth(t / ZenithRiftArts.SLASH_START) + 0.1 * freezeIn);
        float freeze = frozenPhase
                ? (float) (0.5 * freezeIn + 1.2 * ZenithRiftClient.smooth((t - (ZenithRiftArts.SHEATH - 2.0)) / 5.0))
                : 0.0F;
        shader.setSampler("DiffuseSampler", source.getColorTextureId());
        shader.setSampler("LineSampler", lineTexture);
        set(shader, "LineCount", count);
        set(shader, "Darken", darken);
        ArtDirection.Track track=ArtDirection.current();
        boolean macro = track!=null && !track.cancelledCamera && SenDimsConfig.SA_CINEMA.get()
                && SenDimsConfig.SA_CAMERA.get() > 0
                && Minecraft.getInstance().options.getCameraType()==net.minecraft.client.CameraType.THIRD_PERSON_BACK;
        int insert = t>=50.8 && t<59 ? HiltInsert.render(t,aspect,macro) : -1;
        target.bindWrite(true);
        shader.setSampler("HiltSampler",insert<0?source.getColorTextureId():insert);
        shader.safeGetUniform("Focus").set(focusX,focusY);
        set(shader,"Insert",insert<0?0:macro?2:1);
        set(shader,"Age",(float)t);
        controls(shader);
        set(shader, "Freeze", freeze);
        set(shader, "Aspect", aspect);
        RenderSystem.disableBlend();
        fullscreen(shader);
    }

    private static void set(ShaderInstance shader, String name, float value) {
        shader.safeGetUniform(name).set(value);
    }

    private static void fullscreen(ShaderInstance shader) {
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(() -> shader);
        BufferBuilder builder = Tesselator.getInstance().getBuilder();
        builder.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION);
        builder.vertex(-1.0D, -1.0D, 0.0D).endVertex();
        builder.vertex(3.0D, -1.0D, 0.0D).endVertex();
        builder.vertex(-1.0D, 3.0D, 0.0D).endVertex();
        BufferUploader.drawWithShader(builder.end());
    }

    // ---------------------------------------------------------------- 碎裂

    /** 用 24 条切线依次切分屏幕矩形，得到凸多边形碎片（最多 301 块）。 */
    private static List<Shard> split(float aspect) {
        List<float[]> pieces = new ArrayList<>();
        pieces.add(new float[]{0.0F, 0.0F, 1.0F, 0.0F, 1.0F, 1.0F, 0.0F, 1.0F});
        if (cutCount == 0) buildCuts(aspect);
        for (int i = 0; i < cutCount && pieces.size() < MAX_SHARDS; i++) {
            float px = CUT_X[i];
            float py = CUT_Y[i];
            float nx = -CUT_DY[i];
            float ny = CUT_DX[i];
            List<float[]> next = new ArrayList<>(pieces.size() * 2);
            for (float[] piece : pieces) {
                if (next.size() + 2 > MAX_SHARDS) {
                    next.add(piece);
                    continue;
                }
                float[] positive = clip(piece, px, py, nx, ny);
                float[] negative = clip(piece, px, py, -nx, -ny);
                if (positive != null) next.add(positive);
                if (negative != null) next.add(negative);
            }
            pieces = next;
        }
        Random random = new Random(rift.seed ^ 0x3D91B7E2A45C0F17L);
        List<Shard> out = new ArrayList<>(pieces.size());
        for (float[] piece : pieces) {
            int n = piece.length / 2;
            float[] xs = new float[n];
            float[] ys = new float[n];
            float cx = 0.0F;
            float cy = 0.0F;
            for (int k = 0; k < n; k++) {
                xs[k] = piece[k * 2];
                ys[k] = piece[k * 2 + 1];
                cx += xs[k];
                cy += ys[k];
            }
            cx /= n;
            cy /= n;
            double angle = Math.atan2(cy - focusY, (cx - focusX) * aspect) + (random.nextDouble() - 0.5) * 1.2;
            out.add(new Shard(xs, ys, cx, cy, (float) Math.cos(angle), (float) Math.sin(angle),
                    0.014F + random.nextFloat() * 0.025F, (random.nextFloat() - 0.5F) * 0.112F,
                    0.0025F * (0.7F + random.nextFloat() * 0.6F),
                    (.055F + random.nextFloat() * .136F) * (random.nextBoolean() ? 1 : -1),
                    random.nextFloat() * .66F - .22F));
        }
        out.sort(java.util.Comparator.comparingDouble(Shard::depth));
        return out;
    }

    /** 保留多边形在 (p, n) 正侧的部分；不足三个顶点时返回 null。 */
    private static float[] clip(float[] poly, float px, float py, float nx, float ny) {
        int n = poly.length / 2;
        float[] out = new float[(n + 1) * 2];
        int m = 0;
        for (int k = 0; k < n; k++) {
            float ax = poly[k * 2];
            float ay = poly[k * 2 + 1];
            float bx = poly[(k + 1) % n * 2];
            float by = poly[(k + 1) % n * 2 + 1];
            float da = (ax - px) * nx + (ay - py) * ny;
            float db = (bx - px) * nx + (by - py) * ny;
            if (da >= 0.0F) {
                out[m++] = ax;
                out[m++] = ay;
            }
            if (da >= 0.0F != db >= 0.0F) {
                float k2 = da / (da - db);
                out[m++] = ax + (bx - ax) * k2;
                out[m++] = ay + (by - ay) * k2;
            }
        }
        if (m < 6) return null;
        float[] trimmed = new float[m];
        System.arraycopy(out, 0, trimmed, 0, m);
        return area(trimmed) < 1.0E-7F ? null : trimmed;
    }

    private static float area(float[] poly) {
        int n = poly.length / 2;
        float sum = 0.0F;
        for (int k = 0; k < n; k++) {
            int j = (k + 1) % n;
            sum += poly[k * 2] * poly[j * 2 + 1] - poly[j * 2] * poly[k * 2 + 1];
        }
        return Math.abs(sum) * 0.5F;
    }

    /** 碎片直接画在实时画面上：飞开的地方露出的就是当前的世界。 */
    private static void shatter(RenderTarget main, double t, int width, int height) {
        main.bindWrite(true);
        float s = (float) (t - ZenithRiftArts.SHATTER);
        float shardAlpha = (float) (1.0 - ZenithRiftClient.smooth((t - (ZenithRiftArts.RELEASE - 8.0)) / 8.0));
        if (shardAlpha <= 0.003F || shards.isEmpty()) return;

        beginScreenSpace();
        try {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            RenderSystem.setShaderTexture(0, processed.getColorTextureId());
            BufferBuilder builder = Tesselator.getInstance().getBuilder();
            builder.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_TEX_COLOR);
            float dispersion = (float) ZenithRiftClient.smooth(s / 5.0);
            float[] px = SHARD_X;
            float[] py = SHARD_Y;
            for (Shard shard : shards) {
                int n = transform(shard, s, width, height, px, py);
                // The centre opens first. Edge-on fragments catch a thin reflection before turning away.
                float facing = Math.abs((float) Math.cos(shard.roll * s));
                float centre = (float) Math.hypot((shard.cx - focusX) * width / height, shard.cy - focusY);
                float clear = (float) (1 - ZenithRiftClient.smooth(centre / .33));
                int alpha = Math.round(shardAlpha * 255 * (1 - dispersion * (.23F + .52F * clear + .2F * facing)));
                for (int k = 1; k + 1 < n; k++) {
                    shardVertex(builder, px[0], py[0], shard.xs[0], shard.ys[0], width, height, alpha);
                    shardVertex(builder, px[k], py[k], shard.xs[k], shard.ys[k], width, height, alpha);
                    shardVertex(builder, px[k + 1], py[k + 1], shard.xs[k + 1], shard.ys[k + 1], width, height, alpha);
                }
            }
            BufferUploader.drawWithShader(builder.end());

            float glow = (float) ((0.25 + 0.9 * Math.exp(-s / 5.0)) * shardAlpha);
            float thickness = Math.max(.55F, height / 1350.0F);
            // 原版 position_color 着色器应用时会把混合方式改回普通透明混合（它的 JSON 自带 blend），
            // 叠加混合在这里不可靠，描边按透明度混合。
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            for (Shard shard : shards) {
                int n = transform(shard, s, width, height, px, py);
                float reflect = Math.abs((float) Math.sin(s * shard.roll));
                int edgeAlpha = Math.min(255, Math.round(glow * (86 + 192 * reflect * reflect)));
                for (int k = 0; k < n; k++) {
                    int j = (k + 1) % n;
                    edge(builder, px[k], py[k], px[j], py[j], thickness, width, height, edgeAlpha);
                }
            }
            BufferUploader.drawWithShader(builder.end());
        } finally {
            endScreenSpace();
        }
    }

    /** Each pane pitches about its own in-plane axis, then recedes or approaches the camera. */
    private static int transform(Shard shard, float s, int width, int height, float[] px, float[] py) {
        int n = Math.min(shard.xs.length, px.length);
        float progress = s * (.62F + .064F * s);
        float travel = shard.speed * progress;
        float ox = shard.dirX * travel * height;
        float oy = (shard.dirY * travel - .5F * shard.gravity * s * s) * height;
        float cos = (float) Math.cos(shard.spin * s);
        float sin = (float) Math.sin(shard.spin * s);
        float fold = (float) Math.cos(shard.roll * s);
        float lift = (float) Math.sin(shard.roll * s);
        float cx = shard.cx * width;
        float cy = shard.cy * height;
        float depth = 1 - shard.depth * s * .055F;
        for (int k = 0; k < n; k++) {
            float rx = shard.xs[k] * width - cx;
            float ry = shard.ys[k] * height - cy;
            float along = rx * shard.dirX + ry * shard.dirY;
            float shift = (fold - 1) * along;
            rx += shift * shard.dirX;
            ry += shift * shard.dirY;
            float scale = 1 / Math.max(.45F, depth - lift * along / height * .58F);
            px[k] = cx + ox + (rx * cos - ry * sin) * scale;
            py[k] = cy + oy + (rx * sin + ry * cos) * scale;
        }
        return n;
    }

    private static void shardVertex(BufferBuilder builder, float x, float y, float u, float v, int width, int height,
            int alpha) {
        builder.vertex(x / width * 2.0F - 1.0F, y / height * 2.0F - 1.0F, 0.0F).uv(u, v)
                .color(255, 255, 255, alpha).endVertex();
    }

    private static void edge(BufferBuilder builder, float ax, float ay, float bx, float by, float thickness,
            int width, int height, int alpha) {
        float dx = bx - ax;
        float dy = by - ay;
        float length = (float) Math.sqrt(dx * dx + dy * dy);
        if (length < 0.5F) return;
        float nx = -dy / length * thickness;
        float ny = dx / length * thickness;
        edgeVertex(builder, ax + nx, ay + ny, width, height, alpha);
        edgeVertex(builder, bx + nx, by + ny, width, height, alpha);
        edgeVertex(builder, bx - nx, by - ny, width, height, alpha);
        edgeVertex(builder, ax - nx, ay - ny, width, height, alpha);
    }

    private static void edgeVertex(BufferBuilder builder, float x, float y, int width, int height, int alpha) {
        builder.vertex(x / width * 2.0F - 1.0F, y / height * 2.0F - 1.0F, 0.0F).color(150, 195, 255, alpha).endVertex();
    }

    // ---------------------------------------------------------------- 闪光

    /** 定格时一下轻闪，碎裂时一下强闪。强度乘以配置的闪光强度。 */
    private static void flash(double t) {
        double f = 0.0;
        if (t >= ZenithRiftArts.FREEZE) f += 0.12 * Math.exp(-(t - ZenithRiftArts.FREEZE) / 2.5);
        if (t >= ZenithRiftArts.SHATTER) f += 0.28 * Math.exp(-(t - ZenithRiftArts.SHATTER) / 1.65);
        f *= SenDimsConfig.ZENITH_FLASH_INTENSITY.get();
        if (f <= 0.003) return;
        int c = Math.min(255, (int) Math.round(f * 255.0));
        beginScreenSpace();
        try {
            // 白闪用白色加透明度做普通混合。不能用叠加混合配不透明的灰色：position_color 着色器应用时
            // 会把混合方式改回普通透明混合，不透明的灰色就成了盖住全屏、逐渐变黑的方块（之前的黑屏就是这个）。
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            BufferBuilder builder = Tesselator.getInstance().getBuilder();
            builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            builder.vertex(-1.0F, -1.0F, 0.0F).color(255, 255, 255, c).endVertex();
            builder.vertex(1.0F, -1.0F, 0.0F).color(255, 255, 255, c).endVertex();
            builder.vertex(1.0F, 1.0F, 0.0F).color(255, 255, 255, c).endVertex();
            builder.vertex(-1.0F, 1.0F, 0.0F).color(255, 255, 255, c).endVertex();
            BufferUploader.drawWithShader(builder.end());
        } finally {
            endScreenSpace();
        }
    }

    // ---------------------------------------------------------------- GL 状态

    /** 投影和模型视图都设为单位矩阵，顶点直接给 NDC 坐标。 */
    static void beginScreenSpace() {
        RenderSystem.backupProjectionMatrix();
        RenderSystem.setProjectionMatrix(new Matrix4f(), VertexSorting.ORTHOGRAPHIC_Z);
        PoseStack modelView = RenderSystem.getModelViewStack();
        modelView.pushPose();
        modelView.setIdentity();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
    }

    static void endScreenSpace() {
        RenderSystem.getModelViewStack().popPose();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.restoreProjectionMatrix();
    }

    private static void restoreState() {
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
    }

    private static TextureTarget ensure(TextureTarget target, int width, int height) {
        if (target == null) {
            target = new TextureTarget(width, height, false, Minecraft.ON_OSX);
            target.setFilterMode(GL11.GL_LINEAR);
        } else if (target.width != width || target.height != height) {
            target.resize(width, height, Minecraft.ON_OSX);
            target.setFilterMode(GL11.GL_LINEAR);
        }
        return target;
    }

    private static void blit(RenderTarget source, RenderTarget target) {
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, source.frameBufferId);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, target.frameBufferId);
        boolean same = source.width == target.width && source.height == target.height;
        GlStateManager._glBlitFrameBuffer(0, 0, source.width, source.height, 0, 0, target.width, target.height,
                GL11.GL_COLOR_BUFFER_BIT, same ? GL11.GL_NEAREST : GL11.GL_LINEAR);
        GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
    }
}
