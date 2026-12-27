package com.tonywww.slashblade_sendims.mixin.minecraft;

import com.tonywww.slashblade_sendims.client.astral.AstralWorldPass;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class AstralWorldPassMixin {
    @Inject(method = "renderLevel", at = @At("HEAD"))
    private void sendims$beginAstral(CallbackInfo ci) {
        AstralWorldPass.begin();
    }

    // The shader pack has composited its world buffers here. The hand pass hasn't cleared depth yet.
    @Inject(method = "renderLevel", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/client/renderer/LevelRenderer;renderLevel(Lcom/mojang/blaze3d/vertex/PoseStack;FJZLnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/GameRenderer;Lnet/minecraft/client/renderer/LightTexture;Lorg/joml/Matrix4f;)V"))
    private void sendims$drawAstral(CallbackInfo ci) {
        AstralWorldPass.flush();
    }

    @Inject(method = "renderLevel", at = @At("RETURN"))
    private void sendims$clearAstral(CallbackInfo ci) {
        AstralWorldPass.clear();
    }
}
