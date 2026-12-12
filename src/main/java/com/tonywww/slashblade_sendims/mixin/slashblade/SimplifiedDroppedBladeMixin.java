package com.tonywww.slashblade_sendims.mixin.slashblade;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tonywww.slashblade_sendims.client.SimplifiedBladeRendering;
import mods.flammpfeil.slashblade.client.renderer.entity.BladeItemEntityRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemDisplayContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = BladeItemEntityRenderer.class, remap = false)
public abstract class SimplifiedDroppedBladeMixin {
    @Inject(method = "renderBlade", at = @At("HEAD"), cancellable = true)
    private void sendims$renderDroppedItem(ItemEntity entity, float yaw, float partialTick, PoseStack pose,
                                           MultiBufferSource buffers, int light, CallbackInfo ci) {
        if (!SimplifiedBladeRendering.enabled()) return;
        ci.cancel();
        pose.pushPose();
        try {
            pose.translate(0, 0.12F, 0);
            pose.mulPose(Axis.YP.rotation(entity.getSpin(partialTick)));
            SimplifiedBladeRendering.renderItem(entity.getItem(), ItemDisplayContext.GROUND, pose, buffers, light);
        } finally {
            pose.popPose();
        }
    }
}
