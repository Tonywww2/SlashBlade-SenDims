package com.tonywww.slashblade_sendims.mixin.flywheelgates;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.flywheel.SdbfVisuals;
import com.tonywww.slashblade_sendims.client.flywheel.sgjourney.GateVisuals;
import net.minecraft.client.renderer.MultiBufferSource;
import net.povstalec.sgjourney.client.models.block_entity.AndromedaStargateModel;
import net.povstalec.sgjourney.client.render.block_entity.stargate.AndromedaStargateRenderer;
import net.povstalec.sgjourney.client.resourcepack.stargate_variant.AndromedaStargateVariant;
import net.povstalec.sgjourney.common.block_entities.stargate.AndromedaStargateEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = AndromedaStargateRenderer.class, remap = false)
abstract class GateAndromedaRendererMixin {
    @WrapWithCondition(method = "render(Lnet/povstalec/sgjourney/common/block_entities/stargate/AndromedaStargateEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At(value = "INVOKE", target = "Lnet/povstalec/sgjourney/client/models/block_entity/AndromedaStargateModel;renderStargate(Lnet/povstalec/sgjourney/common/block_entities/stargate/AndromedaStargateEntity;Lnet/povstalec/sgjourney/client/resourcepack/stargate_variant/AndromedaStargateVariant;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V"),
            remap = false, require = 1, expect = 1)
    private boolean sdbf$drawGate(AndromedaStargateModel model, AndromedaStargateEntity gate,
                                  AndromedaStargateVariant variant, float tick, PoseStack pose,
                                  MultiBufferSource buffers, int light, int overlay) {
        return !RenderSystem.isOnRenderThread() || gate.getLevel() == null || !SdbfVisuals.draws(gate)
                || !GateVisuals.replace(gate, variant, tick, pose, buffers, light);
    }
}
