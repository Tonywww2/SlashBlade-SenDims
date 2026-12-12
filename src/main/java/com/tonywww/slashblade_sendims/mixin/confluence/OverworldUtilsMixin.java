package com.tonywww.slashblade_sendims.mixin.confluence;

import com.tonywww.slashblade_sendims.compat.confluence.ConfluenceSpawnContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Confluence 的 6 个高度带判断：在主世界、下界以外的维度做刷怪位置检查时一律通过。
 * 只在检查期间生效；困难模式、群系、光照、能否看到天空等其余条件不变。
 * 生命果生长、魂掉落等其他地方调用这些方法时不受影响。
 */
@Pseudo
@Mixin(targets = "org.confluence.mod.util.OverworldUtils", remap = false)
public abstract class OverworldUtilsMixin {
    @Inject(method = {"inCave(D)Z", "inUnderground(D)Z", "belowSurface(D)Z", "inSurface(D)Z", "belowSpace(D)Z", "inSpace(D)Z"},
            at = @At("HEAD"), cancellable = true, remap = false)
    private static void sendims$ignoreHeightBandsInPackDimensions(double y, CallbackInfoReturnable<Boolean> cir) {
        if (ConfluenceSpawnContext.relaxHeightBands()) {
            cir.setReturnValue(true);
        }
    }
}
