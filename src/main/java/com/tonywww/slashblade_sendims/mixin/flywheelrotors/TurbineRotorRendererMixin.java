package com.tonywww.slashblade_sendims.mixin.flywheelrotors;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.flywheel.rotors.RotorVisuals;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "igentuman.nc.client.block.turbine.TurbineRotorRenderer", remap = false)
abstract class TurbineRotorRendererMixin {
    @Inject(method = {"m_6922_(Lnet/minecraft/world/level/block/entity/BlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V", "render(Lnet/minecraft/world/level/block/entity/BlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V"},
            at = @At("HEAD"), cancellable = true, require = 1, remap = false)
    private void sdbf$rotor(BlockEntity entity, float tick, PoseStack pose, MultiBufferSource buffers,
                            int light, int overlay, CallbackInfo ci) {
        if (RotorVisuals.replaces(entity, RotorVisuals.Kind.TURBINE, light, overlay, 0)) ci.cancel();
    }
}
