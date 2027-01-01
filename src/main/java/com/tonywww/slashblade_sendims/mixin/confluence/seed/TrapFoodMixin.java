package com.tonywww.slashblade_sendims.mixin.confluence.seed;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tonywww.slashblade_sendims.seed.SeedTraps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.confluence.mod.common.worldgen.secret_seed.SecretSeed;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "org.confluence.mod.common.item.food.BaseFoodItem", remap = false)
public abstract class TrapFoodMixin {
    // The call is inside CHERRY's server-only branch. Let the normal finish callback and nutrition run.
    @WrapOperation(method = "m_5922_", at = @At(value = "INVOKE",
            target = "Lorg/confluence/mod/common/worldgen/secret_seed/SecretSeed;match(Lnet/minecraft/server/level/ServerLevel;)Z"))
    private boolean sendims$cherry(SecretSeed seed, ServerLevel server, Operation<Boolean> original,
                                   ItemStack food, Level level, LivingEntity eater) {
        if (original.call(seed, server) && eater instanceof ServerPlayer player) {
            if (server.random.nextFloat() < .15F) {
                SeedTraps.blast(server, player.position(), 2.5F, player, "cherry", .08F);
            } else {
                player.getFoodData().eat(2, 0F);
            }
        }
        return false;
    }
}
