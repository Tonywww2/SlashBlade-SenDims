package com.tonywww.slashblade_sendims.mixin.flywheelshowcase;

import com.brandon3055.draconicevolution.blocks.tileentity.TileDislocatorPedestal;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.flywheel.SdbfVisuals;
import com.tonywww.slashblade_sendims.client.flywheel.showcase.ShowcaseVisuals;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.brandon3055.draconicevolution.client.render.tile.RenderTileDislocatorPedestal", remap = false)
abstract class DislocatorPedestalRendererMixin {
    // Keep the pedestal quads, batch flush and the original name/target display.
    @WrapWithCondition(method = "render(Lcom/brandon3055/draconicevolution/blocks/tileentity/TileDislocatorPedestal;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/ItemRenderer;m_269128_(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;IILcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/level/Level;I)V"),
            remap = false, require = 1)
    private boolean sdbf$renderDislocator(ItemRenderer renderer, ItemStack stack, ItemDisplayContext display,
                                          int light, int overlay, PoseStack pose, MultiBufferSource buffers,
                                          Level level, int seed, TileDislocatorPedestal owner) {
        return !SdbfVisuals.draws(owner) || !ShowcaseVisuals.replaces(owner, overlay, null);
    }
}
