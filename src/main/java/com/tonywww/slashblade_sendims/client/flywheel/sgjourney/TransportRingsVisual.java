package com.tonywww.slashblade_sendims.client.flywheel.sgjourney;

import com.tonywww.slashblade_sendims.client.flywheel.RangedVisual;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.api.visual.DynamicVisual;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.api.visualization.VisualizerRegistry;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.visual.SimpleDynamicVisual;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.povstalec.sgjourney.common.block_entities.transporter.AbstractTransportRingsEntity;
import net.povstalec.sgjourney.common.init.BlockEntityInit;

import java.util.function.Consumer;

/**
 * Five instances of one ring mesh. An idle platform shows only the resting ring and costs nothing per frame;
 * during a transport each frame moves the raised rings and samples light at their height.
 */
public final class TransportRingsVisual<T extends AbstractTransportRingsEntity<?>> extends RangedVisual<T> implements SimpleDynamicVisual {
    private static final int RINGS = 5;
    /** This ring stays visible at height zero. */
    private static final int RESTING = 4;

    private final TransformedInstance[] rings = new TransformedInstance[RINGS];
    private boolean raised;
    /** Light updates run beside {@link #beginFrame}, so they only leave a note for it. */
    private volatile boolean relight;

    private TransportRingsVisual(VisualizationContext context, T blockEntity, float partialTick, Model model) {
        super(context, blockEntity, partialTick);
        instancerProvider().instancer(InstanceTypes.TRANSFORMED, model).createInstances(rings);
        place(partialTick);
    }

    public static void register(boolean enabled) {
        register(BlockEntityInit.ANCIENT_TRANSPORT_RINGS.get(), enabled ? TransportRingGeometry.ANCIENT : null);
        register(BlockEntityInit.GOAULD_TRANSPORT_RINGS.get(), enabled ? TransportRingGeometry.GOAULD : null);
    }

    private static <T extends AbstractTransportRingsEntity<?>> void register(BlockEntityType<T> type, Model model) {
        if (model == null) {
            VisualizerRegistry.setVisualizer(type, null);
            return;
        }
        SimpleBlockEntityVisualizer.builder(type)
                .factory((context, rings, partialTick) -> new TransportRingsVisual<>(context, rings, partialTick, model))
                .apply();
    }

    @Override
    protected int viewDistance() {
        return 64;
    }

    @Override
    protected void rangeChanged() {
        place(1);
    }

    @Override
    public void beginFrame(DynamicVisual.Context context) {
        if (near && (relight || raised || blockEntity.progress >= 0)) place(context.partialTick());
    }

    private void place(float partialTick) {
        relight = false;
        raised = false;
        // Asking an idle platform for a height would scan the blocks above it for free space.
        boolean idle = blockEntity.progress < 0;
        for (int i = 0; i < RINGS; i++) {
            float height = idle ? 0 : blockEntity.getRingHeight(partialTick, i) / 16;
            boolean shown = near && (height != 0 || i == RESTING);
            raised |= height != 0;
            rings[i].setVisible(shown);
            if (!shown) continue;
            rings[i].setIdentityTransform()
                    .translate(visualPos.getX() + 0.5F, visualPos.getY() + 0.5F + height, visualPos.getZ() + 0.5F)
                    .light(LevelRenderer.getLightColor(level, pos.above(Math.round(height))))
                    .setChanged();
        }
    }

    @Override
    public void updateLight(float partialTick) {
        relight = true;
    }

    @Override
    public void collectCrumblingInstances(Consumer<Instance> consumer) {
        for (var ring : rings) consumer.accept(ring);
    }

    @Override
    protected void _delete() {
        for (var ring : rings) ring.delete();
    }
}
