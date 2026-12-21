package com.tonywww.slashblade_sendims.mixin.port.common;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;


@Pseudo
@Mixin(targets = {"dev.architectury.registry.registries.forge.RegistrarManagerImpl"}, remap = false, priority = 1000)
public interface RegistryListenersMixin {
    @org.spongepowered.asm.mixin.gen.Accessor("LISTENERS")
    static com.google.common.collect.Multimap<?, ?> sdbf$pending() { throw new AssertionError(); }
}
