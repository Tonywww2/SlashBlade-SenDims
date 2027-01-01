package com.tonywww.slashblade_sendims.mixin.flywheelvanilla;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.flywheel.vanilla.VanillaVisuals;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "org.violetmoon.quark.addons.oddities.client.render.be.MatrixEnchantingTableRenderer", remap = false)
abstract class MatrixBookRendererMixin {
    @Inject(method = "renderBook(Lorg/violetmoon/quark/addons/oddities/block/be/MatrixEnchantingTableBlockEntity;FFFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At("HEAD"), cancellable = true, require = 1)
    private void sdbf$matrixBook(@Coerce BlockEntity entity, float time, float angle, float tick, PoseStack pose,
                              MultiBufferSource buffers, int light, int overlay, CallbackInfo ci) {
        if (VanillaVisuals.replaces(entity, VanillaVisuals.Kind.BOOK, light, overlay)) ci.cancel();
    }
}
