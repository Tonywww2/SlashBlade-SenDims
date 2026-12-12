package com.tonywww.slashblade_sendims.mixin.slashblade;

import com.tonywww.slashblade_sendims.client.YakumanVisualClient;
import mods.flammpfeil.slashblade.client.renderer.util.BladeRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = BladeRenderState.class, remap = false)
public abstract class YakumanSlashColorMixin {
    @ModifyVariable(method = "setCol(I)V", at = @At("HEAD"), argsOnly = true)
    private static int sendims$applyYakumanOpacity(int argb) {
        return YakumanVisualClient.applyNativeSlashOpacity(argb);
    }
}
