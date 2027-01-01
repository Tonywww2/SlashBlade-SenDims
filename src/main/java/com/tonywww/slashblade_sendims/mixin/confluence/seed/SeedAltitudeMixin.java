package com.tonywww.slashblade_sendims.mixin.confluence.seed;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tonywww.slashblade_sendims.seed.SeedRules;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "org.confluence.mod.util.AchievementUtils", remap = false)
public abstract class SeedAltitudeMixin {
    // Keep the achievement and the standalone FTW brain mechanic. Never intercept real void damage.
    @WrapOperation(method = "myPeopleNeedMe", require = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerPlayer;m_6469_(Lnet/minecraft/world/damagesource/DamageSource;F)Z"))
    private static boolean sendims$protectAltitude(ServerPlayer player, DamageSource source, float amount, Operation<Boolean> original) {
        return !SeedRules.underground(player.level()) && original.call(player, source, amount);
    }
}
