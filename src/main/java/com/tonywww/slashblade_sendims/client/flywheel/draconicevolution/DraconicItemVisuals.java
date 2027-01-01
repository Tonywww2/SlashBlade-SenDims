package com.tonywww.slashblade_sendims.client.flywheel.draconicevolution;

import com.brandon3055.draconicevolution.blocks.tileentity.TileFusionCraftingCore;
import com.brandon3055.draconicevolution.blocks.tileentity.TileFusionCraftingInjector;
import com.brandon3055.draconicevolution.blocks.tileentity.TilePlacedItem;
import com.brandon3055.draconicevolution.init.DEContent;
import com.google.common.collect.MapMaker;
import dev.engine_room.flywheel.api.visualization.VisualizerRegistry;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.concurrent.ConcurrentMap;

public final class DraconicItemVisuals {
    // A registered visualizer may still be waiting for a section rebuild. Publish only displayed slots.
    // Flywheel owns the visuals. Do not retain a level through either side of this lookup.
    static final ConcurrentMap<BlockEntity, DraconicItemVisual<?>> ACTIVE =
            new MapMaker().weakKeys().weakValues().makeMap();

    private DraconicItemVisuals() {}

    public static void register(boolean enabled) {
        register(DEContent.TILE_PLACED_ITEM.get(), enabled, PlacedItemVisual::new);
        register(DEContent.TILE_CRAFTING_CORE.get(), enabled, FusionItemVisual.Core::new);
        register(DEContent.TILE_CRAFTING_INJECTOR.get(), enabled, FusionItemVisual.Injector::new);
    }

    private static <T extends BlockEntity> void register(BlockEntityType<T> type, boolean enabled,
                                                        SimpleBlockEntityVisualizer.Factory<T> factory) {
        // Keep the renderer in the section for live changes to the stacks and for the core effects.
        if (enabled) SimpleBlockEntityVisualizer.builder(type).factory(factory).neverSkipVanillaRender().apply();
        else VisualizerRegistry.setVisualizer(type, null);
    }

    public static ItemStack coreStack(TileFusionCraftingCore core) {
        var output = core.getOutputStack();
        return !output.isEmpty() && !core.isCrafting() ? output : core.getCatalystStack();
    }

    public static boolean shows(BlockEntity owner, int index, ItemStack stack) {
        var visual = ACTIVE.get(owner);
        return visual != null && visual.shows(index, stack);
    }

    /** Fast path before DE builds its list and transforms. Mixed displays still use the per-slot check. */
    public static boolean showsAll(BlockEntity owner) {
        if (!(owner instanceof TilePlacedItem tile)) return false;
        var visual = ACTIVE.get(tile);
        if (visual == null) return false;
        var inventory = tile.itemHandler;
        int index = 0;
        for (int slot = inventory.getSlots() - 1; slot >= 0; --slot) {
            var stack = inventory.getStackInSlot(slot);
            if (!stack.isEmpty() && !visual.shows(index++, stack)) return false;
        }
        return index > 0;
    }

    public static boolean showsInjector(TileFusionCraftingInjector owner) {
        var visual = ACTIVE.get(owner);
        if (!(visual instanceof FusionItemVisual.Injector injector)) return false;
        injector.resolveCore();
        return injector.shows(0, owner.getInjectorStack());
    }
}
