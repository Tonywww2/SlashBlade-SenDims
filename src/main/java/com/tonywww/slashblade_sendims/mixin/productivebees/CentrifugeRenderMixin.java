package com.tonywww.slashblade_sendims.mixin.productivebees;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.flywheel.SdbfVisuals;
import com.tonywww.slashblade_sendims.client.flywheel.productivebees.BeeVisual;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "cy.jdkdigital.productivebees.client.render.block.CentrifugeBlockEntityRenderer", remap = false)
abstract class CentrifugeRenderMixin {
    @Inject(method = "render(Lcy/jdkdigital/productivebees/common/block/entity/CentrifugeBlockEntity;F"
            + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At("HEAD"), cancellable = true)
    private void sendims$drawCombs(@Coerce BlockEntity tile, float partialTick, PoseStack pose,
                                   MultiBufferSource buffers, int light, int overlay, CallbackInfo ci) {
        if (SdbfVisuals.draws(tile) && BeeVisual.replaces(tile)) ci.cancel();
    }
}
