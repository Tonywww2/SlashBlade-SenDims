package com.tonywww.slashblade_sendims.mixin.port.server;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraft.server.level.ServerLevel;

@Pseudo
@Mixin(targets = {"de.melanx.skyblockbuilder.EventListener"}, remap = false, priority = 1000)
public abstract class EventListenerMixin {
    @Inject(method = "onEntityJoinLevel", at = @At("HEAD"), cancellable = true)
    private static void sdbf$serverLightning(EntityJoinLevelEvent event, CallbackInfo ci) {
        if (!(event.getLevel() instanceof ServerLevel)) ci.cancel();
    }
}
