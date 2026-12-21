package com.tonywww.slashblade_sendims.mixin.port.common;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.world.entity.MobCategory;

@Pseudo
@Mixin(targets = {"baguchan.bagusmob.registry.ModEntityRegistry"}, remap = false, priority = 1000)
public abstract class ModEntityRegistryMixin {
    @Redirect(method = "lambda$static$6", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/MobCategory;MONSTER:Lnet/minecraft/world/entity/MobCategory;"))
    private static MobCategory sdbf$slashAir() {
        return MobCategory.MISC;
    }
}
