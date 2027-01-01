package com.tonywww.slashblade_sendims.client.flywheel.ae2;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tonywww.slashblade_sendims.client.flywheel.QuadRecorder;
import dev.engine_room.flywheel.api.material.Material;
import dev.engine_room.flywheel.api.model.Mesh;
import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.api.vertex.MutableVertexList;
import dev.engine_room.flywheel.lib.model.QuadMesh;
import dev.engine_room.flywheel.lib.model.SingleMeshModel;
import org.joml.Vector4fc;

import java.util.Arrays;

/** Keep Forge's baked light and per-vertex AO in addition to QuadRecorder's geometry. */
final class AeMesh implements VertexConsumer {
    private final QuadRecorder geometry = new QuadRecorder();
    private int[] data = new int[256];
    private int size;
    private int color = -1;
    private int light;

    @Override public VertexConsumer vertex(double x, double y, double z) { geometry.vertex(x, y, z); return this; }
    @Override public VertexConsumer uv(float u, float v) { geometry.uv(u, v); return this; }
    @Override public VertexConsumer normal(float x, float y, float z) { geometry.normal(x, y, z); return this; }
    @Override public VertexConsumer overlayCoords(int u, int v) { return this; }
    @Override public VertexConsumer uv2(int u, int v) { light = u | v << 16; return this; }
    @Override public VertexConsumer color(int r, int g, int b, int a) {
        color = r | g << 8 | b << 16 | a << 24;
        return this;
    }
    @Override public void defaultColor(int r, int g, int b, int a) { color(r, g, b, a); }
    @Override public void unsetDefaultColor() { color = -1; }

    @Override
    public void endVertex() {
        geometry.endVertex();
        if (size == data.length) data = Arrays.copyOf(data, size * 2);
        data[size++] = color;
        data[size++] = light;
    }

    Model finish(Material material) {
        if (size == 0 || size % 8 != 0) return null;
        return new SingleMeshModel(new LitMesh(geometry.build(), Arrays.copyOf(data, size)), material);
    }

    private record LitMesh(Mesh mesh, int[] data) implements QuadMesh {
        @Override public int vertexCount() { return mesh.vertexCount(); }
        @Override public Vector4fc boundingSphere() { return mesh.boundingSphere(); }

        @Override
        public void write(MutableVertexList out) {
            mesh.write(out);
            for (int i = 0; i < vertexCount(); i++) {
                int rgba = data[i * 2];
                out.r(i, (rgba & 255) / 255F);
                out.g(i, (rgba >>> 8 & 255) / 255F);
                out.b(i, (rgba >>> 16 & 255) / 255F);
                out.a(i, (rgba >>> 24) / 255F);
                out.light(i, data[i * 2 + 1]);
            }
        }
    }
}
