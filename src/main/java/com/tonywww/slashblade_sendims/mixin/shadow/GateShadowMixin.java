package com.tonywww.slashblade_sendims.mixin.shadow;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.flywheel.SdbfVisuals;
import com.tonywww.slashblade_sendims.client.performance.DistantShadow;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.povstalec.sgjourney.client.models.block_entity.MilkyWayStargateModel", remap = false)
public abstract class GateShadowMixin {
    // The renderer already applied facing, mounting, offset and sinking. Leave its iris and cover alone.
    @Inject(method = "renderStargate(Lnet/povstalec/sgjourney/common/block_entities/stargate/MilkyWayStargateEntity;Lnet/povstalec/sgjourney/client/resourcepack/stargate_variant/MilkyWayStargateVariant;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void sdbf$gate(@Coerce BlockEntity gate, @Coerce Object variant, float tick, PoseStack pose,
                           MultiBufferSource buffers, int light, int overlay, CallbackInfo ci) {
        if (SdbfVisuals.draws(gate) || !DistantShadow.use(gate)) return;
        DistantShadow.gate(pose, buffers, light);
        ci.cancel();
    }
}
