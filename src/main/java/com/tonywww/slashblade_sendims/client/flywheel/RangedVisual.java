package com.tonywww.slashblade_sendims.client.flywheel;

import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.visual.AbstractBlockEntityVisual;
import dev.engine_room.flywheel.lib.visual.SimpleTickableVisual;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Flywheel keeps a visual for every loaded block entity. This one hides beyond the view distance of the
 * renderer it replaces, and does nothing else out there. Ticks run on Flywheel's worker threads.
 */
public abstract class RangedVisual<T extends BlockEntity> extends AbstractBlockEntityVisual<T> implements SimpleTickableVisual {
    protected boolean near;

    protected RangedVisual(VisualizationContext context, T blockEntity, float partialTick) {
        super(context, blockEntity, partialTick);
        near = within(viewDistance());
    }

    protected abstract int viewDistance();

    /** {@link #near} has just changed. */
    protected abstract void rangeChanged();

    protected void nearTick() {}

    @Override
    public final void tick(Context context) {
        // One block of slack, so standing on the edge does not flicker.
        boolean now = within(viewDistance() + (near ? 1 : 0));
        if (now != near) {
            near = now;
            rangeChanged();
        }
        if (near) nearTick();
    }

    private boolean within(double distance) {
        return Vec3.atCenterOf(pos).closerThan(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition(), distance);
    }
}
