package com.tonywww.slashblade_sendims.mixin.confluence.seed;

import com.tonywww.slashblade_sendims.seed.SeedRules;
import com.tonywww.slashblade_sendims.seed.SeedSurvival;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "org.confluence.mod.common.worldgen.secret_seed.TheConstant", remap = false)
public abstract class ConstantMixin {
    @Inject(method = "applyAttackDamage", at = @At("HEAD"), cancellable = true)
    private static void sendims$hungerPower(ServerPlayer player, float damage, CallbackInfoReturnable<Float> cir) {
        if (!SeedRules.constant(player.level())) return;
        int food = player.getFoodData().getFoodLevel();
        cir.setReturnValue(damage * (food >= 14 ? 1F : food >= 7 ? .9F : .8F));
    }

    @Inject(method = "applyDarkness", at = @At("HEAD"), cancellable = true)
    private static void sendims$survivalTick(ServerPlayer player, ServerLevel level, long time, CallbackInfo ci) {
        if (!SeedRules.constant(level)) return;
        SeedSurvival.constantTick(player, level);
        ci.cancel();
    }

    @Inject(method = "instantlyDieWhenHasNoFoodLevel", at = @At("HEAD"), cancellable = true)
    private static void sendims$noInstantDeath(ServerPlayer player, CallbackInfo ci) {
        if (SeedRules.constant(player.level())) ci.cancel();
    }
}
