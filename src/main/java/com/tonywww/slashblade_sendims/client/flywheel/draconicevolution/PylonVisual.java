package com.tonywww.slashblade_sendims.client.flywheel.draconicevolution;

import com.brandon3055.draconicevolution.blocks.tileentity.TileEnergyPylon;
import com.brandon3055.draconicevolution.client.handler.ClientEventHandler;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

import java.util.function.Consumer;

/** The sphere in a pylon's glass block and the shell that grows out of it, or shrinks into it on output. */
final class PylonVisual extends DraconicVisual<TileEnergyPylon> {
    private static final int SPHERE_COLOUR = 0x005EFAFF;

    private final TransformedInstance sphere = instance(DraconicModels.PYLON);
    private final TransformedInstance shell = instance(DraconicModels.PYLON_SHELL);

    PylonVisual(VisualizationContext context, TileEnergyPylon pylon, float partialTick) {
        super(context, pylon, partialTick);
        sphere.light(LIGHT);
        animate(partialTick);
    }

    @Override
    protected int viewDistance() {
        return 64;
    }

    @Override
    void animate(float partialTick) {
        boolean shown = near && blockEntity.structureValid.get();
        sphere.setVisible(shown);
        shell.setVisible(shown);
        if (!shown) return;

        float time = ClientEventHandler.elapsedTicks + partialTick;
        float grown = Mth.clamp(time % 35 / 30, 0, 1);
        if (blockEntity.ioMode.get().canExtract()) grown = 1 - grown;
        var dye = blockEntity.colour.get();
        var towards = blockEntity.direction.get().getNormal();
        var pose = new Matrix4f().translation(visualPos.getX() + towards.getX() + 0.5F,
                        visualPos.getY() + towards.getY() + 0.5F, visualPos.getZ() + towards.getZ() + 0.5F)
                .rotate(time * 2 % 360 * Mth.DEG_TO_RAD, TILTED);

        colour(sphere, dye == null ? SPHERE_COLOUR : dye.rgba());
        sphere.setTransform(pose).setChanged();
        if (dye == null) shell.color(1 - grown, 0.9607843F, 0.98039216F, 1 - grown);
        else shell.color(dye.rF() * (1 - grown), dye.gF(), dye.bF(), 1 - grown * grown);
        shell.setTransform(pose.scale(1 + grown)).setChanged();
    }

    @Override
    public void collectCrumblingInstances(Consumer<Instance> consumer) {
        consumer.accept(sphere);
    }

    @Override
    protected void _delete() {
        sphere.delete();
        shell.delete();
    }
}
