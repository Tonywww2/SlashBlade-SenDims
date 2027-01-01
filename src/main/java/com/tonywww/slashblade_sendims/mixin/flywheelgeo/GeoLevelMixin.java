package com.tonywww.slashblade_sendims.mixin.flywheelgeo;

import com.tonywww.slashblade_sendims.client.flywheel.geo.GeoBatch;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class GeoLevelMixin {
    @Inject(method = {"setLevel", "allChanged"}, at = @At("HEAD"))
    private void sdbf$releaseBonePass(CallbackInfo ci) {
        GeoBatch.reset();
    }
}
