package com.tonywww.slashblade_sendims.client.classicbar;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/** One textured batch per visible row, including its icon and outlined digits. */
final class BarSprites {
    private static final ResourceLocation ATLAS =
            ResourceLocation.fromNamespaceAndPath("slashblade_sendims", "textures/gui/classicbar.png");
    private static final int WHITE = 0xffffffff;
    private static final int TIP = 6;
    private BufferBuilder buffer;
    private Matrix4f pose;
    private int x, y, width;
    private boolean right, reverse;

    void begin(GuiGraphics graphics, int left, int top, int track, boolean rightSide, boolean reverseFill) {
        x = left;
        y = top;
        width = track;
        right = rightSide;
        reverse = reverseFill;
        pose = graphics.pose().last().pose();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, ATLAS);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
    }

    void end() {
        try {
            BufferUploader.drawWithShader(buffer.end());
        } finally {
            pose = null;
            buffer = null;
            RenderSystem.setShader(GameRenderer::getPositionTexShader);
        }
    }

    // The frame faces the XP level. The fill direction is independent of the frame.
    void frame(int v, int tint) {
        int body = width + 4 - TIP;
        if (width == 77) {
            quad(x, y, 0, v, 81, 9, tint, right);
        } else {
            quad(x + (right ? TIP : 0), y, 0, v, body, 9, tint, right);
            quad(x + (right ? 0 : body), y, 81 - TIP, v, TIP, 9, tint, right);
        }
    }

    void segment(int from, int to, int dy, int h, int v, int tint) {
        if (to <= from) return;
        int start = reverse ? width - to : from;
        quad(x + 2 + start, y + 2 + dy, start, v, to - from, h, tint, false);
    }

    void solid(int pixels, int height, int color) {
        segment(0, pixels, 0, height, 18, color);
        segment(0, pixels, 0, height, 28, WHITE);
    }

    void edge(int pixels) {
        int at = reverse ? width - pixels : pixels - 1;
        quad(x + 2 + at, y + 2, 82, 18, 1, 5, WHITE, false);
    }

    void icon(int left, int index) {
        quad(left, y, 9 * index, 36, 9, 9, WHITE, false);
    }

    // The three normal digits of a full air supply occupy 16 px. A fourth digit
    // uses the condensed face to stay inside the gap next to Umapyoi's mood badge.
    void number(int anchor, int value, int maximum, int color) {
        if (right) {
            int suffix = -1;
            if (value >= 10_000) {
                suffix = 11; // k, M, B
                value /= 1000;
                while (value >= 1000) {
                    value /= 1000;
                    suffix++;
                }
            }
            int length = digits(value) + (suffix >= 0 ? 1 : 0);
            boolean compact = length > 3;
            int step = compact ? 4 : 5;
            int end = anchor + length * step - (compact ? 1 : 0);
            if (suffix >= 0) {
                end -= step;
                glyph(end, suffix, color, compact);
            }
            integer(end, value, color, compact);
        } else {
            if (maximum > value && anchor >= 5 * (digits(maximum) + 1 + digits(value)) + 2) {
                anchor = integer(anchor, maximum, 0xffa2b5c8, false) - 5;
                glyph(anchor, 10, 0xffa2b5c8, false);
            }
            integer(anchor, value, color, false);
        }
    }

    private static int digits(int value) {
        int digits = 1;
        while (value >= 10) {
            digits++;
            value /= 10;
        }
        return digits;
    }

    private int integer(int end, int value, int color, boolean compact) {
        do {
            end -= compact ? 4 : 5;
            glyph(end, value % 10, color, compact);
            value /= 10;
        } while (value > 0);
        return end;
    }

    private void glyph(int left, int index, int color, boolean compact) {
        if (compact) quad(left, y + 1, 82 + index % 8 * 5, index / 8 * 7, 5, 7, color, false);
        else quad(left, y, index * 6, 46, 6, 9, color, false);
    }

    private void quad(int left, int top, int u, int v, int w, int h, int color, boolean flipX) {
        float u0 = (u + (flipX ? w : 0)) / 128f, u1 = (u + (flipX ? 0 : w)) / 128f;
        float v0 = v / 64f, v1 = (v + h) / 64f;
        buffer.vertex(pose, left, top, 0).uv(u0, v0).color(color).endVertex();
        buffer.vertex(pose, left, top + h, 0).uv(u0, v1).color(color).endVertex();
        buffer.vertex(pose, left + w, top + h, 0).uv(u1, v1).color(color).endVertex();
        buffer.vertex(pose, left + w, top, 0).uv(u1, v0).color(color).endVertex();
    }
}
