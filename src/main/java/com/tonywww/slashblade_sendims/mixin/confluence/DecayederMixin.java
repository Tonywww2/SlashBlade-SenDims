package com.tonywww.slashblade_sendims.mixin.confluence;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 腐化者第二次命中时不再召唤噬魂怪；伤害和魔念效果保持 Confluence 原样。
 */
@Pseudo
@Mixin(targets = "org.confluence.mod.common.entity.monster.Decayeder", remap = false)
public abstract class DecayederMixin {
    @Redirect(
            method = "onDamageDealt(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/damagesource/DamageSource;)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/EntityType;m_20615_(Lnet/minecraft/world/level/Level;)Lnet/minecraft/world/entity/Entity;"),
            remap = false)
    private Entity sendims$skipEaterOfSouls(EntityType<?> type, Level level) {
        return null;
    }
}
