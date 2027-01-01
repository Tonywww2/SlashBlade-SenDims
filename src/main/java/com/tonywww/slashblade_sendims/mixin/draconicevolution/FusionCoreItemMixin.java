package com.tonywww.slashblade_sendims.mixin.draconicevolution;

import com.brandon3055.draconicevolution.blocks.tileentity.TileFusionCraftingCore;
import com.brandon3055.draconicevolution.client.render.tile.RenderTileFusionCraftingCore;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.flywheel.SdbfVisuals;
import com.tonywww.slashblade_sendims.client.flywheel.draconicevolution.DraconicItemVisuals;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = RenderTileFusionCraftingCore.class, remap = false)
public abstract class FusionCoreItemMixin {
    @Inject(method = "renderContent", at = @At("HEAD"), cancellable = true)
    private void sdbf$skipDisplayedItem(TileFusionCraftingCore tile, float partialTick, PoseStack pose,
                                       MultiBufferSource buffers, int light, int overlay, CallbackInfo ci) {
        if (SdbfVisuals.draws(tile) && DraconicItemVisuals.shows(tile, 0, DraconicItemVisuals.coreStack(tile))) ci.cancel();
    }
}
