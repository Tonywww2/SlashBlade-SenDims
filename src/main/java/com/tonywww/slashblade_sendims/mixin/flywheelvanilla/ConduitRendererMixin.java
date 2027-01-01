package com.tonywww.slashblade_sendims.mixin.flywheelvanilla;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.flywheel.vanilla.VanillaVisuals;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.ConduitRenderer;
import net.minecraft.world.level.block.entity.ConduitBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ConduitRenderer.class)
abstract class ConduitRendererMixin {
    @Inject(method = "render(Lnet/minecraft/world/level/block/entity/ConduitBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At("HEAD"), cancellable = true, require = 1)
    private void sdbf$conduit(ConduitBlockEntity entity, float tick, PoseStack pose,
                              MultiBufferSource buffers, int light, int overlay, CallbackInfo ci) {
        if (VanillaVisuals.replaces(entity, VanillaVisuals.Kind.CONDUIT, light, overlay)) ci.cancel();
    }
}
