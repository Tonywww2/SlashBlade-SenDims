package com.tonywww.slashblade_sendims.mixin.flywheelflora;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.flywheel.SdbfVisuals;
import com.tonywww.slashblade_sendims.client.flywheel.flora.FloraVisuals;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import vazkii.botania.client.render.block_entity.PetalApothecaryBlockEntityRenderer;
import vazkii.botania.common.block.block_entity.PetalApothecaryBlockEntity;

@Mixin(value = PetalApothecaryBlockEntityRenderer.class, remap = false)
abstract class PetalApothecaryMixin {

    @ModifyExpressionValue(method = "render(Lvazkii/botania/common/block/block_entity/PetalApothecaryBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At(value = "INVOKE", target = "Lvazkii/botania/common/block/block_entity/PetalApothecaryBlockEntity;inventorySize()I"),
            remap = false, require = 1)
    private int sdbf$visibleIngredients(int size, PetalApothecaryBlockEntity tile, float delta, PoseStack pose,
                                        MultiBufferSource buffers, int light, int overlay) {
        // This loop only counts the contiguous ingredients. Leave the fluid surface and biome colour alone.
        return tile.hasLevel() && RenderSystem.isOnRenderThread() && SdbfVisuals.draws(tile)
                && FloraVisuals.petals(tile, overlay) ? 0 : size;
    }
}
