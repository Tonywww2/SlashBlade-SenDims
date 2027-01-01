package com.tonywww.slashblade_sendims.mixin.sgjourney;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.flywheel.SdbfVisuals;
import net.minecraft.client.renderer.MultiBufferSource;
import net.povstalec.sgjourney.client.models.block_entity.MilkyWayStargateModel;
import net.povstalec.sgjourney.client.resourcepack.stargate_variant.MilkyWayStargateVariant;
import net.povstalec.sgjourney.common.block_entities.stargate.MilkyWayStargateEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Flywheel draws the ring, dial, symbols and chevrons. Cover blocks, iris and wormhole stay with the renderer. */
@Mixin(value = MilkyWayStargateModel.class, remap = false)
public abstract class MilkyWayGateMixin {
    @Inject(method = "renderStargate(Lnet/povstalec/sgjourney/common/block_entities/stargate/MilkyWayStargateEntity;Lnet/povstalec/sgjourney/client/resourcepack/stargate_variant/MilkyWayStargateVariant;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At("HEAD"), cancellable = true)
    private void sdbf$leaveToFlywheel(MilkyWayStargateEntity gate, MilkyWayStargateVariant variant, float partialTick,
                                      PoseStack pose, MultiBufferSource buffers, int light, int overlay, CallbackInfo ci) {
        if (SdbfVisuals.draws(gate)) ci.cancel();
    }
}
