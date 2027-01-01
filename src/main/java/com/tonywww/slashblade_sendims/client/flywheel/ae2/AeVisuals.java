package com.tonywww.slashblade_sendims.client.flywheel.ae2;

import appeng.core.definitions.AEBlockEntities;
import com.google.common.collect.MapMaker;
import com.mojang.blaze3d.systems.RenderSystem;
import com.tonywww.slashblade_sendims.client.flywheel.RangedVisual;
import com.tonywww.slashblade_sendims.client.flywheel.SdbfVisuals;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.api.visual.DynamicVisual;
import dev.engine_room.flywheel.api.visualization.BlockEntityVisualizer;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.api.visualization.VisualizerRegistry;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.visual.SimpleDynamicVisual;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.concurrent.ConcurrentMap;
import java.util.function.Consumer;

/** AE2 15.4.12. The BER prepares immutable meshes on the render thread. Only Flywheel touches instances. */
public abstract class AeVisuals<T extends BlockEntity> extends RangedVisual<T> implements SimpleDynamicVisual {
    private static final java.util.Map<BlockEntityType<?>, BlockEntityVisualizer<?>> OWNED = new java.util.IdentityHashMap<>();
    private static final ConcurrentMap<BlockEntity, AeVisuals<?>> ACTIVE =
            new MapMaker().weakKeys().weakValues().makeMap();

    public static void register(boolean enabled) {
        bind(enabled, AEBlockEntities.MOLECULAR_ASSEMBLER, AeAssemblerVisual::new);
        bind(enabled, AEBlockEntities.DRIVE, AeCellVisual::new);
        bind(enabled, AEBlockEntities.CHEST, AeCellVisual::new);
        bind(enabled, AEBlockEntities.CRANK, AeCrankVisual::new);
    }

    private static <B extends BlockEntity> void bind(boolean enabled, BlockEntityType<B> type,
                                                     SimpleBlockEntityVisualizer.Factory<B> factory) {
        var current = VisualizerRegistry.getVisualizer(type);
        if (enabled && current == null) {
            OWNED.put(type, SimpleBlockEntityVisualizer.builder(type).factory(factory).neverSkipVanillaRender().apply());
        } else if (!enabled && OWNED.remove(type) == current && current != null) {
            VisualizerRegistry.setVisualizer(type, null);
        }
    }

    /** Do not suppress the first frame, unsupported models, previews, or a frame during a content change. */
    public static boolean replaces(BlockEntity entity, int overlay, Object renderer) {
        if (entity == null || overlay != OverlayTexture.NO_OVERLAY || !RenderSystem.isOnRenderThread()
                || entity.getLevel() == null || entity.getLevel() != Minecraft.getInstance().level) return false;
        var visual = ACTIVE.get(entity);
        if (visual == null || !SdbfVisuals.draws(entity)) return false;
        if (visual.drawing) return true;
        if (visual.near) visual.prepare(renderer);
        return false;
    }

    private final TransformedInstance[] parts;
    private final Model[] models;
    private int visible;
    private boolean published;
    private volatile boolean drawing;
    protected volatile boolean relight = true;

    AeVisuals(VisualizationContext context, T entity, float tick, int count) {
        super(context, entity, tick);
        parts = new TransformedInstance[count];
        models = new Model[count];
    }

    protected abstract void prepare(Object renderer);
    protected abstract boolean draw();

    @Override protected final int viewDistance() { return 64; }
    @Override protected final void rangeChanged() { if (!near) hideAll(); }
    @Override public final void updateLight(float tick) { relight = true; }

    @Override
    public final void beginFrame(DynamicVisual.Context context) {
        if (!published) {
            ACTIVE.put(blockEntity, this);
            published = true;
        }
        if (near && draw()) {
            if (!drawing) drawing = true;
        } else hideAll();
    }

    protected final boolean shown(int i) {
        return (visible & (1 << i)) != 0;
    }

    protected final TransformedInstance show(int i, Model model) {
        var part = parts[i];
        if (models[i] != model) {
            var instancer = instancerProvider().instancer(InstanceTypes.TRANSFORMED, model);
            if (part == null) parts[i] = part = instancer.createInstance();
            else instancer.stealInstance(part);
            models[i] = model;
        }
        if (!shown(i)) {
            part.setVisible(true);
            visible |= 1 << i;
        }
        return part;
    }

    protected final void hide(int i) {
        if (shown(i)) {
            parts[i].setVisible(false);
            visible &= ~(1 << i);
        }
    }

    private void hideAll() {
        while (visible != 0) hide(Integer.numberOfTrailingZeros(visible));
        if (drawing) drawing = false;
    }

    @Override
    public final void collectCrumblingInstances(Consumer<Instance> consumer) {
        for (int i = 0; i < parts.length; i++) if (shown(i)) consumer.accept(parts[i]);
    }

    @Override
    protected final void _delete() {
        ACTIVE.remove(blockEntity, this);
        for (var part : parts) if (part != null) part.delete();
    }
}
