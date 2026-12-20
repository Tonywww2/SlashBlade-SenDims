package com.tonywww.slashblade_sendims.mixin.ggtu;

import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.maxim.resolutionscaler.render.WorldRenderHook", remap = false)
public abstract class WorldRenderHookMixin {
    @Shadow private static RenderTarget worldTarget;

    // GGTU has not swapped Minecraft's main target yet. A depth-only replacement
    // leaves the previous stencil attachment on Iris's reused framebuffers.
    @Inject(method = "ensureWorldTarget(IIF)V", at = @At("RETURN"))
    private static void sendims$matchMainStencil(int width, int height, float scale, CallbackInfo ci) {
        if (!worldTarget.isStencilEnabled() && Minecraft.getInstance().getMainRenderTarget().isStencilEnabled()) {
            worldTarget.enableStencil();
        }
    }
}
