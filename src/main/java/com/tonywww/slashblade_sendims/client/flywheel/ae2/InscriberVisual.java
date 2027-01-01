package com.tonywww.slashblade_sendims.client.flywheel.ae2;

import appeng.api.orientation.BlockOrientation;
import appeng.blockentity.misc.InscriberBlockEntity;
import appeng.core.definitions.AEBlockEntities;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.flywheel.DisplayedItem;
import com.tonywww.slashblade_sendims.client.flywheel.RangedVisual;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visual.DynamicVisual;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.api.visualization.VisualizerRegistry;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.visual.SimpleDynamicVisual;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;

import com.google.common.collect.MapMaker;

import java.util.concurrent.ConcurrentMap;
import java.util.function.Consumer;

public final class InscriberVisual extends RangedVisual<InscriberBlockEntity> implements SimpleDynamicVisual {
    private static final ConcurrentMap<InscriberBlockEntity, InscriberVisual> VISUALS =
            new MapMaker().weakKeys().weakValues().makeMap();
    private static final long CYCLE = 800L;

    private final TransformedInstance upper, lower;
    private final DisplayedItem top, bottom, center;
    private volatile InscriberContents contents;
    private volatile boolean drawing;
    private volatile boolean relight = true;
    private BlockOrientation orientation;
    private InscriberContents shown;
    private float lastGap;
    private int light;

    public static void register(boolean enabled) {
        if (enabled) {
            // skipVanillaRender is evaluated at section build time. Contents can change every stroke.
            SimpleBlockEntityVisualizer.builder(AEBlockEntities.INSCRIBER)
                    .factory(InscriberVisual::new).neverSkipVanillaRender().apply();
        } else {
            VisualizerRegistry.setVisualizer(AEBlockEntities.INSCRIBER, null);
        }
    }

    private InscriberVisual(VisualizationContext context, InscriberBlockEntity press, float partialTick) {
        super(context, press, partialTick);
        var plates = instancerProvider().instancer(InstanceTypes.TRANSFORMED, InscriberPlate.model());
        upper = plates.createInstance();
        lower = plates.createInstance();
        upper.setVisible(false);
        lower.setVisible(false);
        top = new DisplayedItem(context, press);
        bottom = new DisplayedItem(context, press);
        center = new DisplayedItem(context, press);
        VISUALS.put(press, this);
    }

    /** Flywheel finishes its frame before block entities render. Only cancel a frame we actually drew. */
    public static boolean replaces(InscriberBlockEntity press) {
        var visual = VISUALS.get(press);
        if (visual == null) return false;
        long elapsed = elapsed(press);
        if (!visual.drawing) {
            // Let AE2 draw the whole transition frame while we prepare the next one on the main thread.
            boolean decompressing = elapsed % CYCLE > CYCLE / 2;
            var current = visual.contents;
            if (current == null || !current.matches(press, decompressing)) {
                visual.contents = new InscriberContents(press, decompressing);
            }
            return false;
        }
        // This side effect of InscriberTESR is needed for the next network-triggered smash.
        if (elapsed > CYCLE) {
            press.setSmash(false);
            if (press.isRepeatSmash()) press.setSmash(true);
        }
        return true;
    }

    private static long elapsed(InscriberBlockEntity press) {
        return press.isSmash() ? System.currentTimeMillis() - press.getClientStart() : 0;
    }

    @Override
    protected int viewDistance() {
        return 64;
    }

    @Override
    protected void rangeChanged() {
        if (!near) hide();
    }

    @Override
    public void beginFrame(DynamicVisual.Context context) {
        if (!near) return;
        var current = contents;
        float phase = (elapsed(blockEntity) % CYCLE) / 400F;
        if (current == null || !current.supported() || !current.matches(blockEntity, phase > 1)) {
            hide();
            return;
        }
        float gap = gap(phase);
        var facing = BlockOrientation.get(blockEntity);
        boolean updateLight = relight || !drawing;
        if (!updateLight && shown == current && lastGap == gap && orientation == facing) return;
        if (updateLight) {
            relight = false;
            light = computePackedLight();
        }

        var pose = new PoseStack();
        pose.translate(visualPos.getX() + .5F, visualPos.getY() + .5F, visualPos.getZ() + .5F);
        pose.mulPose(facing.getQuaternion());
        if (!drawing) {
            upper.setVisible(true);
            lower.setVisible(true);
        }
        upper.setTransform(pose).translate(0, .02F + gap, 0).light(light).setChanged();
        lower.setTransform(pose).translate(0, -.02F - gap, 0).rotateZ((float) Math.PI).light(light).setChanged();
        current.show(top, bottom, center, pose, gap, light);
        shown = current;
        lastGap = gap;
        orientation = facing;
        drawing = true;
    }

    private static float gap(float phase) {
        float t = phase - 1;
        float stroke = phase > 1 ? 1 - t * t * t * t * t
                : 1 + 2.70158F * t * t * t + 1.70158F * t * t;
        return .2F - stroke / 5;
    }

    private void hide() {
        if (!drawing) return;
        upper.setVisible(false);
        lower.setVisible(false);
        top.hide();
        bottom.hide();
        center.hide();
        shown = null;
        drawing = false;
    }

    @Override
    public void updateLight(float partialTick) {
        // Light updates can run in parallel with beginFrame.
        relight = true;
    }

    @Override
    public void collectCrumblingInstances(Consumer<Instance> consumer) {
        if (!drawing) return;
        consumer.accept(upper);
        consumer.accept(lower);
        top.collect(consumer);
        bottom.collect(consumer);
        center.collect(consumer);
    }

    @Override
    protected void _delete() {
        VISUALS.remove(blockEntity, this);
        upper.delete();
        lower.delete();
        top.delete();
        bottom.delete();
        center.delete();
    }
}
