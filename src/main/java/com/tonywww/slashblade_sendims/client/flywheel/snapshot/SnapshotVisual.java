package com.tonywww.slashblade_sendims.client.flywheel.snapshot;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.performance.IrisShadowPass;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.api.visual.DynamicVisual;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.visual.AbstractBlockEntityVisual;
import dev.engine_room.flywheel.lib.visual.SimpleDynamicVisual;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Consumer;

/** The renderer thread publishes immutable samples. Only Flywheel's frame plan writes the instances. */
final class SnapshotVisual extends AbstractBlockEntityVisual<BlockEntity> implements SimpleDynamicVisual {
    record Part(SnapshotMesh mesh, Model model) {}
    private record Batch(Part[] parts, boolean entire, BlockState state, long expires, int distance, int light, int revision) {}

    private final SnapshotRules.Rule rule;
    private volatile int revision;
    private volatile Batch pending, drawing;
    private volatile boolean relight;
    private TransformedInstance[] slots = new TransformedInstance[0];
    private int light;

    // The following state is render-thread-only.
    private SnapshotMask mask;
    private SnapshotCapture.Sample sample;
    // Keep only canonical keys from the bounded pool between rechecks, never a private vertex copy.
    private SnapshotCapture.Sample proof;
    private int samples, failures, sampledRevision;
    private long next;
    private BlockState sampledState;

    SnapshotVisual(VisualizationContext context, BlockEntity be, float tick, SnapshotRules.Rule rule) {
        super(context, be, tick);
        this.rule = rule;
        SnapshotVisuals.LIVE.put(be, this);
    }

    @Override public void update(float tick) { dirty(); }
    @Override public void updateLight(float tick) { relight = true; }
    void dirty() { revision++; }

    @Override public void beginFrame(DynamicVisual.Context frame) {
        var batch = pending;
        if (batch != null && (batch.revision != revision || batch.state != blockEntity.getBlockState()
                || blockEntity.isRemoved() || level.getGameTime() >= batch.expires || !rule.idle(blockEntity))) {
            batch = pending = null;
        }
        if (batch != null && !pos.closerToCenterThan(frame.camera().getPosition(), batch.distance)) batch = null;
        if (batch != drawing) {
            int size = batch == null ? 0 : batch.parts.length;
            if (size > slots.length) slots = java.util.Arrays.copyOf(slots, size);
            for (int i = 0; i < slots.length; i++) {
                var slot = slots[i];
                if (i >= size) {
                    if (slot != null) slot.setVisible(false);
                    continue;
                }
                var provider = instancerProvider().instancer(InstanceTypes.TRANSFORMED, batch.parts[i].model);
                if (slot == null) slot = slots[i] = provider.createInstance();
                else {
                    provider.stealInstance(slot);
                    slot.setVisible(true);
                }
                slot.setIdentityTransform().translate(visualPos.getX(), visualPos.getY(), visualPos.getZ());
                slot.light(batch.light);
                slot.overlay(OverlayTexture.NO_OVERLAY);
                slot.setChanged();
            }
            if (batch != null) light = batch.light;
            drawing = batch;
        }
        if (batch != null && relight) {
            relight = false;
            int current = computePackedLight();
            if (current == light) return;
            light = current;
            for (int i = 0; i < batch.parts.length; ++i) slots[i].light(light).setChanged();
        }
    }

    boolean submitted() { return drawing != null; }

    boolean drawsAll(BlockEntityRenderer<?> renderer) {
        var batch = drawing;
        return batch != null && batch.entire && rule.renderer().equals(renderer.getClass().getName());
    }

    // Returning null means the entire draw was submitted. Otherwise the caller must use the returned source.
    MultiBufferSource begin(BlockEntityRenderer<?> renderer, PoseStack stack, MultiBufferSource source, int packed) {
        if (!rule.renderer().equals(renderer.getClass().getName())) return source;
        var batch = drawing;
        if (batch != null) {
            if (batch.entire) return null;
            if (mask == null) mask = new SnapshotMask();
            return mask.bind(source, batch.parts, stack.last());
        }
        if (IrisShadowPass.isActive() || pending != null) return source;
        long tick = level.getGameTime();
        var state = blockEntity.getBlockState();
        if (sampledState != state || sampledRevision != revision) {
            sampledState = state;
            sampledRevision = revision;
            reset();
            failures = 0;
            proof = null;
            next = tick;
        }
        if (tick < next || !rule.idle(blockEntity) || !SnapshotVisuals.canSample()) return source;
        return new SnapshotCapture(source, stack.last(), packed, rule.vertexLimit());
    }

    void finish(SnapshotCapture capture, int distance) {
        var now = capture.finish();
        if (sample != null) now = now.intersect(sample);
        long tick = level.getGameTime();
        if (now.layers().isEmpty()) {
            backOff(tick);
            return;
        }
        // A periodic check on a proven layer needs only one successful, identical observation.
        boolean same = proof != null && proof.complete() == now.complete()
                && proof.layers().size() == now.layers().size();
        if (same) for (var mesh : now.layers().values()) {
            if (!mesh.equals(proof.layers().get(mesh.layer))) {
                same = false;
                break;
            }
        }
        if (!same && ++samples < rule.probes()) {
            proof = null;
            sample = now;
            next = tick + samples;
            return;
        }
        var pool = SnapshotPool.current();
        Part[] parts = new Part[now.layers().size()];
        int n = 0;
        for (var entry : now.layers().entrySet()) {
            var mesh = entry.getValue();
            var model = pool.intern(mesh);
            if (model == null) {
                backOff(tick);
                return;
            }
            entry.setValue(model.key());
            parts[n++] = new Part(model.key(), model.model());
        }
        proof = now;
        int duration = rule.interval();
        next = tick + duration - Math.floorMod(pos.hashCode(), Math.max(1, duration / 4));
        pending = new Batch(parts, now.complete() && rule.whole(), sampledState, next, distance,
                capture.light, sampledRevision);
        failures = 0;
        reset();
    }

    private void backOff(long tick) {
        proof = null;
        failures = Math.min(5, failures + 1);
        next = tick + (5L << failures) + Math.floorMod(pos.hashCode(), 7);
        reset();
    }

    private void reset() {
        sample = null;
        samples = 0;
    }

    @Override public void collectCrumblingInstances(Consumer<Instance> consumer) {
        var batch = drawing;
        if (batch != null) for (int i = 0; i < batch.parts.length; i++) consumer.accept(slots[i]);
    }

    @Override protected void _delete() {
        SnapshotVisuals.LIVE.remove(blockEntity, this);
        for (var slot : slots) if (slot != null) slot.delete();
        pending = drawing = null;
        reset();
    }
}
