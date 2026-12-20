package com.tonywww.slashblade_sendims.mixin.shadow;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.performance.DistantShadow;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "com.brandon3055.draconicevolution.client.render.tile.RenderTilePlacedItem", remap = false)
abstract class PlacedItemShadowMixin {
    // RenderTilePlacedItem has already positioned each slot, including tool mode and item rotation.
    @Redirect(method = "render", at = @At(value = "INVOKE", remap = true,
            target = "Lnet/minecraft/client/renderer/entity/ItemRenderer;renderStatic(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;IILcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/level/Level;I)V"))
    private void sdbf$display(ItemRenderer renderer, ItemStack stack, ItemDisplayContext context, int light,
                               int overlay, PoseStack pose, MultiBufferSource buffers, Level level, int seed,
                               @Coerce BlockEntity tile, float tick, PoseStack outerPose, MultiBufferSource outerBuffers,
                               int outerLight, int outerOverlay) {
        if (DistantShadow.use(tile) && DistantShadow.isPlate(stack)) {
            DistantShadow.plate(pose, buffers, light);
            return;
        }
        renderer.renderStatic(stack, context, light, overlay, pose, buffers, level, seed);
    }
}
