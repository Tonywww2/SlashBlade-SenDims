package com.tonywww.slashblade_sendims.client.flywheel.botania;

import com.google.common.collect.MapMaker;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visual.DynamicVisual;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.api.visualization.VisualizerRegistry;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.visual.AbstractBlockEntityVisual;
import dev.engine_room.flywheel.lib.visual.SimpleDynamicVisual;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import vazkii.botania.api.block.FloatingFlower;
import vazkii.botania.api.block.FloatingFlowerProvider;
import vazkii.botania.client.core.handler.ClientTickHandler;
import vazkii.botania.common.block.BotaniaFlowerBlocks;
import vazkii.botania.common.block.block_entity.BotaniaBlockEntities;
import vazkii.botania.common.block.decor.FloatingFlowerBlock;
import vazkii.botania.common.helper.VecHelper;
import vazkii.botania.xplat.BotaniaConfig;

import java.util.Random;
import java.util.concurrent.ConcurrentMap;
import java.util.function.Consumer;

/** The 16 decorative flowers and all floating variants of Botania's 52 special flowers share one island pass. */
public final class FlowerVisuals extends AbstractBlockEntityVisual<BlockEntity> implements SimpleDynamicVisual {
    private static final ConcurrentMap<BlockEntity, FlowerVisuals> VISUALS =
            new MapMaker().weakKeys().weakValues().makeMap();
    // Keep the BER for the monocle, wand binding and fallback. Ground flowers need no frame callbacks.
    private static final SimpleBlockEntityVisualizer<BlockEntity> VISUALIZER = new SimpleBlockEntityVisualizer<>(
            (context, flower, partialTick) -> flower.getBlockState().getBlock() instanceof FloatingFlowerBlock
                    && flower instanceof FloatingFlowerProvider provider
                    ? new FlowerVisuals(context, flower, partialTick, provider) : null, flower -> false);

    private final FloatingFlowerProvider provider;
    private final int phase;
    private volatile FlowerModel requested;
    private volatile boolean drawing;
    private volatile boolean relight = true;
    private TransformedInstance instance;
    private FlowerModel bound;
    private double lastTime = Double.NaN;

    public static void register(boolean enabled) {
        register(BotaniaBlockEntities.MINI_ISLAND, enabled);
        // 457 enumerates the already constructed types and their IDs through this consumer.
        BotaniaFlowerBlocks.registerTEs((type, id) -> register(type, enabled));
    }

    private static void register(BlockEntityType<?> type, boolean enabled) {
        var current = VisualizerRegistry.getVisualizer(type);
        if (enabled && current == null) VisualizerRegistry.setVisualizer(type, VISUALIZER);
        else if (!enabled && current == VISUALIZER) VisualizerRegistry.setVisualizer(type, null);
    }

    private FlowerVisuals(VisualizationContext context, BlockEntity flower, float partialTick,
                          FloatingFlowerProvider provider) {
        super(context, flower, partialTick);
        this.provider = provider;
        phase = new Random(pos.hashCode()).nextInt(1000);
        VISUALS.put(flower, this);
    }

    private FloatingFlower.IslandType island() {
        // SpecialFlowerBlockEntity returns null for a ground flower or a detached block entity.
        var data = provider.getFloatingData();
        return data == null ? null : data.getIslandType();
    }

    /** Render thread only. Flywheel 1.0.4 has already drawn this frame before the BER runs. */
    public static boolean replacesIsland(BlockEntity flower) {
        var visual = VISUALS.get(flower);
        if (visual == null || flower.isRemoved()) return false;

        var state = flower.getBlockState();
        var island = visual.island();
        if (island == null || !(state.getBlock() instanceof FloatingFlowerBlock)) {
            visual.requested = null;
        } else {
            var source = Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
            var target = visual.requested;
            if (target == null || target.state() != state || target.island() != island || target.source() != source) {
                visual.requested = FlowerModel.get(flower, island, source);
            }
        }
        // A queued mesh is not enough to suppress vanilla, including the first frame after reload.
        return visual.drawing;
    }

    @Override
    public void beginFrame(DynamicVisual.Context context) {
        var target = requested;
        if (target == null || target.model() == null || blockEntity.isRemoved()
                || !pos.closerToCenterThan(context.camera().getPosition(), 64)
                || blockEntity.getBlockState() != target.state() || island() != target.island()
                || BotaniaConfig.client().staticFloaters()) {
            if (drawing) {
                instance.setVisible(false);
                drawing = false;
            }
            return;
        }

        boolean changed = target != bound;
        if (changed) {
            var instancer = instancerProvider().instancer(InstanceTypes.TRANSFORMED, target.model());
            if (instance == null) instance = instancer.createInstance();
            else instancer.stealInstance(instance);
            bound = target;
        }
        if (!drawing) instance.setVisible(true);
        double time = (double) (ClientTickHandler.ticksInGame + context.partialTick()) + phase;
        if (!drawing || relight || changed) {
            relight = false;
            instance.light(computePackedLight());
        } else if (lastTime == time) {
            return;
        }

        // Preserve the off-centre pivot, float constants and operation order of renderFloatingIsland.
        instance.pose.translation(visualPos.getX() + 0.5F, visualPos.getY(), visualPos.getZ() + 0.5F)
                .rotateY(VecHelper.toRadians(-(float) time * 0.5F))
                .translate(-0.5F, (float) Math.sin(time * 0.05F) * 0.1F, 0.5F)
                .rotateX(VecHelper.toRadians(4F * (float) Math.sin(time * 0.04F)))
                .rotateY(VecHelper.toRadians(90F));
        instance.setChanged();
        lastTime = time;
        drawing = true;
    }

    @Override
    public void updateLight(float partialTick) {
        // Light updates can run in parallel with beginFrame. Only the frame mutates the instance.
        relight = true;
    }

    @Override
    public void collectCrumblingInstances(Consumer<Instance> consumer) {
        if (drawing) consumer.accept(instance);
    }

    @Override
    protected void _delete() {
        VISUALS.remove(blockEntity, this);
        drawing = false;
        if (instance != null) instance.delete();
    }
}
