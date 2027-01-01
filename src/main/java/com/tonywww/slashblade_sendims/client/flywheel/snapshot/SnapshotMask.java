package com.tonywww.slashblade_sendims.client.flywheel.snapshot;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Suppress only the submitted streams. Monitor changing poses and textures even if a mod animates
 * without sending a block update. All other layers (text, glint, custom shaders) pass straight through.
 */
final class SnapshotMask implements MultiBufferSource {
    private final Matrix4f base = new Matrix4f();
    private final Vector3f tmp = new Vector3f();
    private MultiBufferSource downstream;
    private Check[] checks = new Check[0];
    private int used;

    SnapshotMask bind(MultiBufferSource source, SnapshotVisual.Part[] parts, PoseStack.Pose pose) {
        if (downstream != null) return new SnapshotMask().bind(source, parts, pose);
        downstream = source;
        base.set(pose.pose());
        if (parts.length > checks.length) checks = java.util.Arrays.copyOf(checks, parts.length);
        used = parts.length;
        for (int i = 0; i < used; i++) {
            if (checks[i] == null) checks[i] = new Check();
            checks[i].mesh = parts[i].mesh();
            checks[i].index = 0;
            checks[i].changed = false;
        }
        return this;
    }

    @Override public VertexConsumer getBuffer(RenderType type) {
        for (int i = 0; i < used; i++) if (checks[i].mesh.layer == type) return checks[i];
        return downstream.getBuffer(type);
    }

    boolean complete() {
        boolean matches = true;
        for (int i = 0; i < used; i++) {
            var check = checks[i];
            matches &= !check.changed && check.index == check.mesh.vertexCount();
            check.mesh = null;
        }
        downstream = null;
        return matches;
    }

    private final class Check implements VertexConsumer {
        SnapshotMesh mesh;
        int index;
        boolean changed;

        @Override public VertexConsumer vertex(double x, double y, double z) {
            if (!changed && (index & 3) == 0)
                changed = !mesh.positionMatches(index, base, tmp, (float) x, (float) y, (float) z);
            return this;
        }

        @Override public VertexConsumer uv(float u, float v) {
            if (!changed && (index & 3) == 0) changed = !mesh.uvMatches(index, u, v);
            return this;
        }

        @Override public VertexConsumer color(int r, int g, int b, int a) {
            if (!changed && (index & 3) == 0) changed = !mesh.colorMatches(index, r << 24 | g << 16 | b << 8 | a);
            return this;
        }

        @Override public void endVertex() { index++; }
        @Override public VertexConsumer overlayCoords(int u, int v) { return this; }
        @Override public VertexConsumer uv2(int u, int v) { return this; }
        @Override public VertexConsumer normal(float x, float y, float z) { return this; }
        @Override public void defaultColor(int r, int g, int b, int a) {}
        @Override public void unsetDefaultColor() {}
    }
}
