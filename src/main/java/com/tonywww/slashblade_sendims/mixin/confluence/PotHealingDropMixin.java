package com.tonywww.slashblade_sendims.mixin.confluence;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "org.confluence.mod.common.block.common.BasePotBlock", remap = false)
public abstract class PotHealingDropMixin {
    // The pot chooses a potion directly, bypassing loot tables. Continue to its normal fallback.
    @Inject(method = "dropHeal", at = @At("HEAD"), cancellable = true)
    private void sendims$skipPotions(ServerLevel level, Vec3 pos, CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(false);
    }
}
