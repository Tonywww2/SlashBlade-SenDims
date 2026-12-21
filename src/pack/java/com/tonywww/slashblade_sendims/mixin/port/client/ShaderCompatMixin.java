package com.tonywww.slashblade_sendims.mixin.port.client;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import com.tonywww.slashblade_sendims.compat.port.PipelineRelease;

@Pseudo
@Mixin(targets = {"com.derenderpatcher.compat.ShaderCompat"}, remap = false, priority = 1000)
public abstract class ShaderCompatMixin {
    @Shadow @Final private static java.util.Map<?, ?> PIPELINE_WRITE_TARGET_BINDERS;

    @Inject(method = "registerPipelineWriteTarget", at = @At("HEAD"))
    private static void sdbf$installReleaseHook(CallbackInfo ci) {
        PipelineRelease.binders = PIPELINE_WRITE_TARGET_BINDERS;
    }
}
