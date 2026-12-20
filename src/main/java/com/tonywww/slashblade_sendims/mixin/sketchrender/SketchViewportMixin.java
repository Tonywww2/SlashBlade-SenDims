package com.tonywww.slashblade_sendims.mixin.sketchrender;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "rogo.sketch.render.state.gl.ViewportState", remap = false)
public abstract class SketchViewportMixin {
    // Only the auto branch restores the window viewport. The second glViewport
    // belongs to explicitly sized passes and must retain its own dimensions.
    @Redirect(method = "apply(Lrogo/sketch/render/RenderContext;)V",
            at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL11;glViewport(IIII)V", ordinal = 0), require = 0)
    private void sendims$restoreWorldViewport(int x, int y, int width, int height) {
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        if (main instanceof TextureTarget) {
            width = main.viewWidth;
            height = main.viewHeight;
        }
        GL11.glViewport(x, y, width, height);
    }
}
