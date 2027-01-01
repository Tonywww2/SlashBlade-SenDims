package com.tonywww.slashblade_sendims.client.flywheel.draconicevolution;

import com.brandon3055.draconicevolution.init.DEContent;
import dev.engine_room.flywheel.api.visualization.VisualizerRegistry;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class DraconicVisuals {
    private DraconicVisuals() {}

    public static void register(boolean enabled) {
        register(DEContent.TILE_CORE_STABILIZER.get(), enabled, StabilizerVisual::new, true);
        register(DEContent.TILE_ENERGY_PYLON.get(), enabled, PylonVisual::new, true);
        // Shell, beams and build guide stay with the renderer. EnergyCoreInnerMixin takes the inner core out of it.
        register(DEContent.TILE_STORAGE_CORE.get(), enabled, InnerCoreVisual::new, false);
    }

    private static <T extends BlockEntity> void register(BlockEntityType<T> type, boolean enabled,
                                                         SimpleBlockEntityVisualizer.Factory<T> factory, boolean whole) {
        if (enabled) SimpleBlockEntityVisualizer.builder(type).factory(factory).skipVanillaRender(be -> whole).apply();
        else VisualizerRegistry.setVisualizer(type, null);
    }
}
