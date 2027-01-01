package com.tonywww.slashblade_sendims.client.flywheel.chests;

import com.google.common.collect.MapMaker;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.engine_room.flywheel.api.visualization.BlockEntityVisualizer;
import dev.engine_room.flywheel.api.visualization.VisualizationManager;
import dev.engine_room.flywheel.api.visualization.VisualizerRegistry;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.Material;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentMap;

/** Client-only. A mod chest may have different materials for two states of the same block. */
public final class ChestVisuals {
    enum Kind { CHEST, MIMIC, SKY, CASKET, DRACONIUM }

    /** Implemented on renderers whose material selection depends on renderer-private state. */
    public interface MaterialSource {
        Material sdbf$chestMaterial(BlockEntity entity, ChestType type);
    }

    private static final Map<BlockEntityType<?>, BlockEntityVisualizer<?>> OWNED = new IdentityHashMap<>();
    static final ConcurrentMap<BlockEntity, ChestVisual> LIVE = new MapMaker().weakKeys().weakValues().makeMap();
    private static volatile boolean enabled;

    private ChestVisuals() {}

    public static void register(boolean on) {
        if (!on) {
            enabled = false;
            OWNED.forEach((type, visualizer) -> {
                if (VisualizerRegistry.getVisualizer(type) == visualizer) VisualizerRegistry.setVisualizer(type, null);
            });
            OWNED.clear();
            LIVE.clear();
            return;
        }
        add("aether", "treasure_chest", Kind.CHEST);
        add("confluence", "base_chest_entity", Kind.CHEST);
        add("confluence", "death_chest_entity", Kind.CHEST);
        add("midnight", "chest", Kind.CHEST);
        add("quark", "variant_chest", Kind.CHEST);
        add("quark", "variant_trapped_chest", Kind.CHEST);
        add("tofucraft", "tofuchest", Kind.CHEST);
        add("twilightforest", "tf_chest", Kind.CHEST);
        add("aether", "chest_mimic", Kind.MIMIC);
        add("ae2", "sky_chest", Kind.SKY);
        add("twilightforest", "keepsake_casket", Kind.CASKET);
        add("draconicevolution", "draconium_chest", Kind.DRACONIUM);
        enabled = !OWNED.isEmpty();
    }

    private static void add(String mod, String path, Kind kind) {
        var id = ResourceLocation.fromNamespaceAndPath(mod, path);
        var type = ForgeRegistries.BLOCK_ENTITY_TYPES.getValue(id);
        if (type == null || !id.equals(ForgeRegistries.BLOCK_ENTITY_TYPES.getKey(type))
                || VisualizerRegistry.getVisualizer(type) != null) return;
        // The block renderer remains available for the first frame, unsupported resources and out-of-range views.
        OWNED.put(type, SimpleBlockEntityVisualizer.builder(type)
                .factory((context, entity, tick) -> new ChestVisual(context, entity, tick, kind))
                .neverSkipVanillaRender().apply());
    }

    public static boolean replaces(BlockEntity entity, MaterialSource source) {
        if (!enabled || entity.getLevel() == null || !RenderSystem.isOnRenderThread()) return false;
        var visual = LIVE.get(entity);
        if (visual == null || entity.getLevel() != Minecraft.getInstance().level
                || !VisualizationManager.supportsVisualization(entity.getLevel())
                || VisualizerRegistry.getVisualizer(entity.getType()) != OWNED.get(entity.getType())) return false;
        return visual.replaces(source);
    }
}
