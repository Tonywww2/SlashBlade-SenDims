package com.tonywww.slashblade_sendims.mixin.port.client;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import com.tonywww.slashblade_sendims.compat.port.PipelineRelease;
import net.irisshaders.iris.pathways.colorspace.ColorSpaceConverter;

@Pseudo
@Mixin(targets = {"net.irisshaders.iris.pipeline.IrisRenderingPipeline"}, remap = false, priority = 1000)
public abstract class IrisRenderingPipelineMixin {
    @Shadow @Final private ColorSpaceConverter colorSpaceConverter;

    @Inject(method = "destroy", at = @At("HEAD"))
    private void sdbf$release(CallbackInfo ci) throws Exception {
        PipelineRelease.release(this);
        if (colorSpaceConverter instanceof AutoCloseable closeable) closeable.close();
    }

    @ModifyArg(method = "writtenOnlyByShadowPass", at = @At(value = "INVOKE",
            target = "Ljava/util/regex/Pattern;compile(Ljava/lang/String;)Ljava/util/regex/Pattern;"), index = 0)
    private static String sdbf$wordBoundaries(String pattern) {
        return pattern.replace("\b", "\\b");
    }
}
