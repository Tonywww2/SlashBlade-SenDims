package com.tonywww.slashblade_sendims.client.flywheel.draconicevolution;

import com.brandon3055.draconicevolution.blocks.tileentity.TileEnergyCoreStabilizer;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

import javax.annotation.Nullable;
import java.util.function.Consumer;

/** The large ring of a tier 5 to 8 energy core. It turns while the core runs. */
final class StabilizerVisual extends DraconicVisual<TileEnergyCoreStabilizer> {
    @Nullable private DraconicModels model;
    @Nullable private TransformedInstance ring;

    StabilizerVisual(VisualizationContext context, TileEnergyCoreStabilizer stabilizer, float partialTick) {
        super(context, stabilizer, partialTick);
        animate(partialTick);
    }

    @Override
    protected int viewDistance() {
        return 256;
    }

    @Override
    void animate(float partialTick) {
        boolean active = blockEntity.isCoreActive.get();
        var wanted = !near || !blockEntity.isValidMultiBlock.get() ? null
                : active ? DraconicModels.STABILIZER_ACTIVE : DraconicModels.STABILIZER;
        if (wanted != model) {
            _delete();
            model = wanted;
            ring = wanted == null ? null : instance(wanted).setZeroTransform();
            if (ring != null) ring.light(LIGHT);
        }
        if (ring == null) return;

        var facing = active ? blockEntity.coreDirection.get()
                : Direction.get(Direction.AxisDirection.POSITIVE, blockEntity.multiBlockAxis.get());
        var pose = new Matrix4f().translation(visualPos.getX() + 0.5F, visualPos.getY() + 0.5F, visualPos.getZ() + 0.5F);
        if (facing == Direction.SOUTH) pose.rotateY(Mth.PI);
        else pose.rotateXYZ(facing.getStepY() * Mth.HALF_PI, facing.getStepX() * -Mth.HALF_PI, 0);
        pose.rotateZ((blockEntity.rotation + (active ? partialTick : 0)) % 360 * Mth.DEG_TO_RAD).translate(0, -1.5F, 0);
        if (!pose.equals(ring.pose)) ring.setTransform(pose).setChanged();
    }

    @Override
    public void collectCrumblingInstances(Consumer<Instance> consumer) {
        consumer.accept(ring);
    }

    @Override
    protected void _delete() {
        if (ring != null) ring.delete();
    }
}
