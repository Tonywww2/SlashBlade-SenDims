package com.tonywww.slashblade_sendims.mixin.ggtu;

import com.tonywww.slashblade_sendims.client.performance.OpalFrameLighting;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "org.mesdag.opallight.light.render.LightManager", remap = false)
abstract class OpalLightStageMixin {
    @Shadow public static void onRenderLevelStage(RenderLevelStageEvent event) { throw new AssertionError(); }

    @Inject(method = "captureMatrices", at = @At("RETURN"))
    private static void sendims$beginView(CallbackInfo ci) {
        OpalFrameLighting.beginView(OpalLightStageMixin::onRenderLevelStage);
    }

    // Keep the normal AFTER_LEVEL draw unless the scene resolve or frame capture already drew it.
    @Inject(method = "onRenderLevelStage", at = @At("HEAD"), cancellable = true)
    private static void sendims$skipDuplicate(RenderLevelStageEvent event, CallbackInfo ci) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL && OpalFrameLighting.consumeDrawn()) {
            ci.cancel();
        }
    }
}
