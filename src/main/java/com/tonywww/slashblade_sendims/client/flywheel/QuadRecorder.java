package com.tonywww.slashblade_sendims.client.flywheel;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.engine_room.flywheel.api.material.Material;
import dev.engine_room.flywheel.api.model.Mesh;
import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.api.vertex.MutableVertexList;
import dev.engine_room.flywheel.lib.model.ModelUtil;
import dev.engine_room.flywheel.lib.model.QuadMesh;
import dev.engine_room.flywheel.lib.model.SingleMeshModel;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Vector4fc;

import java.util.Arrays;
import java.util.List;

/** Records quads once and hands them to Flywheel as a white mesh. Colour, overlay and light come from the instance. */
public final class QuadRecorder implements VertexConsumer {
    private static final int STRIDE = 8;
    private float[] data = new float[STRIDE * 512];
    private int size;

    @Override
    public VertexConsumer vertex(double x, double y, double z) {
        if (size + STRIDE > data.length) data = Arrays.copyOf(data, data.length * 2);
        data[size] = (float) x;
        data[size + 1] = (float) y;
        data[size + 2] = (float) z;
        return this;
    }

    @Override
    public VertexConsumer uv(float u, float v) {
        data[size + 3] = u;
        data[size + 4] = v;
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
    @Override public VertexConsumer color(int red, int green, int blue, int alpha) { return this; }
    @Override public VertexConsumer overlayCoords(int u, int v) { return this; }
    @Override public VertexConsumer uv2(int u, int v) { return this; }
    @Override public void defaultColor(int red, int green, int blue, int alpha) {}
    @Override public void unsetDefaultColor() {}

    /** One flat quad: a shared normal, then x, y, z, u, v for each corner in counter-clockwise order. */
    public void quad(PoseStack.Pose pose, float nx, float ny, float nz, float... corners) {
        for (int i = 0; i < 20; i += 5) {
            vertex(pose.pose(), corners[i], corners[i + 1], corners[i + 2]).uv(corners[i + 3], corners[i + 4])
                    .normal(pose.normal(), nx, ny, nz).endVertex();
        }
    }

    public Mesh build() {
        return new RecordedMesh(Arrays.copyOf(data, size));
    }

    public Model model(Material material) {
        return new SingleMeshModel(build(), material);
    }

    private static final class RecordedMesh implements QuadMesh {
        private final float[] data;
        private final Vector4fc sphere;

        private RecordedMesh(float[] data) {
            this.data = data;
            List<Mesh> self = List.of(this);
            sphere = ModelUtil.computeBoundingSphere(self);
        }

        @Override
        public int vertexCount() {
            return data.length / STRIDE;
        }

        @Override
        public void write(MutableVertexList out) {
            for (int i = 0, at = 0; at < data.length; i++, at += STRIDE) {
                out.x(i, data[at]);
                out.y(i, data[at + 1]);
                out.z(i, data[at + 2]);
                out.r(i, 1);
                out.g(i, 1);
                out.b(i, 1);
                out.a(i, 1);
                out.u(i, data[at + 3]);
                out.v(i, data[at + 4]);
                out.overlay(i, OverlayTexture.NO_OVERLAY);
                out.light(i, 0);
                out.normalX(i, data[at + 5]);
                out.normalY(i, data[at + 6]);
                out.normalZ(i, data[at + 7]);
            }
        }

        @Override
        public Vector4fc boundingSphere() {
            return sphere;
        }
    }
}
