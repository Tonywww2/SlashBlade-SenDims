package com.tonywww.slashblade_sendims.mixin.slashblade;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.bladevfx.sa.SaEntityVisuals;
import mods.flammpfeil.slashblade.client.renderer.entity.DriveRenderer;
import mods.flammpfeil.slashblade.entity.EntityDrive;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** SA 特效：幻影刃改画成新月刃与残影。 */
@Mixin(value = DriveRenderer.class, remap = false)
public abstract class BladeVfxDriveRendererMixin {
    @Inject(method = "render(Lmods/flammpfeil/slashblade/entity/EntityDrive;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void sendims$bladeVfxDrive(EntityDrive entity, float yaw, float partialTick, PoseStack pose,
            MultiBufferSource buffers, int light, CallbackInfo ci) {
        if (SaEntityVisuals.renderDrive(entity, partialTick, pose, buffers)) ci.cancel();
    }
}
