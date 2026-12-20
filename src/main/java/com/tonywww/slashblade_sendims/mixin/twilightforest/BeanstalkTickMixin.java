package com.tonywww.slashblade_sendims.mixin.twilightforest;

import com.tonywww.slashblade_sendims.client.performance.BeanstalkPresence;
import net.minecraftforge.event.TickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "twilightforest.client.TFClientEvents", remap = false)
abstract class BeanstalkTickMixin {
    // The final block in TF 4.3.2508's tick builds the nine-chunk rumble set.
    // Pause, first-person settings, weather, aurora and bug animation all run before this point.
    @Inject(method = "clientTick", at = @At(value = "NEW", target = "java/util/HashSet"),
            cancellable = true, require = 1, allow = 1)
    private static void sdbf$skipEmptyRumble(TickEvent.ClientTickEvent event, CallbackInfo ci) {
        if (!BeanstalkPresence.nearby()) ci.cancel();
    }
}
