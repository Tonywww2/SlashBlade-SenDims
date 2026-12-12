package com.tonywww.slashblade_sendims.mixin.slashblade;

import com.tonywww.slashblade_sendims.registeries.SBSDMobEffects;
import com.tonywww.slashblade_sendims.utils.SummonedSwordCombat;
import com.tonywww.slashblade_sendims.yakuman.YakumanStun;
import mods.flammpfeil.slashblade.ability.StunManager;
import mods.flammpfeil.slashblade.entity.EntityAbstractSummonedSword;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(EntityAbstractSummonedSword.class)
public abstract class SummonedSwordHitMixin {
    @ModifyArg(method = "onHitEntity", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"), index = 1)
    private float sendims$useUnroundedDamage(float original) {
        return SummonedSwordCombat.scaleStandardDamage((EntityAbstractSummonedSword) (Object) this, original);
    }

    @Redirect(method = "onHitEntity", at = @At(value = "INVOKE",
            target = "Lmods/flammpfeil/slashblade/ability/StunManager;setStun(Lnet/minecraft/world/entity/LivingEntity;)V", remap = false))
    private void sendims$applyFoxArrowHit(LivingEntity target) {
        if (!SummonedSwordCombat.isFoxArrow((EntityAbstractSummonedSword) (Object) this)) {
            StunManager.setStun(target);
        } else if (!target.level().isClientSide()) {
            target.addEffect(new MobEffectInstance(SBSDMobEffects.BLADE_SLOWDOWN.get(), 20, 7));
            YakumanStun.apply(target, 1);
        }
    }
}
