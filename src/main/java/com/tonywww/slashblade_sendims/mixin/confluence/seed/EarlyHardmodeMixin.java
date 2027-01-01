package com.tonywww.slashblade_sendims.mixin.confluence.seed;

import com.tonywww.slashblade_sendims.seed.EarlyInvasion;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "org.confluence.mod.common.worldgen.secret_seed.TooEasy", remap = false)
public abstract class EarlyHardmodeMixin {
    // This is only the login timer. The real Wall/Mountain kill path calls ModUtils directly.
    @Inject(method = "setToHardmode", at = @At("HEAD"), cancellable = true)
    private static void sendims$startScouts(MinecraftServer server, CallbackInfo ci) {
        if (EarlyInvasion.onLogin(server)) ci.cancel();
    }
}
