package com.tonywww.slashblade_sendims.mixin.confluence.seed;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tonywww.slashblade_sendims.seed.SeedRules;
import com.tonywww.slashblade_sendims.seed.SeedTraps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "org.confluence.mod.common.event.game.entity.LivingEntityEvents", remap = false)
public abstract class DeathGrenadeMixin {
    @WrapOperation(method = "death", at = @At(value = "INVOKE",
            target = "Lorg/confluence/mod/common/worldgen/secret_seed/NoTraps;entityDropsGrenade(Lnet/minecraft/world/entity/LivingEntity;)V"))
    private static void sendims$grenade(LivingEntity dead, Operation<Void> original, LivingDeathEvent event) {
        if (dead.level() instanceof ServerLevel server && SeedRules.traps(server)) {
            SeedTraps.onDeath(server, dead, event.getSource());
        }
    }
}
