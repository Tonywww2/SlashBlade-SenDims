package com.tonywww.slashblade_sendims.mixin.flywheelsnapshot;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.flywheel.snapshot.SnapshotCapture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemRenderer.class)
public abstract class SnapshotItemMixin {
    @Inject(method = {"m_115143_", "render(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IILnet/minecraft/client/resources/model/BakedModel;)V"},
            at = @At("HEAD"), remap = false, require = 0)
    private void sdbf$watchDisplay(ItemStack stack, ItemDisplayContext display, boolean left, PoseStack pose,
                                   MultiBufferSource buffers, int light, int overlay, BakedModel model, CallbackInfo ci) {
        if (buffers instanceof SnapshotCapture capture) capture.item(stack, model);
    }
}
