package com.tonywww.slashblade_sendims.mixin.port.server;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;


@Pseudo
@Mixin(targets = {"com.riichimahjongforge.gimmicks.EndermanCarriesMahjongTile"}, remap = false, priority = 1000)
public abstract class EndermanCarriesMahjongTileMixin {
    @Inject(method = "onEndermanFinalizeSpawn", at = @At("HEAD"), cancellable = true)
    private static void sdbf$disable(CallbackInfo ci) {
        ci.cancel();
    }
}
