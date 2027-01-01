package com.tonywww.slashblade_sendims.client.flywheel.easyvillagers;

import com.google.common.collect.MapMaker;
import com.mojang.blaze3d.systems.RenderSystem;
import de.maxhenkel.easyvillagers.Main;
import de.maxhenkel.easyvillagers.blocks.tileentity.FakeWorldTileentity;
import de.maxhenkel.easyvillagers.blocks.tileentity.ModTileEntities;
import dev.engine_room.flywheel.api.visualization.BlockEntityVisualizer;
import dev.engine_room.flywheel.api.visualization.VisualizationManager;
import dev.engine_room.flywheel.api.visualization.VisualizerRegistry;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentMap;

public final class SceneVisuals {
    private static final Map<BlockEntityType<?>, BlockEntityVisualizer<?>> OWNED = new IdentityHashMap<>();
    static final ConcurrentMap<FakeWorldTileentity, SceneVisual> LIVE = new MapMaker().weakKeys().weakValues().makeMap();

    private SceneVisuals() {}

    public static void register(boolean enabled) {
        if (!enabled || !Main.CLIENT_CONFIG.renderBlockContents.get()) {
            OWNED.forEach((type, visualizer) -> {
                if (VisualizerRegistry.getVisualizer(type) == visualizer) VisualizerRegistry.setVisualizer(type, null);
            });
            OWNED.clear();
            LIVE.clear();
            return;
        }
        add(ModTileEntities.BREEDER.get());
        add(ModTileEntities.CONVERTER.get());
        add(ModTileEntities.FARMER.get());
        add(ModTileEntities.INCUBATOR.get());
        add(ModTileEntities.IRON_FARM.get());
    }

    private static <T extends FakeWorldTileentity> void add(BlockEntityType<T> type) {
        if (VisualizerRegistry.getVisualizer(type) != null) return;
        OWNED.put(type, SimpleBlockEntityVisualizer.builder(type).factory(SceneVisual::new)
                .neverSkipVanillaRender().apply());
    }

    public static boolean replaces(FakeWorldTileentity tile, int overlay) {
        if (!RenderSystem.isOnRenderThread() || tile.isFakeWorld() || tile.getLevel() == null
                || tile.getLevel() != Minecraft.getInstance().level) return false;
        var visual = LIVE.get(tile);
        return visual != null && VisualizationManager.supportsVisualization(tile.getLevel())
                && VisualizerRegistry.getVisualizer(tile.getType()) == OWNED.get(tile.getType())
                && visual.capture(overlay);
    }
}
