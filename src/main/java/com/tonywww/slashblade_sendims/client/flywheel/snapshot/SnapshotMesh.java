package com.tonywww.slashblade_sendims.client.flywheel.snapshot;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.engine_room.flywheel.api.model.Mesh;
import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.api.vertex.MutableVertexList;
import dev.engine_room.flywheel.lib.model.ModelUtil;
import dev.engine_room.flywheel.lib.model.QuadMesh;
import dev.engine_room.flywheel.lib.model.SingleMeshModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Vector3f;
import org.joml.Vector4fc;

import java.util.Arrays;
import java.util.List;

/** Block-local vertex data. Camera translations, packed world light and damage are not part of the mesh key. */
final class SnapshotMesh implements QuadMesh {
    private static final int STRIDE = 10;
    private static final int GRID = 4096;
    final RenderType layer;
    private final int[] data;
    private final int hash;
    private Vector4fc sphere;

    private SnapshotMesh(RenderType layer, int[] data) {
        this.layer = layer;
        this.data = data;
        this.hash = 31 * System.identityHashCode(layer) + Arrays.hashCode(data);
    }

    Model bake() {
        List<Mesh> meshes = List.of(this);
        sphere = ModelUtil.computeBoundingSphere(meshes);
        return new SingleMeshModel(this, SnapshotMaterials.lookup(layer));
    }

    @Override public boolean equals(Object o) {
        return this == o || o instanceof SnapshotMesh m && hash == m.hash && layer == m.layer && Arrays.equals(data, m.data);
    }

    boolean positionMatches(int index, org.joml.Matrix4f base, Vector3f tmp, float x, float y, float z) {
        int at = index * STRIDE;
        if (at >= data.length) return false;
        base.transformPosition(data[at] / (float) GRID, data[at + 1] / (float) GRID, data[at + 2] / (float) GRID, tmp);
        return tmp.distanceSquared(x, y, z) < 0.00000025F;
    }

    boolean uvMatches(int index, float u, float v) {
        int at = index * STRIDE;
        return at < data.length && data[at + 3] == Float.floatToIntBits(u) && data[at + 4] == Float.floatToIntBits(v);
    }

    boolean colorMatches(int index, int rgba) {
        int at = index * STRIDE;
        return at < data.length && data[at + 8] == rgba;
    }

    @Override public int hashCode() { return hash; }
    @Override public int vertexCount() { return data.length / STRIDE; }
    @Override public Vector4fc boundingSphere() { return sphere; }

    @Override
    public void write(MutableVertexList out) {
        for (int at = 0, i = 0; at < data.length; at += STRIDE, i++) {
            out.x(i, data[at] / (float) GRID);
            out.y(i, data[at + 1] / (float) GRID);
            out.z(i, data[at + 2] / (float) GRID);
            out.u(i, Float.intBitsToFloat(data[at + 3]));
            out.v(i, Float.intBitsToFloat(data[at + 4]));
            out.normalX(i, data[at + 5] / 127F);
            out.normalY(i, data[at + 6] / 127F);
            out.normalZ(i, data[at + 7] / 127F);
            int rgba = data[at + 8];
            out.r(i, (rgba >>> 24) / 255F);
            out.g(i, (rgba >>> 16 & 255) / 255F);
            out.b(i, (rgba >>> 8 & 255) / 255F);
            out.a(i, (rgba & 255) / 255F);
            out.light(i, data[at + 9]);
            out.overlay(i, OverlayTexture.NO_OVERLAY);
        }
    }

    static final class Writer implements VertexConsumer {
        private final SnapshotCapture capture;
        private final Vector3f tmp = new Vector3f();
        private int[] data = new int[STRIDE * 64];
        private int size, flags, defaultColor;
        private boolean invalid, fixed;

        Writer(SnapshotCapture capture) { this.capture = capture; }

        SnapshotMesh finish(RenderType layer) {
            if (invalid || flags != 0 || size == 0 || size % (4 * STRIDE) != 0) return null;
            return new SnapshotMesh(layer, Arrays.copyOf(data, size));
        }

        @Override public VertexConsumer vertex(double x, double y, double z) {
            if (invalid) return this;
            capture.inverse.transformPosition((float) x, (float) y, (float) z, tmp);
            if (!tmp.isFinite() || tmp.lengthSquared() > 256 * 256) invalid = true;
            data[size] = Math.round(tmp.x * GRID);
            data[size + 1] = Math.round(tmp.y * GRID);
            data[size + 2] = Math.round(tmp.z * GRID);
            flags |= 1;
            return this;
        }

        @Override public VertexConsumer uv(float u, float v) {
            if (!invalid) {
                data[size + 3] = Float.floatToIntBits(u);
                data[size + 4] = Float.floatToIntBits(v);
                flags |= 2;
            }
            return this;
        }

        @Override public VertexConsumer normal(float x, float y, float z) {
            if (!invalid) {
                capture.normals.transform(x, y, z, tmp);
                if (!tmp.isFinite()) invalid = true;
                data[size + 5] = Math.round(tmp.x * 127);
                data[size + 6] = Math.round(tmp.y * 127);
                data[size + 7] = Math.round(tmp.z * 127);
                flags |= 4;
            }
            return this;
        }

        @Override public VertexConsumer color(int r, int g, int b, int a) {
            if (!invalid) {
                data[size + 8] = r << 24 | g << 16 | b << 8 | a;
                flags |= 8;
            }
            return this;
        }

        @Override public VertexConsumer uv2(int u, int v) {
            if (!invalid) {
                int packed = u & 65535 | v << 16;
                if (packed != capture.light && packed != LightTexture.FULL_BRIGHT) invalid = true;
                data[size + 9] = packed == capture.light ? 0 : LightTexture.FULL_BRIGHT;
                flags |= 16;
            }
            return this;
        }

        @Override public VertexConsumer overlayCoords(int u, int v) {
            if ((u & 65535 | v << 16) != OverlayTexture.NO_OVERLAY) invalid = true;
            return this;
        }

        @Override public void endVertex() {
            if (invalid) return;
            if (fixed && (flags & 8) == 0) {
                data[size + 8] = defaultColor;
                flags |= 8;
            }
            if (flags != 31 || !capture.acceptVertex()) invalid = true;
            size += STRIDE;
            if (!invalid && size == data.length) data = Arrays.copyOf(data, size * 2);
            flags = 0;
        }

        @Override public void defaultColor(int r, int g, int b, int a) {
            fixed = true;
            defaultColor = r << 24 | g << 16 | b << 8 | a;
        }
        @Override public void unsetDefaultColor() { fixed = false; }
    }
}
