package com.tonywww.slashblade_sendims.mixin.minecraft;

import com.tonywww.slashblade_sendims.client.bladevfx.BladeVfxScreen;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 刀特效屏幕层的挂点：renderLevel 返回之后、界面之前（与仪式屏幕效果同一处）。 */
@Mixin(GameRenderer.class)
public abstract class GameRendererBladeVfxScreenMixin {
    @Inject(method = "render", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/client/renderer/GameRenderer;renderLevel(FJLcom/mojang/blaze3d/vertex/PoseStack;)V"))
    private void sendims$bladeVfxScreen(float partialTick, long nanoTime, boolean renderLevel, CallbackInfo ci) {
        BladeVfxScreen.render();
    }
}
