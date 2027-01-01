package com.tonywww.slashblade_sendims.client.flywheel.productivebees;

import com.google.common.collect.MapMaker;
import com.tonywww.slashblade_sendims.client.flywheel.RangedVisual;
import cy.jdkdigital.productivebees.init.ModBlockEntityTypes;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visual.DynamicVisual;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.api.visualization.VisualizerRegistry;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.visual.SimpleDynamicVisual;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.concurrent.ConcurrentMap;
import java.util.function.Consumer;

/** The renderer resolves item colours and models. Flywheel workers only consume prepared models. */
public abstract class BeeVisual<T extends BlockEntity> extends RangedVisual<T> implements SimpleDynamicVisual {
    private static final ConcurrentMap<BlockEntity, BeeVisual<?>> ACTIVE =
            new MapMaker().weakKeys().weakValues().makeMap();

    interface Layout {
        boolean matches(IItemHandler slots);
        boolean supported();
        void build(BeeVisual<?> visual);
    }

    private final ArrayList<TransformedInstance> instances = new ArrayList<>();
    private volatile Layout prepared;
    private Layout displayed;
    private boolean published;
    private volatile boolean drawing;
    private volatile boolean relight = true;

    BeeVisual(VisualizationContext context, T tile, float partialTick) {
        super(context, tile, partialTick);
    }

    public static void register(boolean enabled) {
        register(ModBlockEntityTypes.FEEDER.get(), enabled, FeederVisual::new);
        register(ModBlockEntityTypes.CENTRIFUGE.get(), enabled, CentrifugeVisual::new);
        register(ModBlockEntityTypes.POWERED_CENTRIFUGE.get(), enabled, CentrifugeVisual::new);
    }

    private static <T extends BlockEntity> void register(BlockEntityType<T> type, boolean enabled,
                                                         SimpleBlockEntityVisualizer.Factory<T> factory) {
        if (enabled) SimpleBlockEntityVisualizer.builder(type).factory(factory).neverSkipVanillaRender().apply();
        else VisualizerRegistry.setVisualizer(type, null);
    }

    public static boolean replaces(BlockEntity owner) {
        var visual = ACTIVE.get(owner);
        if (visual == null || owner.isRemoved()) return false;
        if (visual.drawing) return true;
        // Let Productive Bees draw transitions, unsupported items and the first frame.
        if (visual.near) {
            var slots = visual.inventory();
            var layout = visual.prepared;
            if (slots != null && (layout == null || !layout.matches(slots))) visual.prepared = visual.prepare(slots);
        }
        return false;
    }

    private IItemHandler inventory() {
        return blockEntity.getCapability(ForgeCapabilities.ITEM_HANDLER).orElse(null);
    }

    abstract Layout prepare(IItemHandler slots);

    void animate(boolean changed) {}

    void discarded() {}

    final TransformedInstance add(BeeModels.Layer layer, int order) {
        var instance = instancerProvider().instancer(InstanceTypes.TRANSFORMED, layer.model(), order).createInstance();
        instance.colorRgb(layer.rgb());
        instances.add(instance);
        return instance;
    }

    @Override
    protected final int viewDistance() {
        return 64;
    }

    @Override
    public final void beginFrame(DynamicVisual.Context context) {
        if (!near || blockEntity.isRemoved()) {
            clear();
            return;
        }
        if (!published) {
            ACTIVE.put(blockEntity, this);
            published = true;
        }
        var layout = prepared;
        if (layout == null) return;
        var slots = inventory();
        if (!layout.supported() || slots == null || !layout.matches(slots)) {
            clear();
            return;
        }
        boolean changed = displayed != layout;
        if (changed) {
            clear();
            layout.build(this);
            displayed = layout;
        }
        if (changed || relight) {
            relight = false;
            int light = computePackedLight();
            for (int i = 0; i < instances.size(); i++) instances.get(i).light(light).setChanged();
        }
        animate(changed);
        drawing = true;
    }

    @Override
    public final void updateLight(float partialTick) {
        relight = true;
    }

    @Override
    protected final void rangeChanged() {
        if (!near) clear();
    }

    private void clear() {
        if (displayed == null) return;
        drawing = false;
        displayed = null;
        instances.forEach(Instance::delete);
        instances.clear();
        discarded();
    }

    @Override
    public final void collectCrumblingInstances(Consumer<Instance> consumer) {
        instances.forEach(consumer);
    }

    @Override
    protected final void _delete() {
        ACTIVE.remove(blockEntity, this);
        clear();
    }
}
