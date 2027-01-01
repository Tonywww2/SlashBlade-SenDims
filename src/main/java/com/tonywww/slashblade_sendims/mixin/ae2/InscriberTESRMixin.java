package com.tonywww.slashblade_sendims.mixin.ae2;

import appeng.blockentity.misc.InscriberBlockEntity;
import appeng.client.render.tesr.InscriberTESR;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.flywheel.SdbfVisuals;
import com.tonywww.slashblade_sendims.client.flywheel.ae2.InscriberVisual;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = InscriberTESR.class, remap = false)
abstract class InscriberTESRMixin {
    @Inject(method = "render(Lappeng/blockentity/misc/InscriberBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At("HEAD"), cancellable = true)
    private void sdbf$renderPress(InscriberBlockEntity press, float tick, PoseStack pose,
                                  MultiBufferSource buffers, int light, int overlay, CallbackInfo ci) {
        if (SdbfVisuals.draws(press) && InscriberVisual.replaces(press)) ci.cancel();
    }
}
