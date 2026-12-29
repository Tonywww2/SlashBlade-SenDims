package com.tonywww.slashblade_sendims.mixin.sketchrender;

import com.tonywww.slashblade_sendims.client.performance.GgtuWorldPass;
import org.lwjgl.opengl.GL42;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Pseudo
@Mixin(targets = "rogo.sketch.feature.culling.graphics.ComputeHIZGraphics", remap = false)
abstract class SketchHizBarrierMixin {
    // Both the next reduction and the visibility shaders read the imageStore output via texelFetch.
    @ModifyArg(method = "lambda$new$1", index = 0, at = @At(value = "INVOKE",
            target = "Lrogo/sketch/render/shader/ComputeShader;memoryBarrier(I)V"))
    private static int sendims$publishDepth(int bits) {
        return GgtuWorldPass.active() == null ? bits : bits | GL42.GL_TEXTURE_FETCH_BARRIER_BIT;
    }
}
