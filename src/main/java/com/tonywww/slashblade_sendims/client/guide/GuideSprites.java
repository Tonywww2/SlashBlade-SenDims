package com.tonywww.slashblade_sendims.client.guide;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.ModList;
import org.joml.Matrix4f;

/**
 * Tetra 风格的贴图元素。贴图直接引用 Tetra 自己的 GUI 资源（不复制进本模组），
 * 资源包改了 Tetra 的界面，引导也跟着变。没装 Tetra 时由调用方改用纯色绘制。
 * 每种贴图一批四边形、一次提交。
 */
final class GuideSprites {
    private GuideSprites() {
    }

    static final ResourceLocation WORKBENCH = new ResourceLocation("tetra", "textures/gui/workbench.png");
    static final ResourceLocation TOASTS = new ResourceLocation("tetra", "textures/gui/toasts.png");
    private static final float TEX = 256f;

    /** 选中括角：workbench.png (80,16) 16×16，四角各 5×5，白线带深色描边。 */
    private static final int BR_U = 80, BR_V = 16, BR = 5, BR_FAR = 11;
    /**
     * 提示面板：取 toasts.png (0,0) 160×32 的左 62 列、中间顶部凸台 16 列、右 62 列拼成 140 宽，
     * 在 1080p、界面缩放 3 时也能放进 Tetra 加工台左边的空白。上 10 行、下 10 行原样，中间拉伸第 12 行。
     */
    static final int PANEL_W = 140, PANEL_TOP = 10, PANEL_BOTTOM = 10;
    private static final int[][] PANEL_COLS = {{0, 62}, {72, 88}, {98, 160}};

    private static Boolean tetra;
    private static BufferBuilder bb;

    static boolean available() {
        if (tetra == null) tetra = ModList.get().isLoaded("tetra");
        return tetra;
    }

    static void begin(ResourceLocation texture, boolean additive) {
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, texture);
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        RenderSystem.enableBlend();
        RenderSystem.enableDepthTest();
        if (additive) RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE);
        else RenderSystem.defaultBlendFunc();
        bb = Tesselator.getInstance().getBuilder();
        bb.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
    }

    static void end() {
        BufferUploader.drawWithShader(bb.end());
        bb = null;
        RenderSystem.defaultBlendFunc();
    }

    /** u/v 是贴图像素坐标；rgb 乘以 a 写进顶点色（加色混合时 a 直接充当亮度）。 */
    static void quad(Matrix4f m, float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1, float r, float g, float b, float a) {
        u0 /= TEX;
        u1 /= TEX;
        v0 /= TEX;
        v1 /= TEX;
        bb.vertex(m, x0, y0, 0f).uv(u0, v0).color(r, g, b, a).endVertex();
        bb.vertex(m, x0, y1, 0f).uv(u0, v1).color(r, g, b, a).endVertex();
        bb.vertex(m, x1, y1, 0f).uv(u1, v1).color(r, g, b, a).endVertex();
        bb.vertex(m, x1, y0, 0f).uv(u1, v0).color(r, g, b, a).endVertex();
    }

    /** 在矩形四角放 Tetra 的括角，向外偏移 out 像素。四角各 5×5，宽高任意（调用方保证不小于 6，否则角会重叠）。 */
    static void brackets(Matrix4f m, float x, float y, float w, float h, float out, int rgb, float a) {
        float x0 = x - out, y0 = y - out, x1 = x + w + out - BR, y1 = y + h + out - BR;
        float r = (rgb >> 16 & 0xFF) / 255f, g = (rgb >> 8 & 0xFF) / 255f, b = (rgb & 0xFF) / 255f;
        quad(m, x0, y0, x0 + BR, y0 + BR, BR_U, BR_V, BR_U + BR, BR_V + BR, r, g, b, a);
        quad(m, x1, y0, x1 + BR, y0 + BR, BR_U + BR_FAR, BR_V, BR_U + BR_FAR + BR, BR_V + BR, r, g, b, a);
        quad(m, x0, y1, x0 + BR, y1 + BR, BR_U, BR_V + BR_FAR, BR_U + BR, BR_V + BR_FAR + BR, r, g, b, a);
        quad(m, x1, y1, x1 + BR, y1 + BR, BR_U + BR_FAR, BR_V + BR_FAR, BR_U + BR_FAR + BR, BR_V + BR_FAR + BR, r, g, b, a);
    }

    /** Tetra 提示面板，宽 140、高度拉伸中段。 */
    static void panel(Matrix4f m, float x, float y, float h, float a) {
        float mid0 = y + PANEL_TOP, mid1 = y + h - PANEL_BOTTOM;
        float px = x;
        for (int[] col : PANEL_COLS) {
            float w = col[1] - col[0];
            quad(m, px, y, px + w, mid0, col[0], 0, col[1], PANEL_TOP, 1f, 1f, 1f, a);
            if (mid1 > mid0) quad(m, px, mid0, px + w, mid1, col[0], 12, col[1], 13, 1f, 1f, 1f, a);
            quad(m, px, mid1, px + w, y + h, col[0], 32 - PANEL_BOTTOM, col[1], 32, 1f, 1f, 1f, a);
            px += w;
        }
    }
}
