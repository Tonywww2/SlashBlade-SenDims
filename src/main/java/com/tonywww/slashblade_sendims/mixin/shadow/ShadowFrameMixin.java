package com.tonywww.slashblade_sendims.mixin.shadow;

import com.tonywww.slashblade_sendims.client.performance.ShadowFrame;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.shadows.ShadowRenderer", remap = false)
public abstract class ShadowFrameMixin {
    // Only tag a real update, after the disabled/zero-distance early return.
    @Inject(method = "renderShadows", at = @At(value = "CONSTANT", args = "stringValue=build blockentities"), require = 0)
    private void sdbf$markShadowUpdate(CallbackInfo ci) {
        ShadowFrame.rendered = true;
    }
}
