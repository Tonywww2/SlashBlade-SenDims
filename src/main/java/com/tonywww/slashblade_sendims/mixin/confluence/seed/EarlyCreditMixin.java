package com.tonywww.slashblade_sendims.mixin.confluence.seed;

import com.tonywww.slashblade_sendims.seed.EarlyInvasion;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(LivingEntity.class)
public abstract class EarlyCreditMixin {
    @ModifyArg(method = "die", index = 0, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/LivingEntity;awardKillScore(Lnet/minecraft/world/entity/Entity;ILnet/minecraft/world/damagesource/DamageSource;)V"))
    private Entity sendims$nativeKill(Entity target) {
        return EarlyInvasion.killCredit(target);
    }
}
