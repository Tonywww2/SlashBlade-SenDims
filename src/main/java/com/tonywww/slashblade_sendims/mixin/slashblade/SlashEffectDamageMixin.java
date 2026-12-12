package com.tonywww.slashblade_sendims.mixin.slashblade;

import mods.flammpfeil.slashblade.entity.EntitySlashEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = EntitySlashEffect.class, remap = false)
public abstract class SlashEffectDamageMixin {
    @ModifyVariable(method = "setDamage(D)V", at = @At("HEAD"), argsOnly = true)
    private double sendims$addSlashDamage(double damage) {
        return damage + 0.25D;
    }
}
