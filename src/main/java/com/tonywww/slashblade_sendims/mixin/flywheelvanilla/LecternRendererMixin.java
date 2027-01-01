package com.tonywww.slashblade_sendims.mixin.flywheelvanilla;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.flywheel.vanilla.VanillaVisuals;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.LecternRenderer;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LecternRenderer.class)
abstract class LecternRendererMixin {
    @Inject(method = "render(Lnet/minecraft/world/level/block/entity/LecternBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At("HEAD"), cancellable = true, require = 1)
    private void sdbf$lectern(LecternBlockEntity entity, float tick, PoseStack pose,
                              MultiBufferSource buffers, int light, int overlay, CallbackInfo ci) {
        if (VanillaVisuals.replaces(entity, VanillaVisuals.Kind.LECTERN, light, overlay)) ci.cancel();
    }
}
