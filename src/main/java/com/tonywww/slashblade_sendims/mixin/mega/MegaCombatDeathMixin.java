package com.tonywww.slashblade_sendims.mixin.mega;

import com.github.L_Ender.cataclysm.entity.etc.Animation_Monsters;
import com.tonywww.slashblade_sendims.worldgen.mega.MegaCombatHooks;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.unusual.block_factorys_bosses.entity.boss.AbstractBossEntity;
import org.confluence.mod.common.entity.boss.QueenBee;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Cataclysm implements die itself. Helvar awards advancements after super.die and QueenBee
 * separately writes KillBoard and treasure bags. Cancel before entering any of those bodies.
 */
@Mixin(value = {LivingEntity.class, Animation_Monsters.class, AbstractBossEntity.class, QueenBee.class}, remap = false)
public abstract class MegaCombatDeathMixin {
    @Inject(method = "m_6667_(Lnet/minecraft/world/damagesource/DamageSource;)V",
            at = @At("HEAD"), cancellable = true, remap = false)
    private void sdbf$arenaDeath(DamageSource source, CallbackInfo ci) {
        if (MegaCombatHooks.die((LivingEntity) (Object) this, source)) ci.cancel();
    }
}
