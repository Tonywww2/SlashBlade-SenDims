package com.tonywww.slashblade_sendims.mixin.slashblade;

import com.tonywww.slashblade_sendims.registeries.SBSDMobEffects;
import mods.flammpfeil.slashblade.ability.StunManager;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = StunManager.class, remap = false)
public abstract class SlashBladeStunMixin {
    @Inject(method = "setStun(Lnet/minecraft/world/entity/LivingEntity;J)V", at = @At("HEAD"), cancellable = true)
    private static void sendims$slowInsteadOfStun(LivingEntity target, long duration, CallbackInfo ci) {
        if (!target.level().isClientSide) {
            target.addEffect(new MobEffectInstance(SBSDMobEffects.BLADE_SLOWDOWN.get(), 100, 3));
        }
        ci.cancel();
    }
}
