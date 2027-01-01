package com.tonywww.slashblade_sendims.client.flywheel.snapshot;

import com.google.common.collect.MapMaker;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.engine_room.flywheel.api.visualization.BlockEntityVisualizer;
import dev.engine_room.flywheel.api.visualization.VisualizationManager;
import dev.engine_room.flywheel.api.visualization.VisualizerRegistry;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentMap;

public final class SnapshotVisuals {
    static final ConcurrentMap<BlockEntity, SnapshotVisual> LIVE = new MapMaker().weakKeys().weakValues().makeMap();
    private static final Map<BlockEntityType<?>, BlockEntityVisualizer<?>> OWNED = new IdentityHashMap<>();
    private static boolean listening;
    private static int probes;
    private static boolean vanillin;
    private static long elapsed;

    private SnapshotVisuals() {}

    public static void register(boolean on) {
        if (!on) {
            OWNED.forEach((type, visual) -> {
                if (VisualizerRegistry.getVisualizer(type) == visual) VisualizerRegistry.setVisualizer(type, null);
            });
            OWNED.clear();
            LIVE.clear();
            return;
        }
        if (!listening) {
            MinecraftForge.EVENT_BUS.addListener(SnapshotVisuals::startFrame);
            listening = true;
        }
        vanillin = net.minecraftforge.fml.ModList.get().isLoaded("vanillin");
        SnapshotRules.forEach(SnapshotVisuals::bind);
    }

    private static void startFrame(TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            probes = 0;
            elapsed = 0;
        }
    }

    static boolean hasItemModels() { return vanillin; }

    static boolean canSample() { return probes < 12 && elapsed < 1_000_000L; }

    @SuppressWarnings("unchecked")
    private static void bind(String name, SnapshotRules.Rule rule) {
        var id = ResourceLocation.tryParse(name);
        if (id == null || !ForgeRegistries.BLOCK_ENTITY_TYPES.containsKey(id)) return;
        var type = (BlockEntityType<BlockEntity>) ForgeRegistries.BLOCK_ENTITY_TYPES.getValue(id);
        if (type == null || VisualizerRegistry.getVisualizer(type) != null) return;
        var visual = SimpleBlockEntityVisualizer.builder(type)
                .factory((ctx, be, tick) -> new SnapshotVisual(ctx, be, tick, rule))
                .neverSkipVanillaRender().apply();
        OWNED.put(type, visual);
    }

    /** The section still lists the original BER. Skip only a complete, already submitted world draw. */
    public static boolean drawsAll(BlockEntityRenderer<?> renderer, BlockEntity owner) {
        if (renderer == null || !OWNED.containsKey(owner.getType()) || !RenderSystem.isOnRenderThread()) return false;
        var visual = LIVE.get(owner);
        return visual != null && visual.drawsAll(renderer) && owner.getLevel() == Minecraft.getInstance().level
                && VisualizationManager.supportsVisualization(owner.getLevel());
    }

    public static void dirty(BlockEntity owner) {
        var visual = LIVE.get(owner);
        if (visual != null) visual.dirty();
    }

    public static void render(BlockEntityRenderer<?> renderer, BlockEntity be, float partial, PoseStack stack,
                              MultiBufferSource buffers, int light, int overlay, Operation<Void> original) {
        var visual = OWNED.containsKey(be.getType()) ? LIVE.get(be) : null;
        if (visual == null || !RenderSystem.isOnRenderThread() || be.getLevel() != Minecraft.getInstance().level
                || !VisualizationManager.supportsVisualization(be.getLevel())) {
            original.call(renderer, be, partial, stack, buffers, light, overlay);
            return;
        }
        var selected = visual.begin(renderer, stack, buffers, light);
        if (selected == null) return;
        if (selected instanceof SnapshotCapture capture && selected != buffers) {
            probes++;
            long start = System.nanoTime();
            original.call(renderer, be, partial, stack, selected, light, overlay);
            visual.finish(capture, renderer.getViewDistance());
            elapsed += System.nanoTime() - start;
        } else if (selected instanceof SnapshotMask mask && selected != buffers) {
            try {
                original.call(renderer, be, partial, stack, selected, light, overlay);
            } finally {
                if (!mask.complete()) visual.dirty();
            }
        } else {
            original.call(renderer, be, partial, stack, buffers, light, overlay);
        }
    }
}
