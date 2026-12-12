package com.tonywww.slashblade_sendims.mixin.slashblade;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tonywww.slashblade_sendims.client.SimplifiedBladeRendering;
import mods.flammpfeil.slashblade.client.renderer.entity.BladeStandEntityRenderer;
import mods.flammpfeil.slashblade.entity.BladeStandEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = BladeStandEntityRenderer.class, remap = false)
public abstract class SimplifiedBladeStandMixin {
    @Inject(method = "doRender", at = @At("HEAD"), cancellable = true)
    private void sendims$renderOnlyStandContents(BladeStandEntity stand, float yaw, float partialTick, PoseStack pose,
                                                 MultiBufferSource buffers, int light, CallbackInfo ci) {
        if (!SimplifiedBladeRendering.enabled()) return;
        ci.cancel();
        if (stand.getItem().isEmpty()) return;

        pose.pushPose();
        try {
            pose.translate(0, 0.25F, 0);
            pose.mulPose(Axis.YP.rotationDegrees(180 - stand.getYRot()));
            SimplifiedBladeRendering.renderItem(stand.getItem(), ItemDisplayContext.FIXED, pose, buffers, light);
        } finally {
            pose.popPose();
        }
    }
}
