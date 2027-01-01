package com.tonywww.slashblade_sendims.client.flywheel.draconicevolution;

import com.tonywww.slashblade_sendims.client.flywheel.RangedVisual;
import dev.engine_room.flywheel.api.visual.DynamicVisual;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.visual.SimpleDynamicVisual;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** Everything here moves every frame, and none of it reacts to the light around it. */
abstract class DraconicVisual<T extends BlockEntity> extends RangedVisual<T> implements SimpleDynamicVisual {
    /** Block light 15, sky light 0. */
    static final int LIGHT = 240;
    /** Spheres and cores spin around this axis. */
    static final Vector3fc TILTED = new Vector3f(0, 1, 0.5F).normalize();

    DraconicVisual(VisualizationContext context, T blockEntity, float partialTick) {
        super(context, blockEntity, partialTick);
    }

    /** Also called when {@link #near} has turned false. */
    abstract void animate(float partialTick);

    final TransformedInstance instance(DraconicModels model) {
        return instancerProvider().instancer(InstanceTypes.TRANSFORMED, model.get()).createInstance();
    }

    /** Draconic Evolution packs colours as RGBA. */
    static void colour(TransformedInstance instance, int rgba) {
        instance.color(rgba >>> 24, rgba >> 16 & 255, rgba >> 8 & 255, rgba & 255);
    }

    @Override
    public final void beginFrame(DynamicVisual.Context context) {
        if (near) animate(context.partialTick());
    }

    @Override
    protected final void rangeChanged() {
        animate(1);
    }

    @Override
    public final void updateLight(float partialTick) {}
}
