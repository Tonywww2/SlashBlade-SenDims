package com.tonywww.slashblade_sendims.mixin.confluence.seed;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tonywww.slashblade_sendims.seed.BoulderRules;
import com.tonywww.slashblade_sendims.seed.SeedRules;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import org.confluence.mod.util.TrapDamageHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "org.confluence.mod.common.entity.projectile.boulder.BoulderEntity", remap = false)
public abstract class BoulderImpactMixin {
    // Preserve the original hit history, block collision, and non-player damage.
    @WrapOperation(method = "m_5790_", require = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;m_6469_(Lnet/minecraft/world/damagesource/DamageSource;F)Z"))
    private boolean sendims$damage(Entity victim, DamageSource source, float originalDamage, Operation<Boolean> original) {
        if (victim instanceof ServerPlayer player) {
            Entity stone = (Entity) (Object) this;
            if (SeedRules.boulders(player.level())) {
                float base = stone.getPersistentData().getBoolean(BoulderRules.MINED)
                        ? 10 + 0.4f * player.getMaxHealth() : 20 + 0.5f * player.getMaxHealth();
                return SeedRules.hurt(player, "boulder", TrapDamageHelper.applyDeadMansSweaterReduction(player, base), source);
            }
            if (SeedRules.zenith(player.level()) && stone.getPersistentData().getBoolean(BoulderRules.RAIN)) {
                return SeedRules.hurt(player, "rain",
                        TrapDamageHelper.applyDeadMansSweaterReduction(player, 0.12f * player.getMaxHealth()), source);
            }
        }
        return original.call(victim, source, originalDamage);
    }
}
