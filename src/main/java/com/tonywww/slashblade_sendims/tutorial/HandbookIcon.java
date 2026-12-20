package com.tonywww.slashblade_sendims.tutorial;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import org.joml.Matrix4f;

import java.util.Arrays;

/** Native 24-unit line icons. Stroke geometry is built once, independent of GUI scale and fonts. */
public enum HandbookIcon {
    BOOK(path(2,4, 6,4, 9,5, 12,6, 15,5, 18,4, 22,4, 22,19, 17,19, 12,21, 7,19, 2,19, 2,4),
            path(12,6, 12,21), path(5,8, 9,9), path(5,12, 9,13)),
    SEED(path(6,21, 18,21), path(12,21, 12,13, 7,12, 4,9, 3,5, 7,5, 10,7, 12,13, 13,8, 16,4, 22,3, 21,8, 18,12, 12,13)),
    BOX(path(2,7, 12,2, 22,7, 22,17, 12,22, 2,17, 2,7, 12,12, 22,7),
            path(12,12, 12,22), path(7,4.5f, 17,9.5f, 17,13)),
    BLADES(path(4,3, 8,3, 21,17, 17,21, 4,7, 4,3), path(14,21, 21,14),
            path(4,21, 10,15), path(3,14, 10,21), path(15,8, 20,3, 20,8, 17,11)),
    COMPASS(path(12,2, 17,3, 21,7, 22,12, 21,17, 17,21, 12,22, 7,21, 3,17, 2,12, 3,7, 7,3, 12,2),
            path(16.5f,7.5f, 14,14, 7.5f,16.5f, 10,10, 16.5f,7.5f)),
    ROCKET(path(8,10, 12,5, 16,3, 22,2, 21,8, 19,12, 14,16, 8,10, 3,11, 7,6, 11,6),
            path(14,16, 13,21, 18,17, 18,13), path(7,15, 3,20, 8,17), path(15,7, 17,7, 17,9, 15,9, 15,7)),
    HAND(path(11,12, 11,4, 10,2, 8,2, 7,4, 7,14, 5,12, 3,12, 2,15, 8,22, 18,22, 20,16, 20,11,
            18,9, 16,10, 15,8, 13,8, 11,10), path(14,4, 20,4), path(17,1, 17,7)),
    LOCK(path(5,10, 19,10, 19,21, 5,21, 5,10), path(8,10, 8,6, 9,4, 12,3, 15,4, 16,6, 16,10), path(12,14, 12,17)),
    CHECK(path(4,12, 9,17, 20,6)),
    CLOSE(path(5,5, 19,19), path(5,19, 19,5)),
    PLAY(),
    WAIT(path(12,2, 17,3, 21,7, 22,12, 21,17, 17,21, 12,22, 7,21, 3,17, 2,12, 3,7, 7,3, 12,2),
            path(12,6, 12,12, 16,14)),
    LEFT(path(20,12, 4,12), path(10,6, 4,12, 10,18)),
    RIGHT(path(4,12, 20,12), path(14,6, 20,12, 14,18)),
    STRIPES(path(3,11, 10,2), path(4,20, 17,3), path(13,21, 21,11));

    private final float[] vertices;

    private static float[] path(float... xy) { return xy; }

    HandbookIcon(float[]... lines) {
        if (lines.length == 0) {
            vertices = path(5,2, 5,22, 21,12, 21,12);
            return;
        }
        vertices = new float[Arrays.stream(lines).mapToInt(l -> l.length / 2 - 1).sum() * 8];
        int i = 0;
        for (float[] line : lines) {
            for (int k = 2; k < line.length; k += 2) {
                float x = line[k - 2], y = line[k - 1], u = line[k], v = line[k + 1];
                float inv = (float)(1 / Math.hypot(u - x, v - y));
                float dx = (u - x) * inv, dy = (v - y) * inv;
                x -= dx * .8f; y -= dy * .8f; u += dx * .8f; v += dy * .8f;
                vertices[i++] = x + dy; vertices[i++] = y - dx;
                vertices[i++] = x - dy; vertices[i++] = y + dx;
                vertices[i++] = u - dy; vertices[i++] = v + dx;
                vertices[i++] = u + dy; vertices[i++] = v - dx;
            }
        }
    }

    public void draw(GuiGraphics g, float x, float y, float size, int color) {
        Matrix4f m = g.pose().last().pose();
        VertexConsumer out = g.bufferSource().getBuffer(RenderType.gui());
        for (int i = 0; i < vertices.length; i += 2)
            out.vertex(m, x + vertices[i] * size / 24, y + vertices[i + 1] * size / 24, 0).color(color).endVertex();
    }

    static void dot(GuiGraphics g, int x, int y) {
        g.fill(x - 2, y - 3, x + 2, y + 3, 0xfffafafa);
        g.fill(x - 3, y - 2, x + 3, y + 2, 0xfffafafa);
        g.fill(x - 1, y - 2, x + 1, y + 2, 0xfff3373c);
        g.fill(x - 2, y - 1, x + 2, y + 1, 0xfff3373c);
    }
}
