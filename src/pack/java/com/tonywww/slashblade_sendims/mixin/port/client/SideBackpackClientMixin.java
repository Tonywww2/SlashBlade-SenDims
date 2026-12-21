package com.tonywww.slashblade_sendims.mixin.port.client;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;


@Pseudo
@Mixin(targets = {"com.locknar.backpacksidegui.client.SideBackpackClient"}, remap = false, priority = 1000)
public abstract class SideBackpackClientMixin {
    @Inject(method = "tryMenuDoubleClickTransfer", at = @At("HEAD"), cancellable = true)
    private static void sdbf$disable(CallbackInfoReturnable<Boolean> ci) {
        ci.setReturnValue(false);
    }
}
