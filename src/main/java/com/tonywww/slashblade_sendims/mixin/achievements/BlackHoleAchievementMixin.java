package com.tonywww.slashblade_sendims.mixin.achievements;

import com.tonywww.slashblade_sendims.api.achievement.AchievementObservations;
import igentuman.nc.block.kugelblitz.entity.ChamberTerminalBE;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ChamberTerminalBE.class, remap = false)
public abstract class BlackHoleAchievementMixin {
    @Inject(method = "handleBlackHole", at = @At(value = "FIELD",
            target = "Ligentuman/nc/block/kugelblitz/entity/ChamberTerminalBE;gotLaserBurst:Z",
            opcode = Opcodes.PUTFIELD, shift = At.Shift.AFTER))
    private void sendims$reportBlackHole(CallbackInfo ci) {
        ChamberTerminalBE terminal = (ChamberTerminalBE) (Object) this;
        if (terminal.hasBlackhole() && terminal.getMultiblock().isFormed()) {
            AchievementObservations.machineStarted(terminal, "black_hole_created");
        }
    }
}
