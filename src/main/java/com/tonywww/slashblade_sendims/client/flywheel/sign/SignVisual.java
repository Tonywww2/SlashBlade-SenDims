package com.tonywww.slashblade_sendims.client.flywheel.sign;

import com.google.common.collect.MapMaker;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visual.DynamicVisual;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.visual.AbstractBlockEntityVisual;
import dev.engine_room.flywheel.lib.visual.SimpleDynamicVisual;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.blockentity.SignRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.WoodType;

import java.util.concurrent.ConcurrentMap;
import java.util.function.Consumer;

final class SignVisual extends AbstractBlockEntityVisual<BlockEntity> implements SimpleDynamicVisual {
    private static final ConcurrentMap<SignBlockEntity, SignVisual> VISUALS =
            new MapMaker().weakKeys().weakValues().makeMap();

    // Only the world BER accesses these fields. Keep the common path free of cache key and pose allocations.
    private Model source;
    private WoodType wood;
    private BlockState state;
    private int parts;

    private volatile SignBody requested;
    private volatile boolean drawing;
    private volatile boolean relight = true;
    private volatile int light;
    private SignBody bound;
    private TransformedInstance instance;
    private int shownLight;

    SignVisual(VisualizationContext context, SignBlockEntity sign, float partialTick) {
        super(context, sign, partialTick);
        VISUALS.put(sign, this);
    }

    static boolean prepare(SignBlockEntity sign, SignRenderer renderer, WoodType wood, Model model, int light) {
        var visual = VISUALS.get(sign);
        if (visual == null) return false;

        var state = sign.getBlockState();
        int parts = SignBody.visibleParts(model);
        if (visual.light != light) visual.light = light;
        if (visual.source != model || visual.wood != wood || visual.state != state || visual.parts != parts) {
            visual.requested = SignBody.prepare(renderer, wood, model, parts, state, visual.visualPos);
            visual.source = model;
            visual.wood = wood;
            visual.state = state;
            visual.parts = parts;
        }
        // Flywheel has already prepared this frame. Vanilla owns the first frame and any gap on state changes.
        return visual.drawing;
    }

    @Override
    public void beginFrame(DynamicVisual.Context context) {
        var target = requested;
        if (target == null || blockEntity.isRemoved() || blockEntity.getBlockState() != target.state()
                || !SignVisuals.owns(blockEntity)
                || !pos.closerToCenterThan(context.camera().getPosition(), target.viewDistance())) {
            if (drawing) {
                instance.setVisible(false);
                drawing = false;
            }
            return;
        }

        if (relight || !drawing) {
            relight = false;
            light = computePackedLight();
        }
        int packed = light;
        if (drawing && bound == target && shownLight == packed) return;

        if (bound == null || bound.mesh() != target.mesh()) {
            var instancer = instancerProvider().instancer(InstanceTypes.TRANSFORMED, target.mesh());
            if (instance == null) instance = instancer.createInstance();
            else instancer.stealInstance(instance);
        }
        if (!drawing) instance.setVisible(true);
        if (bound != target) {
            instance.setTransform(target.transform());
            instance.overlay(OverlayTexture.NO_OVERLAY);
            bound = target;
        }
        shownLight = packed;
        instance.light(packed).setChanged();
        drawing = true;
    }

    @Override
    public void updateLight(float partialTick) {
        // Light notifications may run alongside beginFrame. Only beginFrame mutates the instance.
        relight = true;
    }

    @Override
    public void collectCrumblingInstances(Consumer<Instance> consumer) {
        if (drawing) consumer.accept(instance);
    }

    @Override
    protected void _delete() {
        VISUALS.remove(blockEntity, this);
        if (instance != null) instance.delete();
    }
}
