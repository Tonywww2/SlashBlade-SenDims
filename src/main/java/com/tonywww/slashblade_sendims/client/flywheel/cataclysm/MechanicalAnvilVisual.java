package com.tonywww.slashblade_sendims.client.flywheel.cataclysm;

import com.github.L_Ender.cataclysm.blockentities.Mechanical_fusion_Anvil_Block_Entity;
import com.github.L_Ender.cataclysm.blocks.Mechanical_fusion_Anvil;
import com.github.L_Ender.cataclysm.init.ModTileentites;
import com.mojang.math.Axis;
import com.tonywww.slashblade_sendims.client.flywheel.RangedVisual;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visual.DynamicVisual;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.api.visualization.VisualizerRegistry;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.visual.SimpleDynamicVisual;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import org.joml.Matrix4f;

import java.util.function.Consumer;

/** The frame is stationary. Only the three gears consume per-frame transform updates. */
public final class MechanicalAnvilVisual extends RangedVisual<Mechanical_fusion_Anvil_Block_Entity>
        implements SimpleDynamicVisual {
    private final TransformedInstance frame;
    private final TransformedInstance[] gears = new TransformedInstance[AnvilParts.INSTANCE.gears.size()];
    private final Matrix4f[] pivots = new Matrix4f[gears.length];
    private float lastTime = Float.NaN;
    private volatile boolean relight = true;

    public static void register(boolean enabled) {
        var type = ModTileentites.MECHANICAL_FUSION_ANVIL.get();
        if (enabled) SimpleBlockEntityVisualizer.builder(type).factory(MechanicalAnvilVisual::new).apply();
        else VisualizerRegistry.setVisualizer(type, null);
    }

    private MechanicalAnvilVisual(VisualizationContext context, Mechanical_fusion_Anvil_Block_Entity anvil, float partialTick) {
        super(context, anvil, partialTick);
        var parts = AnvilParts.INSTANCE;
        var facing = blockState.getValue(Mechanical_fusion_Anvil.FACING);
        var pose = new Matrix4f().translation(visualPos.getX() + 0.5F, visualPos.getY() + 1.5F, visualPos.getZ() + 0.5F)
                .rotate(Axis.YP.rotationDegrees(90F - facing.toYRot())).scale(-1, -1, 1);
        frame = instancerProvider().instancer(InstanceTypes.TRANSFORMED, parts.frame).createInstance();
        frame.setTransform(pose);
        for (int i = 0; i < gears.length; i++) {
            var gear = parts.gears.get(i);
            pivots[i] = new Matrix4f(pose).mul(gear.pivot());
            gears[i] = instancerProvider().instancer(InstanceTypes.TRANSFORMED, gear.model()).createInstance();
        }
        rangeChanged();
        if (near) animate(partialTick);
    }

    @Override
    protected int viewDistance() {
        return 64;
    }

    @Override
    protected void rangeChanged() {
        frame.setVisible(near);
        for (var gear : gears) gear.setVisible(near);
        relight = true;
    }

    @Override
    public void updateLight(float partialTick) {
        relight = true;
    }

    @Override
    public void beginFrame(DynamicVisual.Context context) {
        if (near) animate(context.partialTick());
    }

    private void animate(float partialTick) {
        boolean lightChanged = relight;
        if (lightChanged) {
            relight = false;
            int light = computePackedLight();
            frame.light(light).setChanged();
            for (var gear : gears) gear.light(light);
        }
        float time = blockEntity.tickCount + partialTick;
        if (!lightChanged && time == lastTime) return;
        lastTime = time;
        for (int i = 0; i < gears.length; i++) {
            var part = AnvilParts.INSTANCE.gears.get(i);
            gears[i].setTransform(pivots[i]).rotateZ(part.initial() + time * part.speed()).setChanged();
        }
    }

    @Override
    public void collectCrumblingInstances(Consumer<Instance> consumer) {
        consumer.accept(frame);
        for (var gear : gears) consumer.accept(gear);
    }

    @Override
    protected void _delete() {
        frame.delete();
        for (var gear : gears) gear.delete();
    }
}
