package com.tonywww.slashblade_sendims.mixin.skyblockbuilder;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "de.melanx.skyblockbuilder.client.FakeLevel$FakeRegistry", remap = false)
public abstract class SkyblockPreviewRegistryMixin {
    // Skyblock Builder's stub returns null for PLAINS. Confluence copies the
    // palette as soon as the preview's empty chunk is constructed.
    @Inject(method = {"registryOrThrow", "m_175515_"}, at = @At("HEAD"), cancellable = true, require = 1)
    private void sendims$previewBiomes(ResourceKey<?> key, CallbackInfoReturnable<Registry<?>> cir) {
        if (key.equals(Registries.BIOME)
                && Minecraft.getInstance().screen instanceof SkyblockPreviewScreenAccessor preview
                && preview.sendims$getCreationScreen() instanceof CreateWorldScreen creation) {
            cir.setReturnValue(creation.getUiState().getSettings().worldgenLoadContext()
                    .registryOrThrow(Registries.BIOME));
        }
    }
}
