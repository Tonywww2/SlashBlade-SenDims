package com.tonywww.slashblade_sendims.mixin.ggtu;

import com.tonywww.slashblade_sendims.client.performance.OpalFrameLighting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.maxim.resolutionscaler.render.FrameGenerator", remap = false)
abstract class FrameGeneratorMixin {
    @Inject(method = {"captureWorld", "captureSimple"}, at = @At("HEAD"))
    private static void sendims$includeColoredLight(CallbackInfo ci) {
        OpalFrameLighting.beforeWorldCopy();
    }
}
