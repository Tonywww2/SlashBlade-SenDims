package com.tonywww.slashblade_sendims.mixin.achievements;

import com.tonywww.slashblade_sendims.api.achievement.AchievementObservations;
import igentuman.nc.block.fusion.entity.FusionCoreBE;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = FusionCoreBE.class, remap = false)
public abstract class FusionCoreAchievementMixin {
    @Inject(method = "tickServer", at = @At("RETURN"))
    private void sendims$reportFusion(CallbackInfo ci) {
        FusionCoreBE core = (FusionCoreBE) (Object) this;
        if (core.isRunning() && AchievementObservations.isMachinePending(core) && core.getMultiblock().isFormed()) {
            AchievementObservations.machineStarted(core, "fusion_running");
        }
    }
}
