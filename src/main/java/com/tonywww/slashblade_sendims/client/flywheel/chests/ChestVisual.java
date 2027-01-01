package com.tonywww.slashblade_sendims.client.flywheel.chests;

import com.mojang.logging.LogUtils;
import com.tonywww.slashblade_sendims.client.flywheel.RangedVisual;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visual.DynamicVisual;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.model.part.InstanceTree;
import dev.engine_room.flywheel.lib.visual.SimpleDynamicVisual;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Consumer;

final class ChestVisual extends RangedVisual<BlockEntity> implements SimpleDynamicVisual {
    private final ChestVisuals.Kind kind;
    private volatile ChestModel prepared;
    private volatile boolean drawing;
    private volatile boolean relight = true;
    private BlockState rejected;
    private ChestModel current;
    private InstanceTree parts, lid, lock;
    private int color;
    private float lastProgress;

    ChestVisual(VisualizationContext context, BlockEntity entity, float tick, ChestVisuals.Kind kind) {
        super(context, entity, tick);
        this.kind = kind;
        ChestVisuals.LIVE.put(entity, this);
    }

    /** Flywheel has already submitted this frame. Hand changes to the next frame without double drawing. */
    boolean replaces(ChestVisuals.MaterialSource source) {
        var state = blockEntity.getBlockState();
        var snapshot = prepared;
        if (state != rejected && (snapshot == null || !snapshot.matches(blockEntity))) {
            try {
                prepared = ChestModel.capture(kind, blockEntity, visualPos, source);
                rejected = prepared == null ? state : null;
            } catch (RuntimeException ex) {
                prepared = null;
                rejected = state;
                LogUtils.getLogger().warn("Keeping native chest renderer for {}", state, ex);
            }
        }
        return drawing;
    }

    @Override protected int viewDistance() { return 64; }

    @Override
    protected void rangeChanged() {
        if (!near && parts != null) parts.visible(false);
        drawing = false;
        relight = true;
    }

    @Override public void updateLight(float tick) { relight = true; }

    @Override
    public void beginFrame(DynamicVisual.Context context) {
        var next = prepared;
        if (!near || next == null || next.state() != blockEntity.getBlockState()) {
            if (drawing) parts.visible(false);
            drawing = false;
            return;
        }
        if (next != current) {
            if (parts != null) parts.delete();
            current = next;
            parts = InstanceTree.create(instancerProvider(), next.model());
            lid = parts.childOrThrow("lid");
            lock = parts.child("lock");
            lastProgress = Float.NaN;
            relight = true;
            long section = SectionPos.asLong(pos);
            long other = next.adjacent() == null ? section : SectionPos.asLong(next.adjacent());
            if (lightSections != null) lightSections.sections(section == other ? LongSet.of(section) : LongSet.of(section, other));
        }
        if (!parts.visible()) parts.visible(true);
        if (relight) {
            relight = false;
            int light = next.brightness().get(computePackedLight());
            parts.traverse(instance -> instance.light(light).setChanged());
        }
        if (next.tint() != null) {
            int rgb = next.tint().getAsInt();
            if (Float.isNaN(lastProgress) || rgb != color) {
                color = rgb;
                lid.instance().colorRgb(rgb).setChanged();
                parts.childOrThrow("bottom").instance().colorRgb(rgb).setChanged();
            }
        }
        float progress = next.openness().get(context.partialTick());
        if (progress != lastProgress) {
            lastProgress = progress;
            float closed = 1 - progress;
            float angle = -(1 - closed * closed * closed) * (kind == ChestVisuals.Kind.DRACONIUM ? 1.5707965f : Mth.HALF_PI);
            lid.xRot(angle);
            if (lock != null) lock.xRot(angle);
            parts.updateInstancesStatic(next.pose());
        }
        drawing = true;
    }

    @Override
    public void collectCrumblingInstances(Consumer<Instance> consumer) {
        if (drawing) parts.traverse(consumer);
    }

    @Override
    protected void _delete() {
        drawing = false;
        ChestVisuals.LIVE.remove(blockEntity, this);
        if (parts != null) parts.delete();
    }
}
