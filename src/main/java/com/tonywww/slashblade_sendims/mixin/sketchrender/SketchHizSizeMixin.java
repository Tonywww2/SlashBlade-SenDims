package com.tonywww.slashblade_sendims.mixin.sketchrender;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.tonywww.slashblade_sendims.client.performance.GgtuWorldPass;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Sketch 0.1.0a dispatches from main_depth but builds the eight Hi-Z rectangles from Window. */
@Pseudo
@Mixin(targets = "rogo.sketch.feature.culling.CullingStateManager", remap = false)
abstract class SketchHizSizeMixin {
    @Shadow public static void updating() { throw new AssertionError(); }

    @Inject(method = "updateDepthMap()V", at = @At("HEAD"))
    private static void sendims$refreshDepth(CallbackInfo ci) {
        if (GgtuWorldPass.consumeDepthChange()) updating();
    }

    @ModifyExpressionValue(method = "updateDepthMap()V", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/platform/Window;m_85441_()I"))
    private static int sendims$depthWidth(int windowWidth) {
        RenderTarget target = GgtuWorldPass.active();
        return target == null ? windowWidth : target.width;
    }

    @ModifyExpressionValue(method = "updateDepthMap()V", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/platform/Window;m_85442_()I"))
    private static int sendims$depthHeight(int windowHeight) {
        RenderTarget target = GgtuWorldPass.active();
        return target == null ? windowHeight : target.height;
    }
}
