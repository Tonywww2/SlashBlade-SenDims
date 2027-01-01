package com.tonywww.slashblade_sendims.mixin.flywheelgates;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.flywheel.SdbfVisuals;
import com.tonywww.slashblade_sendims.client.flywheel.sgjourney.GateVisuals;
import net.minecraft.client.renderer.MultiBufferSource;
import net.povstalec.sgjourney.client.models.block_entity.UniverseStargateModel;
import net.povstalec.sgjourney.client.render.block_entity.stargate.UniverseStargateRenderer;
import net.povstalec.sgjourney.client.resourcepack.stargate_variant.ClientStargateVariant;
import net.povstalec.sgjourney.common.block_entities.stargate.AbstractStargateEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = UniverseStargateRenderer.class, remap = false)
abstract class GateUniverseRendererMixin {
    @WrapWithCondition(method = "render(Lnet/povstalec/sgjourney/common/block_entities/stargate/UniverseStargateEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At(value = "INVOKE", target = "Lnet/povstalec/sgjourney/client/models/block_entity/UniverseStargateModel;renderStargate(Lnet/povstalec/sgjourney/common/block_entities/stargate/AbstractStargateEntity;Lnet/povstalec/sgjourney/client/resourcepack/stargate_variant/ClientStargateVariant;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V"),
            remap = false, require = 1, expect = 1)
    private boolean sdbf$drawGate(UniverseStargateModel model, AbstractStargateEntity<?> gate,
                                  ClientStargateVariant<?> variant, float tick, PoseStack pose,
                                  MultiBufferSource buffers, int light, int overlay) {
        return !RenderSystem.isOnRenderThread() || gate.getLevel() == null || !SdbfVisuals.draws(gate)
                || !GateVisuals.replace(gate, variant, tick, pose, buffers, light);
    }
}
