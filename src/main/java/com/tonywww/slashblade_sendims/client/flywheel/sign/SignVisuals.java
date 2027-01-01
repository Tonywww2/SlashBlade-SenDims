package com.tonywww.slashblade_sendims.client.flywheel.sign;

import com.tonywww.slashblade_sendims.mixin.flywheelsign.SignTypeAccessor;
import dev.engine_room.flywheel.api.visualization.VisualizerRegistry;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.blockentity.HangingSignRenderer;
import net.minecraft.client.renderer.blockentity.SignRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.properties.WoodType;

public final class SignVisuals {
    // Never remove the BER from the section. Its text can change without a section rebuild.
    private static final SimpleBlockEntityVisualizer<BlockEntity> VISUALIZER =
            new SimpleBlockEntityVisualizer<>((context, entity, tick) -> entity instanceof SignBlockEntity sign
                    ? new SignVisual(context, sign, tick) : null, entity -> false);

    private SignVisuals() {}

    /** Client setup or option changes. Lightspeed may not have constructed any actual renderers yet. */
    public static void register(boolean enabled) {
        for (var type : BuiltInRegistries.BLOCK_ENTITY_TYPE) {
            var current = VisualizerRegistry.getVisualizer(type);
            if (!enabled) {
                if (current == VISUALIZER) VisualizerRegistry.setVisualizer(type, null);
            } else if (current == null && supportsSigns(type)) {
                VisualizerRegistry.setVisualizer(type, VISUALIZER);
            }
        }
    }

    private static boolean supportsSigns(BlockEntityType<?> type) {
        // Includes nonstandard ids such as confluence:announcement_box_entity and shared vanilla types.
        for (var block : ((SignTypeAccessor) type).sdbf$signCandidateBlocks()) {
            if (block instanceof SignBlock) return true;
        }
        return false;
    }

    static boolean owns(BlockEntity entity) {
        return VisualizerRegistry.getVisualizer(entity.getType()) == VISUALIZER;
    }

    public static boolean replaces(SignBlockEntity sign, SignRenderer renderer, WoodType wood, Model model, int light) {
        if (!owns(sign)) return false;
        if (renderer.getClass() == SignRenderer.class) {
            if (!(model instanceof SignRenderer.SignModel)) return false;
        } else if (renderer.getClass() == HangingSignRenderer.class) {
            if (!(model instanceof HangingSignRenderer.HangingSignModel)) return false;
        } else {
            return false;
        }
        return SignVisual.prepare(sign, renderer, wood, model, light);
    }
}
