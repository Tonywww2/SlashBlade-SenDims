package com.tonywww.slashblade_sendims.mixin.ae2;

import appeng.blockentity.storage.DriveBlockEntity;
import appeng.client.render.tesr.DriveLedBlockEntityRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.flywheel.ae2.AeVisuals;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = DriveLedBlockEntityRenderer.class, remap = false)
abstract class AeDriveRendererMixin {
    @Inject(method = "render(Lappeng/blockentity/storage/DriveBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At("HEAD"), cancellable = true, require = 1)
    private void sdbf$renderDrive(DriveBlockEntity entity, float tick, PoseStack pose, MultiBufferSource buffers,
                                  int light, int overlay, CallbackInfo ci) {
        if (AeVisuals.replaces(entity, overlay, this)) ci.cancel();
    }
}
