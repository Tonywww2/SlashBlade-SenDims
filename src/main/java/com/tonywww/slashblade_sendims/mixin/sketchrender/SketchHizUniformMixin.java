package com.tonywww.slashblade_sendims.mixin.sketchrender;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.tonywww.slashblade_sendims.client.performance.GgtuWorldPass;
import org.joml.Vector2i;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "rogo.sketch.vanilla.event.VanillaPipelineEventHandler", remap = false)
abstract class SketchHizUniformMixin {
    // Only the second dispatch returns here. The shader rounds EACH output to an even size.
    // Feeding it the padded fourth level (e.g. 720 >> 4 = 45, padded to 46) makes
    // the next level 24 rows instead of 22 and writes into the following rectangle.
    @ModifyReturnValue(method = "lambda$onUniformInit$42(Ljava/lang/Object;)Lorg/joml/Vector2i;",
            at = @At(value = "RETURN", ordinal = 0))
    private static Vector2i sendims$logicalDepthSize(Vector2i size) {
        RenderTarget target = GgtuWorldPass.active();
        if (target == null) return size;
        return size.set(Math.max(1, target.width >> 4), Math.max(1, target.height >> 4));
    }
}
