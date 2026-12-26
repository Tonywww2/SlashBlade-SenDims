package com.tonywww.slashblade_sendims.mixin.minecraft;

import com.tonywww.slashblade_sendims.client.compat.ShaderPackSkyBackdrop;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 半透明方块之前画出推迟的天空背景。优先级高于默认值，排在 Emberlens 的延迟光照（同一注入点）之后。 */
@Mixin(value = LevelRenderer.class, priority = 1500)
public abstract class LevelRendererSkyBackdropMixin {
    @Inject(method = "renderLevel", at = @At(value = "CONSTANT", args = "stringValue=translucent"))
    private void sendims$drawSkyBackdrop(CallbackInfo ci) {
        ShaderPackSkyBackdrop.flush();
    }
}
