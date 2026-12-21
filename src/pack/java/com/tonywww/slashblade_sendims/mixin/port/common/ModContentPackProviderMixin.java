package com.tonywww.slashblade_sendims.mixin.port.common;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import org.apache.logging.log4j.Logger;

@Pseudo
@Mixin(targets = {"com.whisent.kubeloader.impl.mod.ModContentPackProvider"}, remap = false, priority = 1000)
public abstract class ModContentPackProviderMixin {
    @Redirect(method = "scanSingle", at = @At(value = "INVOKE", target = "Lorg/apache/logging/log4j/Logger;warn(Ljava/lang/String;Ljava/lang/Object;)V"))
    private void sdbf$optionalPack(Logger log, String message, Object id) {
        log.debug(message, id);
    }
}
