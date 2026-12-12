package com.tonywww.slashblade_sendims.mixin.minecraft;

import com.tonywww.slashblade_sendims.client.compat.ShaderPackBladeRendering;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 标记正在绘制世界（Iris 的手持物和阴影通道也在其中），供 {@link ShaderPackBladeRendering} 区分世界与物品栏图标。 */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererShaderPackBladeMixin {
    @Inject(method = "renderLevel", at = @At("HEAD"))
    private void sdbf$beginLevel(CallbackInfo ci) {
        ShaderPackBladeRendering.setRenderingLevel(true);
    }

    @Inject(method = "renderLevel", at = @At("RETURN"))
    private void sdbf$endLevel(CallbackInfo ci) {
        ShaderPackBladeRendering.setRenderingLevel(false);
    }
}
