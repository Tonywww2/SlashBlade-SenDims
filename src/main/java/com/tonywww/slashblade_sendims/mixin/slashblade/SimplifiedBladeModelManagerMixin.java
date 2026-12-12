package com.tonywww.slashblade_sendims.mixin.slashblade;

import com.tonywww.slashblade_sendims.startup.StartupSettings;
import mods.flammpfeil.slashblade.client.renderer.model.BladeModelManager;
import mods.flammpfeil.slashblade.client.renderer.model.obj.WavefrontObject;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = BladeModelManager.class, remap = false)
public abstract class SimplifiedBladeModelManagerMixin {
    @Shadow public WavefrontObject defaultModel;

    @Inject(method = "getModel", at = @At("HEAD"), cancellable = true)
    private void sendims$skipModelCache(ResourceLocation location, CallbackInfoReturnable<WavefrontObject> callback) {
        if (StartupSettings.INSTANCE.skipSlashBladeModels()) {
            // The constructor supplies an empty fallback in this mode.
            callback.setReturnValue(defaultModel);
        }
    }
}
