package com.tonywww.slashblade_sendims.client.flywheel.tetra;

import com.google.common.collect.MapMaker;
import com.tonywww.slashblade_sendims.client.flywheel.RangedVisual;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visual.DynamicVisual;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.api.visualization.VisualizerRegistry;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.visual.SimpleDynamicVisual;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import se.mickelus.tetra.blocks.scroll.ScrollTile;

import java.util.concurrent.ConcurrentMap;
import java.util.function.Consumer;

public final class ScrollVisual extends RangedVisual<ScrollTile> implements SimpleDynamicVisual {
    private static final ConcurrentMap<ScrollTile, ScrollVisual> VISUALS =
            new MapMaker().weakKeys().weakValues().makeMap();

    private ScrollModels source;
    private volatile ScrollModels.Layout prepared;
    private volatile boolean drawing;
    private volatile int light, overlay;
    private ScrollModels.Layout installed;
    private TransformedInstance[] instances;
    private int shownLight, shownOverlay;

    public static void register(boolean enabled) {
        if (enabled) {
            SimpleBlockEntityVisualizer.builder(ScrollTile.type).factory(ScrollVisual::new)
                    .neverSkipVanillaRender().apply();
        } else {
            VisualizerRegistry.setVisualizer(ScrollTile.type, null);
        }
    }

    private ScrollVisual(VisualizationContext context, ScrollTile tile, float partialTick) {
        super(context, tile, partialTick);
        VISUALS.put(tile, this);
    }

    /** A new layout is for the next Flywheel frame. Tetra owns the current frame until it is actually visible. */
    public static boolean replaces(ScrollTile tile, ScrollModels models, int light, int overlay) {
        var visual = VISUALS.get(tile);
        if (visual == null) return false;
        if (visual.light != light) visual.light = light;
        if (visual.overlay != overlay) visual.overlay = overlay;
        var layout = visual.prepared;
        if (visual.source != models || layout == null || !layout.matches(tile)) {
            visual.source = models;
            visual.prepared = models.prepare(tile, visual.visualPos);
        }
        return visual.drawing;
    }

    public static boolean drawing(ScrollTile tile) {
        var visual = VISUALS.get(tile);
        return visual != null && visual.drawing;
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
        var layout = prepared;
        if (layout == null || layout.parts().length == 0 || !layout.matches(blockEntity)) {
            hide();
            return;
        }

        int currentLight = light;
        int currentOverlay = overlay;
        if (drawing && installed == layout && shownLight == currentLight && shownOverlay == currentOverlay) return;
        if (installed != layout) {
            release();
            var parts = layout.parts();
            instances = new TransformedInstance[parts.length];
            for (int i = 0; i < parts.length; i++) {
                var part = parts[i];
                var instance = instancerProvider().instancer(InstanceTypes.TRANSFORMED, part.model()).createInstance();
                instance.setTransform(part.transform()).colorRgb(part.color());
                instances[i] = instance;
            }
            installed = layout;
        } else if (!drawing) {
            for (var instance : instances) instance.setVisible(true);
        }
        for (var instance : instances) {
            instance.overlay(currentOverlay).light(currentLight).setChanged();
        }
        shownLight = currentLight;
        shownOverlay = currentOverlay;
        drawing = true;
    }

    @Override
    public void updateLight(float partialTick) {
        // Light updates can run alongside beginFrame. Only beginFrame changes instance attributes.
        light = computePackedLight();
    }

    private void hide() {
        if (!drawing) return;
        drawing = false;
        for (var instance : instances) instance.setVisible(false);
    }

    @Override
    public void collectCrumblingInstances(Consumer<Instance> consumer) {
        if (drawing) for (var instance : instances) consumer.accept(instance);
    }

    private void release() {
        if (instances == null) return;
        drawing = false;
        for (var instance : instances) instance.delete();
        instances = null;
        installed = null;
    }

    @Override
    protected void _delete() {
        VISUALS.remove(blockEntity, this);
        release();
    }
}
