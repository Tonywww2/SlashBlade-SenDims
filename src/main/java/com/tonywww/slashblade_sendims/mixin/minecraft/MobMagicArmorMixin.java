package com.tonywww.slashblade_sendims.mixin.minecraft;

import com.tonywww.slashblade_sendims.events.AttributeEventListener;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class MobMagicArmorMixin {
    // Only skip armor here. Shields, enchantments, effects, absorption and damage events
    // still run at their native stages, without changing the damage type seen by other mods.
    @Inject(method = "getDamageAfterArmorAbsorb", at = @At("HEAD"), cancellable = true)
    private void sendims$mobSpellDamage(DamageSource source, float amount, CallbackInfoReturnable<Float> cir) {
        if (AttributeEventListener.bypassMobArmor((LivingEntity) (Object) this, source)) {
            cir.setReturnValue(amount);
        }
    }
}
