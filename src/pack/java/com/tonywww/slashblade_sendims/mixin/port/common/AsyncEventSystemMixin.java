package com.tonywww.slashblade_sendims.mixin.port.common;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;


@Pseudo
@Mixin(targets = {"cn.star.star_optimized.AsyncEventSystem"}, remap = false, priority = 1000)
public abstract class AsyncEventSystemMixin {
    @ModifyArg(method = "registerCommonAsyncEvents", at = @At(value = "INVOKE",
            target = "Lcn/star/star_optimized/AsyncEventSystem;registerEvents([Ljava/lang/String;Z)V"), index = 0, require = 2)
    private static String[] sdbf$forgeEvents(String[] names) {
        var events = new java.util.ArrayList<>(java.util.Arrays.asList(names));
        events.remove("net.minecraftforge.event.network.CustomPayloadEvent");
        java.util.Collections.replaceAll(events, "net.minecraftforge.event.level.LevelTickEvent",
                "net.minecraftforge.event.TickEvent$LevelTickEvent");
        return events.toArray(String[]::new);
    }
}
