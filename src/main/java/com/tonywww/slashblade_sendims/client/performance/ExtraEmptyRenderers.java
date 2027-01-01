package com.tonywww.slashblade_sendims.client.performance;

import ad_astra_giselle_addon.common.block.entity.IWorkingAreaBlockEntity;
import com.mojang.blaze3d.systems.RenderSystem;
import com.tonywww.slashblade_sendims.client.performance.empty.StorageOverlayFilter;
import com.tonywww.slashblade_sendims.mixin.empty.RedStringRendererAccessor;
import com.yungnickyoung.minecraft.yungscavebiomes.block.entity.SuspiciousAncientSandBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BrushableBlockRenderer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.fml.ModList;
import org.confluence.mod.common.block.functional.AbstractMechanicalBlock;
import org.confluence.terra_curio.client.handler.InformationHandler;
import vazkii.botania.common.block.block_entity.red_string.RedStringBlockEntity;

import java.util.function.Predicate;

/** Both entry points take the actual renderer returned by LazyRenderers.unwrap. */
public final class ExtraEmptyRenderers {
    private ExtraEmptyRenderers() {}

    /** Safe during section compilation, including synchronous builds on the render thread. */
    public static boolean alwaysEmpty(BlockEntityRenderer<?> renderer) {
        return renderer != null && ClientPerformanceOptions.skipEmptyRenderers
                && renderer.getClass().getName().equals(
                        "com.brandon3055.draconicevolution.client.render.tile.RenderTileCelestialManipulator")
                && Celestial.EMPTY;
    }

    private static final class Celestial {
        // Only the PoseStack overload is empty. Recheck its bridge before allowing a new DE version.
        static final boolean EMPTY = ModList.get().getModContainerById("draconicevolution")
                .map(mod -> "3.1.2.621".equals(mod.getModInfo().getVersion().toString())).orElse(false);
    }

    // Cache the rule for the exact renderer class, never the result for an entity or a player.
    // The lambdas defer optional mod references until their own renderer is in use.
    private static final ClassValue<Predicate<BlockEntity>> FRAME_FILTERS = new ClassValue<>() {
        @Override
        protected Predicate<BlockEntity> computeValue(Class<?> renderer) {
            if (renderer == BrushableBlockRenderer.class) return ExtraEmptyRenderers::emptyBrush;
            return switch (renderer.getName()) {
                case "com.yungnickyoung.minecraft.yungscavebiomes.client.render.SuspiciousAncientSandBlockRenderer" ->
                        be -> AncientSand.empty(be);
                case "vazkii.botania.client.render.block_entity.RedStringBlockEntityRenderer" ->
                        be -> RedString.empty(be);
                case "ad_astra_giselle_addon.client.renderer.blockentity.WorkingAreaBlockEntityRenderer" ->
                        be -> WorkingArea.empty(be);
                case "org.confluence.mod.client.renderer.block.MechanicalBlockRenderer" ->
                        be -> Mechanical.empty(be);
                case "net.p3pp3rf1y.sophisticatedstorage.client.render.SimpleMaterialOverlayRenderer" ->
                        be -> StorageOverlayFilter.emptyOverlay(be);
                case "net.p3pp3rf1y.sophisticatedstorage.client.render.ControllerRenderer" ->
                        be -> StorageOverlayFilter.emptyController(be);
                default -> null;
            };
        }
    };

    /** World draw only. Never use this in getRenderer, shouldRenderOffScreen or a section builder. */
    public static boolean drawsNothingThisFrame(BlockEntityRenderer<?> renderer, BlockEntity be) {
        if (renderer == null || !ClientPerformanceOptions.skipEmptyRenderers) return false;
        var filter = FRAME_FILTERS.get(renderer.getClass());
        if (filter == null || !RenderSystem.isOnRenderThread() || be == null
                || be.getLevel() == null || be.getLevel() != Minecraft.getInstance().level) return false;
        try {
            return filter.test(be);
        } catch (RuntimeException | LinkageError unavailable) {
            // A changed mod API or incomplete client state must leave the original draw in control.
            return false;
        }
    }

    private static boolean emptyBrush(BlockEntity be) {
        // Also covers the TofuCraft and Bumblezone subclasses using the vanilla renderer.
        return be instanceof BrushableBlockEntity brush
                && (undisturbed(brush) || brush.getHitDirection() == null || brush.getItem().isEmpty());
    }

    private static boolean undisturbed(BlockEntity be) {
        var state = be.getBlockState();
        return state.hasProperty(BlockStateProperties.DUSTED) && state.getValue(BlockStateProperties.DUSTED) <= 0;
    }

    private static final class AncientSand {
        static boolean empty(BlockEntity be) {
            return be instanceof SuspiciousAncientSandBlockEntity sand
                    && (undisturbed(sand) || sand.getHitDirection() == null || sand.getItem().isEmpty());
        }
    }

    private static final class RedString {
        static boolean empty(BlockEntity be) {
            // Botania keeps rendering during the ten-tick fade after putting the wand away.
            return be instanceof RedStringBlockEntity string
                    && (RedStringRendererAccessor.sdbf$transparency() <= 0 || string.getBinding() == null);
        }
    }

    private static final class WorkingArea {
        static boolean empty(BlockEntity be) {
            return be instanceof IWorkingAreaBlockEntity area && !area.isWorkingAreaVisible();
        }
    }

    private static final class Mechanical {
        static boolean empty(BlockEntity be) {
            // The world renderer's shouldRender gates the wire pass. Keep its distance check when active.
            return be instanceof AbstractMechanicalBlock.BEntity mechanical
                    && (!InformationHandler.hasMechanicalView() || mechanical.getConnectedPoses().isEmpty());
        }
    }
}
