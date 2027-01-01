package com.tonywww.slashblade_sendims.client.flywheel.snapshot;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexMultiConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.IdentityHashMap;
import java.util.Map;

/** Observe the real, already culled draw on the render thread. Never invoke a renderer a second time. */
public final class SnapshotCapture implements MultiBufferSource {
    private final MultiBufferSource downstream;
    private final Map<RenderType, SnapshotMesh.Writer> writers = new IdentityHashMap<>();
    private int remaining;
    private boolean passthrough;
    private boolean rejected;

    /** A custom renderer can draw outside this buffer source. Never suppress any of its parent draw. */
    public void item(net.minecraft.world.item.ItemStack stack, net.minecraft.client.resources.model.BakedModel model) {
        if (!SnapshotVisuals.hasItemModels() || model.isCustomRenderer() || stack.hasFoil() || !com.tonywww.slashblade_sendims.client.flywheel.DisplayedItem.supports(stack)) {
            rejected = true;
        }
    }
    final Matrix4f inverse;
    final Matrix3f normals;
    final int light;

    SnapshotCapture(MultiBufferSource downstream, PoseStack.Pose base, int light, int maxVertices) {
        this.downstream = downstream;
        this.light = light;
        remaining = maxVertices;
        inverse = new Matrix4f(base.pose()).invert();
        normals = new Matrix3f(base.normal()).invert();
    }

    boolean acceptVertex() { return --remaining >= 0; }

    @Override public VertexConsumer getBuffer(RenderType type) {
        var original = downstream.getBuffer(type);
        if (rejected || remaining < 0 || writers.size() >= 12 && !writers.containsKey(type)) {
            passthrough = true;
            return original;
        }
        var writer = writers.get(type);
        if (writer == null) {
            if (SnapshotMaterials.lookup(type) == null) {
                passthrough = true;
                return original;
            }
            writers.put(type, writer = new SnapshotMesh.Writer(this));
        }
        return VertexMultiConsumer.create(original, writer);
    }

    Sample finish() {
        Map<RenderType, SnapshotMesh> meshes = new IdentityHashMap<>();
        if (rejected || remaining < 0) return new Sample(meshes, false);
        for (var entry : writers.entrySet()) {
            var mesh = entry.getValue().finish(entry.getKey());
            if (mesh == null) passthrough = true;
            else meshes.put(entry.getKey(), mesh);
        }
        return new Sample(meshes, !passthrough);
    }

    record Sample(Map<RenderType, SnapshotMesh> layers, boolean complete) {
        /** Only layers identical in every sample survive. IdentityHashMap compares values by identity too. */
        Sample intersect(Sample previous) {
            int count = layers.size();
            layers.entrySet().removeIf(e -> !e.getValue().equals(previous.layers.get(e.getKey())));
            return new Sample(layers, complete && previous.complete && count == layers.size()
                    && count == previous.layers.size());
        }
    }
}
