package com.tonywww.slashblade_sendims.client.flywheel.showcase;

import com.google.common.collect.MapMaker;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.engine_room.flywheel.api.visualization.VisualizerRegistry;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentMap;

public final class ShowcaseVisuals {
    enum Motion {
        ENERGIZER(ItemDisplayContext.GROUND),
        STATION(ItemDisplayContext.GROUND),
        OBELISK(ItemDisplayContext.GUI),
        UMA(ItemDisplayContext.FIXED),
        ALTAR(ItemDisplayContext.GROUND),
        CHAMBER(ItemDisplayContext.FIXED),
        DISLOCATOR(ItemDisplayContext.FIXED),
        DETECTOR(ItemDisplayContext.FIXED);

        final ItemDisplayContext display;
        Motion(ItemDisplayContext display) { this.display = display; }
    }

    static final ConcurrentMap<BlockEntity, ShowcaseVisual> ACTIVE =
            new MapMaker().weakKeys().weakValues().makeMap();
    private static final Map<BlockEntityType<?>, SimpleBlockEntityVisualizer<?>> OWNED = new IdentityHashMap<>();

    private ShowcaseVisuals() {}

    public static void register(boolean enabled) {
        if (!enabled) {
            OWNED.forEach((type, ours) -> {
                if (VisualizerRegistry.getVisualizer(type) == ours) VisualizerRegistry.setVisualizer(type, null);
            });
            OWNED.clear();
            return;
        }
        add("ad_astra", "energizer", Motion.ENERGIZER);
        add("nuclearcraft", "charging_station", Motion.STATION);
        add("enderio", "xp_obelisk", Motion.OBELISK);
        add("enderio", "aversion_obelisk", Motion.OBELISK);
        add("umapyoi", "uma_pedestal", Motion.UMA);
        add("umapyoi", "silver_uma_pedestal", Motion.UMA);
        add("umapyoi", "support_album_pedestal", Motion.UMA);
        add("umapyoi", "silver_support_album_pedestal", Motion.UMA);
        add("riichi_mahjong_forge", "mahjong_altar", Motion.ALTAR);
        add("pneumaticcraft", "pressure_chamber_valve", Motion.CHAMBER);
        add("draconicevolution", "dislocator_pedestal", Motion.DISLOCATOR);
        add("draconicevolution", "entity_detector", Motion.DETECTOR);
    }

    private static void add(String mod, String path, Motion motion) {
        var type = ForgeRegistries.BLOCK_ENTITY_TYPES.getValue(ResourceLocation.fromNamespaceAndPath(mod, path));
        if (type == null || VisualizerRegistry.getVisualizer(type) != null) return;
        var visualizer = SimpleBlockEntityVisualizer.builder(type)
                .factory((context, owner, tick) -> new ShowcaseVisual(context, owner, tick, motion))
                .neverSkipVanillaRender().apply();
        OWNED.put(type, visualizer);
    }

    public static boolean replaces(BlockEntity be, int overlay, Item fixedItem) {
        if (overlay != OverlayTexture.NO_OVERLAY || !RenderSystem.isOnRenderThread()
                || be.getLevel() != Minecraft.getInstance().level) return false;
        var visual = ACTIVE.get(be);
        return visual != null && visual.replaces(fixedItem);
    }
}
