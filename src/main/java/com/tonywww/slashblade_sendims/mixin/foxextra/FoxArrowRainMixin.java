package com.tonywww.slashblade_sendims.mixin.foxextra;

import com.dinzeer.legendreliclib.lib.compat.slashblade.entity.swordrain.BaseSwordRainEntity;
import com.tonywww.slashblade_sendims.utils.SummonedSwordCombat;
import mods.flammpfeil.slashblade.ability.StunManager;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = BaseSwordRainEntity.class, remap = false)
public abstract class FoxArrowRainMixin {
    @Redirect(method = {"onHitEntity", "m_5790_"}, at = @At(value = "INVOKE",
            target = "Lmods/flammpfeil/slashblade/ability/StunManager;setStun(Lnet/minecraft/world/entity/LivingEntity;)V"), require = 1)
    private void sendims$skipStunBeforeFoxArrowDamage(LivingEntity target) {
        if (!SummonedSwordCombat.isFoxArrow((BaseSwordRainEntity) (Object) this)) {
            StunManager.setStun(target);
        }
    }
}
