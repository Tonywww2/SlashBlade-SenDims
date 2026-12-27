package com.tonywww.slashblade_sendims.mixin.hpslib;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** HPSLib 1.8.0 每 0.5 秒在主线程查一遍配置文件有没有改动，磁盘忙时会卡住一帧。改为 30 秒查一次。 */
@Pseudo
@Mixin(targets = "org.hp.hpslib.config.HpsHotConfig", remap = false)
public abstract class HpsHotConfigMixin {
    @ModifyExpressionValue(method = "get", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
            target = "Lorg/hp/hpslib/config/HpsHotConfig;reloadIntervalMs:J"))
    private long sendims$checkLessOften(long intervalMs) {
        return Math.max(intervalMs, 30_000L);
    }
}
