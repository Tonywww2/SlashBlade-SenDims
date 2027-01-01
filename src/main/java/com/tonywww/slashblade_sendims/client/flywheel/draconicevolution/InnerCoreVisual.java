package com.tonywww.slashblade_sendims.client.flywheel.draconicevolution;

import com.brandon3055.draconicevolution.blocks.tileentity.TileEnergyCore;
import com.brandon3055.draconicevolution.client.handler.ClientEventHandler;
import com.brandon3055.draconicevolution.client.render.tile.RenderTileEnergyCore;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

import java.util.function.Consumer;

/** The solid sphere inside an energy core. */
final class InnerCoreVisual extends DraconicVisual<TileEnergyCore> {
    private final TransformedInstance core = instance(DraconicModels.INNER_CORE);

    InnerCoreVisual(VisualizationContext context, TileEnergyCore tile, float partialTick) {
        super(context, tile, partialTick);
        animate(partialTick);
    }

    @Override
    protected int viewDistance() {
        return 256;
    }

    @Override
    void animate(float partialTick) {
        boolean shown = near && blockEntity.active.get();
        core.setVisible(shown);
        if (!shown) return;
        int ticks = ClientEventHandler.elapsedTicks;
        colour(core, blockEntity.getColour());
        // Block light pulses between 9 and 15.
        core.light(140 + (int) Math.abs(Math.sin(ticks / 100F) * 100));
        core.setTransform(new Matrix4f()
                .translation(visualPos.getX() + 0.5F, visualPos.getY() + 0.5F, visualPos.getZ() + 0.5F)
                .rotate((ticks + partialTick) / 2 % 360 * Mth.DEG_TO_RAD, TILTED)
                .scale((float) RenderTileEnergyCore.SCALES[blockEntity.tier.get() - 1] * -0.65F)).setChanged();
    }

    @Override
    public void collectCrumblingInstances(Consumer<Instance> consumer) {}

    @Override
    protected void _delete() {
        core.delete();
    }
}
