package com.tonywww.slashblade_sendims.mixin.slashblade;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tonywww.slashblade_sendims.client.SimplifiedBladeRendering;
import mods.flammpfeil.slashblade.client.renderer.layers.LayerMainBlade;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(value = LayerMainBlade.class,
        targets = "mods.flammpfeil.slashblade.client.renderer.layers.LayerSlashBlade", remap = false)
public abstract class SimplifiedBladeLayerMixin {
    @Shadow
    public abstract void renderHotbarItem(PoseStack pose, MultiBufferSource buffers, int light, LivingEntity entity);

    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
            at = @At("HEAD"), cancellable = true)
    private void sendims$useVanillaHandRendering(PoseStack pose, MultiBufferSource buffers, int light, LivingEntity entity,
                                                float limbSwing, float limbSwingAmount, float partialTick, float age,
                                                float headYaw, float headPitch, CallbackInfo ci) {
        if (!SimplifiedBladeRendering.enabled()) return;
        // The vanilla hand layers draw both hands when the replacement model is used.
        if (!SimplifiedBladeRendering.isBlade(entity.getOffhandItem())) renderHotbarItem(pose, buffers, light, entity);
        ci.cancel();
    }

    @Inject(method = "renderStandbyBlade", at = @At("HEAD"), cancellable = true)
    private void sendims$renderStandbyIcon(PoseStack pose, MultiBufferSource buffers, int light, ItemStack stack,
                                          LivingEntity entity, CallbackInfo ci) {
        if (!SimplifiedBladeRendering.enabled()) return;
        ci.cancel();
        if (!SimplifiedBladeRendering.isBlade(stack)) return;

        pose.pushPose();
        try {
            pose.translate(0.26F, 0.68F, 0.16F);
            pose.mulPose(Axis.ZP.rotationDegrees(35));
            SimplifiedBladeRendering.renderItem(stack, ItemDisplayContext.FIXED, pose, buffers, light);
        } finally {
            pose.popPose();
        }
    }
}
