package com.tonywww.slashblade_sendims.mixin.ggtu;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.tonywww.slashblade_sendims.client.performance.GgtuWorldPass;
import com.tonywww.slashblade_sendims.client.performance.OpalFrameLighting;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.maxim.resolutionscaler.render.WorldRenderHook", remap = false)
public abstract class WorldRenderHookMixin {
    @Shadow private static RenderTarget worldTarget;
    @Shadow private static boolean hasPrevFrame;
    @Shadow private static boolean hasAccumFrame;

    // Only the first switch has the active world depth. With a full-resolution hand
    // this happens before the final resolve; temporal upscaling goes straight to resolve.
    @Inject(method = "promoteHandTarget(Ljava/util/function/BiConsumer;)Z",
            at = @At(value = "INVOKE", target = "Lcom/maxim/resolutionscaler/compat/VersionCompat;setMainTarget(Lnet/minecraft/client/Minecraft;Lcom/mojang/blaze3d/pipeline/RenderTarget;)V"),
            require = 0, allow = 1)
    private static void sendims$lightBeforeHand(CallbackInfoReturnable<Boolean> cir) {
        OpalFrameLighting.beforeUpscale(worldTarget);
    }

    @Inject(method = "afterLevelRenderUnguarded()V",
            at = @At(value = "INVOKE", target = "Lcom/maxim/resolutionscaler/compat/VersionCompat;setMainTarget(Lnet/minecraft/client/Minecraft;Lcom/mojang/blaze3d/pipeline/RenderTarget;)V"),
            require = 0, allow = 1)
    private static void sendims$lightBeforeUpscale(CallbackInfo ci) {
        OpalFrameLighting.beforeUpscale(worldTarget);
    }

    // GGTU has not swapped Minecraft's main target yet. A depth-only replacement
    // leaves the previous stencil attachment on Iris's reused framebuffers.
    @Inject(method = "ensureWorldTarget(IIF)V", at = @At("RETURN"))
    private static void sendims$matchMainStencil(int width, int height, float scale, CallbackInfo ci) {
        if (!worldTarget.isStencilEnabled() && Minecraft.getInstance().getMainRenderTarget().isStencilEnabled()) {
            worldTarget.enableStencil();
        }
        // A dimension switch can keep the same size and the very same GGTU target.
        if (GgtuWorldPass.prepare(worldTarget, Minecraft.getInstance().level)) {
            hasPrevFrame = false;
            hasAccumFrame = false;
        }
    }
}
