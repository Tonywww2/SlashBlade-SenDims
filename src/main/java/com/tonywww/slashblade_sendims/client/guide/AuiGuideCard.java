package com.tonywww.slashblade_sendims.client.guide;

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
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraftforge.client.ForgeHooksClient;
import net.minecraftforge.fml.ModList;
import org.joml.Matrix4f;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.UUID;

/**
 * 用 ApricityUI 排版卡片文字，结果画进一张离屏贴图；之后每帧只贴这一张图。
 * 只有内容、界面缩放或 ApricityUI 自己的样式/字体还没就绪时才重画。
 * 贴图只含文字、底色纯黑，贴到 Tetra 面板上时用加色混合，不依赖离屏贴图的 alpha。
 * ApricityUI 不是硬依赖，全部通过 MethodHandle 调用，找不到或出错就退回原版字体。
 */
final class AuiGuideCard {
    static final String PATH = "sdbf/guide_card.html";
    /** 内容变化后最多再补画这么多帧，等样式、字体异步就绪。 */
    private static final int SETTLE_LIMIT = 30;

    private static boolean resolved, broken;
    private static MethodHandle CREATE, SET_MANUAL, QUERY, SET_TEXT, OFFSET_H, DRAW, READY, PENDING, DISPOSED, UUID_OF, REMOVE, REFRESH_GEN;

    private Object doc, card, title, body, hint;
    private TextureTarget target;
    private int drawnVersion = -1;
    private float drawnScale;
    private long drawnGen = Long.MIN_VALUE;
    private int settle;
    private boolean ready;
    private float height;
    private int allocH = 72;
    private int waitFrames;

    static boolean available() {
        if (!resolved) {
            resolved = true;
            broken = !ModList.get().isLoaded("apricityui") || !resolve();
        }
        return !broken;
    }

    private static boolean resolve() {
        try {
            MethodHandles.Lookup l = MethodHandles.publicLookup();
            Class<?> api = Class.forName("com.sighs.apricityui.ApricityUI");
            Class<?> docC = Class.forName("com.sighs.apricityui.init.Document");
            Class<?> elC = Class.forName("com.sighs.apricityui.init.Element");
            Class<?> base = Class.forName("com.sighs.apricityui.render.Base");
            CREATE = l.findStatic(api, "createDocument", MethodType.methodType(docC, String.class));
            SET_MANUAL = l.findVirtual(docC, "setManuallyRendered", MethodType.methodType(void.class, boolean.class));
            QUERY = l.findVirtual(docC, "getElementById", MethodType.methodType(elC, String.class));
            SET_TEXT = l.findVirtual(elC, "setTextContent", MethodType.methodType(void.class, String.class));
            OFFSET_H = l.findVirtual(elC, "getOffsetHeight", MethodType.methodType(double.class));
            DRAW = l.findStatic(base, "drawOverlayDocument", MethodType.methodType(void.class, PoseStack.class, docC, float.class));
            READY = l.findVirtual(docC, "getReadyState", MethodType.methodType(String.class));
            PENDING = l.findVirtual(docC, "hasPendingVisualWork", MethodType.methodType(boolean.class));
            DISPOSED = l.findVirtual(docC, "isDisposed", MethodType.methodType(boolean.class));
            UUID_OF = l.findVirtual(docC, "getUuid", MethodType.methodType(UUID.class));
            REMOVE = l.findStatic(docC, "remove", MethodType.methodType(void.class, UUID.class));
            REFRESH_GEN = l.findVirtual(docC, "getRefreshGeneration", MethodType.methodType(long.class));
            return true;
        } catch (Throwable t) {
            SenDims.LOGGER.warn("[sdbf guide] ApricityUI API not found, using plain card", t);
            return false;
        }
    }

    boolean ready() {
        return ready;
    }

    float height() {
        return height;
    }

    /**
     * 必须在本帧画任何引导元素之前调用（可能切换帧缓冲）。返回贴图是否可用。
     */
    boolean prepare(GuiGraphics g, int version, String titleText, String bodyText, String hintText) {
        if (broken) return false;
        try {
            if (doc == null || (boolean) DISPOSED.invoke(doc)) {
                create();
                drawnVersion = -1;
            }
            if (card == null && !query()) {
                // DOM 可能还没解析完：等几帧，超时才放弃
                if (++waitFrames > 120) throw new IllegalStateException("guide_card.html is missing #card/#title/#body/#hint");
                return false;
            }
            float scale = (float) Minecraft.getInstance().getWindow().getGuiScale();
            long gen = (long) REFRESH_GEN.invoke(doc);
            boolean dirty = false;
            if (version != drawnVersion) {
                SET_TEXT.invoke(title, titleText);
                SET_TEXT.invoke(body, bodyText);
                SET_TEXT.invoke(hint, hintText);
                drawnVersion = version;
                settle = SETTLE_LIMIT;
                dirty = true;
            }
            if (scale != drawnScale || gen != drawnGen) {
                settle = SETTLE_LIMIT;
                dirty = true;
            }
            if (!dirty && settle > 0) {
                // 样式表、字体是异步就绪的：没就绪就补画，就绪后再多画一帧确认
                dirty = !"complete".equals(READY.invoke(doc)) || (boolean) PENDING.invoke(doc) || !ready;
                if (!dirty) settle = 0;
            }
            if (dirty) {
                if (settle > 0) settle--;
                render(g, scale);
                drawnScale = scale;
                drawnGen = gen;
            }
            return ready;
        } catch (Throwable t) {
            SenDims.LOGGER.warn("[sdbf guide] ApricityUI card failed, using plain card", t);
            broken = true;
            dispose();
            return false;
        }
    }

    private void create() throws Throwable {
        dispose();
        doc = CREATE.invoke(PATH);
        SET_MANUAL.invoke(doc, true);
        waitFrames = 0;
        ready = false;
        query();
    }

    private boolean query() throws Throwable {
        Object c = QUERY.invoke(doc, "card"), t = QUERY.invoke(doc, "title"), b = QUERY.invoke(doc, "body"), h = QUERY.invoke(doc, "hint");
        if (c == null || t == null || b == null || h == null) return false;
        card = c;
        title = t;
        body = b;
        hint = h;
        return true;
    }

    private void render(GuiGraphics g, float scale) throws Throwable {
        g.flush();
        draw(scale);
        float h = (float) (double) OFFSET_H.invoke(card);
        if (h > allocH) {
            // 卡片比贴图高：放大贴图再画一次（只在文字特别长时发生）
            allocH = Mth.ceil(h) + 8;
            draw(scale);
        }
        height = Math.min(h, allocH);
        // 样式、字体都就绪才算好；补画次数用完还没“就绪”也照常显示，避免一直停在原版字体
        boolean settled = "complete".equals(READY.invoke(doc)) && !(boolean) PENDING.invoke(doc);
        ready = height > 1f && (settled || settle <= 0);
    }

    private void draw(float scale) throws Throwable {
        Minecraft mc = Minecraft.getInstance();
        int pw = Mth.ceil(GuideCard.TEXT_W * scale), ph = Mth.ceil(allocH * scale);
        if (target == null || target.width != pw || target.height != ph) {
            if (target != null) target.destroyBuffers();
            target = new TextureTarget(pw, ph, false, Minecraft.ON_OSX);
        }
        Matrix4f proj = new Matrix4f(RenderSystem.getProjectionMatrix());
        VertexSorting sorting = RenderSystem.getVertexSorting();
        target.setClearColor(0f, 0f, 0f, 0f);
        target.clear(Minecraft.ON_OSX);
        target.bindWrite(true);
        RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0f, pw / scale, ph / scale, 0f, 1000f, ForgeHooksClient.getGuiFarPlane()), VertexSorting.ORTHOGRAPHIC_Z);
        try {
            DRAW.invoke(new PoseStack(), doc, 0f);
        } finally {
            RenderSystem.setProjectionMatrix(proj, sorting);
            mc.getMainRenderTarget().bindWrite(true);
            RenderSystem.defaultBlendFunc();
            RenderSystem.enableBlend();
        }
    }

    /** 把文字贴图加到面板上（加色混合，底色纯黑等于不画）。 */
    void blit(GuiGraphics g, float x, float y, float alpha) {
        if (!ready || target == null) return;
        float h = height;
        float v0 = 1f, v1 = 1f - h / allocH;
        Matrix4f m = g.pose().last().pose();
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, target.getColorTextureId());
        RenderSystem.setShaderColor(alpha, alpha, alpha, 1f);
        RenderSystem.enableBlend();
        RenderSystem.enableDepthTest();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE);
        BufferBuilder bb = Tesselator.getInstance().getBuilder();
        bb.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        float x1 = x + GuideCard.TEXT_W, y1 = y + h;
        bb.vertex(m, x, y, 0f).uv(0f, v0).endVertex();
        bb.vertex(m, x, y1, 0f).uv(0f, v1).endVertex();
        bb.vertex(m, x1, y1, 0f).uv(1f, v1).endVertex();
        bb.vertex(m, x1, y, 0f).uv(1f, v0).endVertex();
        BufferUploader.drawWithShader(bb.end());
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        RenderSystem.defaultBlendFunc();
    }

    void dispose() {
        if (doc != null) {
            try {
                REMOVE.invoke((UUID) UUID_OF.invoke(doc));
            } catch (Throwable ignored) {
            }
        }
        doc = card = title = body = hint = null;
        ready = false;
        drawnVersion = -1;
        if (target != null) {
            target.destroyBuffers();
            target = null;
        }
    }
}
