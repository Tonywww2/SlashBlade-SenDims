package com.tonywww.slashblade_sendims.mixin.confluence.seed;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tonywww.slashblade_sendims.seed.SeedRules;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "org.confluence.mod.common.entity.FallingStarItemEntity", remap = false)
public abstract class NaturalStarMixin {
    @WrapOperation(method = "m_8119_", require = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;m_6469_(Lnet/minecraft/world/damagesource/DamageSource;F)Z"))
    private boolean sendims$fallingStar(Entity victim, DamageSource source, float amount, Operation<Boolean> original) {
        if (victim instanceof ServerPlayer player && SeedRules.underground(player.level())) {
            return SeedRules.hurt(player, "star", Math.min(amount, player.getMaxHealth() * 0.12f), source);
        }
        return original.call(victim, source, amount);
    }
}
