package com.tonywww.slashblade_sendims.mixin.port.common;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import java.util.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;

@Pseudo
@Mixin(targets = {"dev.architectury.registry.registries.forge.RegistrarManagerImpl$RegistryProviderImpl$EventListener"}, remap = false, priority = 1000)
public abstract class RegistrarManagerImplRegistryProviderImplEventListenerMixin {
    @Unique private static final Set<Object> sdbf$early = Collections.synchronizedSet(new LinkedHashSet<>());

    @Redirect(method = "handleEventPost", at = @At(value = "INVOKE",
            target = "Lorg/apache/logging/log4j/Logger;warn(Ljava/lang/String;Ljava/lang/Object;)V"))
    private void sdbf$delayWarnings(Logger log, String msg, Object id) {
        sdbf$early.add(id);
    }

    @SubscribeEvent
    public void sdbf$afterRegistration(FMLLoadCompleteEvent event) {
        synchronized (sdbf$early) {
            if (sdbf$early.isEmpty()) return;
            sdbf$early.retainAll(RegistryListenersMixin.sdbf$pending().keySet());
            if (sdbf$early.isEmpty()) LogManager.getLogger("SDBF/Registry").info("All deferred registry listeners resolved");
            else LogManager.getLogger("SDBF/Registry").warn("Registry listeners still unresolved at load completion: {}", sdbf$early);
            sdbf$early.clear();
        }
    }
}
