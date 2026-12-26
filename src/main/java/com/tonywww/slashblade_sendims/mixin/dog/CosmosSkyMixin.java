package com.tonywww.slashblade_sendims.mixin.dog;

import com.tonywww.slashblade_sendims.client.compat.ShaderPackSkyBackdrop;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 神明吞噬者的星空天幕交给 {@link ShaderPackSkyBackdrop}，光影下不再盖住方块。 */
@Pseudo
@Mixin(targets = "it.yuruni.dog.client.atmosphere.CosmosSkyRenderer", remap = false)
public abstract class CosmosSkyMixin {
    @Shadow
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        throw new AssertionError();
    }

    @Inject(method = "onRenderLevelStage", at = @At("HEAD"), cancellable = true, require = 0)
    private static void sendims$deferSky(RenderLevelStageEvent event, CallbackInfo ci) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY
                && ShaderPackSkyBackdrop.defer(() -> onRenderLevelStage(event))) {
            ci.cancel();
        }
    }
}
