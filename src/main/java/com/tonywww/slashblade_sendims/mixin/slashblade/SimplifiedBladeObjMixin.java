package com.tonywww.slashblade_sendims.mixin.slashblade;

import com.tonywww.slashblade_sendims.client.SimplifiedBladeRendering;
import mods.flammpfeil.slashblade.client.renderer.model.obj.GroupObject;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = GroupObject.class, remap = false, priority = 1500)
public abstract class SimplifiedBladeObjMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void sendims$skipRemainingObjGeometry(CallbackInfo ci) {
        if (SimplifiedBladeRendering.enabled()) ci.cancel();
    }
}
