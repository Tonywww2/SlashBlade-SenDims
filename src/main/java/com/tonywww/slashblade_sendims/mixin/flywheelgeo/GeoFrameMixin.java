package com.tonywww.slashblade_sendims.mixin.flywheelgeo;

import com.tonywww.slashblade_sendims.client.flywheel.geo.GeoBatch;
import dev.engine_room.flywheel.api.backend.RenderContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "dev.engine_room.flywheel.impl.visualization.VisualizationManagerImpl$RenderDispatcherImpl", remap = false)
public abstract class GeoFrameMixin {
    @Inject(method = "afterEntities", at = @At("RETURN"))
    private void sdbf$openBonePass(RenderContext context, CallbackInfo ci) {
        GeoBatch.begin(context);
    }

    @Inject(method = "beforeCrumbling", at = @At("HEAD"))
    private void sdbf$drawBones(RenderContext context,
            it.unimi.dsi.fastutil.longs.Long2ObjectMap<?> destruction, CallbackInfo ci) {
        GeoBatch.finish(context);
    }
}
