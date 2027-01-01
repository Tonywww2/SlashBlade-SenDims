package com.tonywww.slashblade_sendims.client.performance;

import appeng.blockentity.networking.CableBusBlockEntity;
import me.desht.pneumaticcraft.common.block.entity.PressureTubeBlockEntity;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.ModList;
import org.cyclops.integrateddynamics.core.blockentity.BlockEntityMultipartTicking;

import java.util.function.Predicate;

/**
 * Every cable, cable bus and pressure tube has a renderer, but only a few carry a part that uses it. Reporting no
 * renderer for the others keeps them out of their section's block entity list, so they cost nothing per frame.
 * All three mods rebuild the section when a part comes or goes, and that asks again.
 */
public final class EmptyRenderers {
    // Keyed by the renderer, so a type whose renderer another mod has replaced is left alone.
    // Each nested class links against its mod, and that mod's renderer existing means the mod is there.
    private static final ClassValue<Predicate<BlockEntity>> EMPTY = new ClassValue<>() {
        @Override
        protected Predicate<BlockEntity> computeValue(Class<?> renderer) {
            return switch (renderer.getName()) {
                case "appeng.blockentity.networking.CableBusTESR" -> be -> CableBus.empty(be);
                case "org.cyclops.integrateddynamics.client.render.blockentity.RenderCable" -> be -> Cable.empty(be);
                case "me.desht.pneumaticcraft.client.render.blockentity.PressureTubeModuleRenderer" -> be -> Tube.empty(be);
                default -> null;
            };
        }
    };

    private EmptyRenderers() {}

    public static void init() {
        if (ModList.get().isLoaded("pneumaticcraft")) MinecraftForge.EVENT_BUS.addListener(TubeModulePreview::render);
    }

    /** Takes the real renderer, see {@link LazyRenderers}. Also called by section builders on worker threads. */
    public static boolean drawsNothing(BlockEntityRenderer<?> renderer, BlockEntity blockEntity) {
        if (renderer == null || !ClientPerformanceOptions.skipEmptyRenderers) return false;
        var empty = EMPTY.get(renderer.getClass());
        if (empty == null) return false;
        try {
            return empty.test(blockEntity);
        } catch (RuntimeException partsChanging) {
            return false;
        }
    }

    private static final class CableBus {
        static boolean empty(BlockEntity be) {
            return !((CableBusBlockEntity) be).getCableBus().isRequiresDynamicRender();
        }
    }

    private static final class Cable {
        static boolean empty(BlockEntity be) {
            return !CableOverlayFilter.hasOverlay(((BlockEntityMultipartTicking) be).getPartContainer());
        }
    }

    private static final class Tube {
        static boolean empty(BlockEntity be) {
            return ((PressureTubeBlockEntity) be).tubeModules().findAny().isEmpty();
        }
    }
}
