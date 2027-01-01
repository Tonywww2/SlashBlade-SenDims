package com.tonywww.slashblade_sendims.mixin.draconicevolution;

import com.brandon3055.draconicevolution.blocks.tileentity.TileFusionCraftingInjector;
import com.brandon3055.draconicevolution.client.render.tile.RenderTileCraftingInjector;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.flywheel.SdbfVisuals;
import com.tonywww.slashblade_sendims.client.flywheel.draconicevolution.DraconicItemVisuals;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = RenderTileCraftingInjector.class, remap = false)
public abstract class CraftingInjectorItemMixin {
    @Inject(method = "render(Lcom/brandon3055/draconicevolution/blocks/tileentity/TileFusionCraftingInjector;F"
            + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V", at = @At("HEAD"), cancellable = true)
    private void sdbf$skipDisplayedItem(TileFusionCraftingInjector tile, float partialTick, PoseStack pose,
                                       MultiBufferSource buffers, int light, int overlay, CallbackInfo ci) {
        if (SdbfVisuals.draws(tile) && DraconicItemVisuals.showsInjector(tile)) ci.cancel();
    }
}
