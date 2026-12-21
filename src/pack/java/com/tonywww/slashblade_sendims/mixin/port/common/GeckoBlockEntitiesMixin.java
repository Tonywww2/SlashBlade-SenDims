package com.tonywww.slashblade_sendims.mixin.port.common;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import software.bernie.geckolib.core.animatable.GeoAnimatable;

@Pseudo
@Mixin(targets = {"org.confluence.mod.common.block.functional.crafting.AltarBlock$BEntity", "org.confluence.mod.common.block.functional.SafeBlock$BEntity"}, remap = false, priority = 1000)
public abstract class GeckoBlockEntitiesMixin {
    @Redirect(method = "<init>", at = @At(value = "INVOKE", target = "Lsoftware/bernie/geckolib/animatable/SingletonGeoAnimatable;registerSyncedAnimatable(Lsoftware/bernie/geckolib/core/animatable/GeoAnimatable;)V"))
    private void sdbf$skipPerBlockRegistration(GeoAnimatable instance) {
        // A per-position block entity is not a synced singleton.
    }
}
