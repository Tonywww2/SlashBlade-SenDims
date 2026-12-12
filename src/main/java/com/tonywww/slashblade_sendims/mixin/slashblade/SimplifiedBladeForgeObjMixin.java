package com.tonywww.slashblade_sendims.mixin.slashblade;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.tonywww.slashblade_sendims.startup.StartupSettings;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraftforge.client.model.ExtendedBlockModelDeserializer;
import net.minecraftforge.client.model.geometry.IUnbakedGeometry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ExtendedBlockModelDeserializer.class, remap = false)
public abstract class SimplifiedBladeForgeObjMixin {
    @Inject(method = "deserializeGeometry", at = @At("HEAD"), cancellable = true)
    private static void sendims$skipBladeItemObj(JsonDeserializationContext context, JsonObject json,
                                                CallbackInfoReturnable<IUnbakedGeometry<?>> callback) {
        if (!StartupSettings.INSTANCE.skipSlashBladeModels()) return;
        if (!"forge:obj".equals(GsonHelper.getAsString(json, "loader", ""))) return;
        ResourceLocation model = ResourceLocation.tryParse(GsonHelper.getAsString(json, "model", ""));
        if (model != null && model.getNamespace().equals("slashblade")
                && model.getPath().startsWith("models/item/") && model.getPath().endsWith(".obj")) {
            callback.setReturnValue(null);
        }
    }
}
