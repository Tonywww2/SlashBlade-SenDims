package com.tonywww.slashblade_sendims.mixin.shadow;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.performance.DistantShadow;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "appeng.client.render.tesr.InscriberTESR", remap = false)
abstract class InscriberShadowMixin {
    @Shadow
    private void renderItem(PoseStack pose, ItemStack stack, float offset, MultiBufferSource buffers,
                            int light, int overlay, Level level) {
        throw new AssertionError();
    }

    // Keep the press animation and its state changes. Only replace known flat items in the moving slots.
    @Redirect(method = "render", at = @At(value = "INVOKE",
            target = "Lappeng/client/render/tesr/InscriberTESR;renderItem(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/item/ItemStack;FLnet/minecraft/client/renderer/MultiBufferSource;IILnet/minecraft/world/level/Level;)V"))
    private void sdbf$slot(@Coerce Object renderer, PoseStack pose, ItemStack stack, float offset,
                           MultiBufferSource buffers, int light, int overlay, Level level,
                           @Coerce BlockEntity tile, float tick, PoseStack outerPose,
                           MultiBufferSource outerBuffers, int outerLight, int outerOverlay) {
        if (stack.isEmpty()) return;
        if (!DistantShadow.use(tile) || !DistantShadow.isPlate(stack)) {
            renderItem(pose, stack, offset, buffers, light, overlay, level);
            return;
        }
        pose.pushPose();
        try {
            pose.translate(.5f, .5f + offset, .5f);
            pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(90));
            pose.scale(5f / 12f, 5f / 12f, 5f / 12f);
            DistantShadow.plate(pose, buffers, light);
        } finally {
            pose.popPose();
        }
    }
}
