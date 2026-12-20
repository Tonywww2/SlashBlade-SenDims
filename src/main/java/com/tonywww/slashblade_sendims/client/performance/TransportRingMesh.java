package com.tonywww.slashblade_sendims.client.performance;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;

import java.util.Arrays;

/**
 * SGJourney's segments use white entitySolid vertices with no overlay. Capture the
 * positions, UV and normals after the local rotations, never the camera pose,
 * current elevation, lightmap or the active buffer. One mesh per ring model.
 */
public final class TransportRingMesh implements VertexConsumer {
    private static final int STRIDE = 8;
    private float[] data = new float[1024];
    private int size;
    private boolean valid = true;

    @Override
    public VertexConsumer vertex(double x, double y, double z) {
        if (size + STRIDE > data.length) data = Arrays.copyOf(data, data.length * 2);
        data[size] = (float)x;
        data[size + 1] = (float)y;
        data[size + 2] = (float)z;
        return this;
    }

    @Override
    public VertexConsumer color(int red, int green, int blue, int alpha) {
        valid &= red == 255 && green == 255 && blue == 255 && alpha == 255;
        return this;
    }

    @Override
    public VertexConsumer uv(float u, float v) {
        data[size + 3] = u;
        data[size + 4] = v;
        return this;
    }

    @Override
    public VertexConsumer overlayCoords(int u, int v) {
        valid &= (u | (v << 16)) == OverlayTexture.NO_OVERLAY;
        return this;
    }

    @Override
    public VertexConsumer uv2(int u, int v) {
        valid &= u == 0 && v == 0;
        return this;
    }

    @Override
    public VertexConsumer normal(float x, float y, float z) {
        data[size + 5] = x;
        data[size + 6] = y;
        data[size + 7] = z;
        return this;
    }

    @Override public void endVertex() { size += STRIDE; }
    @Override public void defaultColor(int r, int g, int b, int a) { valid = false; }
    @Override public void unsetDefaultColor() { valid = false; }

    public boolean ready() {
        return valid && size > 0 && size % (4 * STRIDE) == 0;
    }

    public void draw(PoseStack.Pose pose, VertexConsumer out, int light) {
        for (int i = 0; i < size; i += STRIDE) {
            out.vertex(pose.pose(), data[i], data[i+1], data[i+2])
                    .color(255, 255, 255, 255).uv(data[i+3], data[i+4])
                    .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                    .normal(pose.normal(), data[i+5], data[i+6], data[i+7]).endVertex();
        }
    }
}
