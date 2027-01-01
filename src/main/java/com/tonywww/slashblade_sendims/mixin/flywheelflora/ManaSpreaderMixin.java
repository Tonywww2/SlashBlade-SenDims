package com.tonywww.slashblade_sendims.mixin.flywheelflora;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tonywww.slashblade_sendims.client.flywheel.SdbfVisuals;
import com.tonywww.slashblade_sendims.client.flywheel.flora.FloraVisuals;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import vazkii.botania.client.render.block_entity.ManaSpreaderBlockEntityRenderer;
import vazkii.botania.common.block.block_entity.mana.ManaSpreaderBlockEntity;

@Mixin(value = ManaSpreaderBlockEntityRenderer.class, remap = false)
abstract class ManaSpreaderMixin {

    @WrapWithCondition(method = "render(Lvazkii/botania/common/block/block_entity/mana/ManaSpreaderBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = {
                @At(value = "INVOKE", ordinal = 1,
                    target = "Lnet/minecraft/client/renderer/block/ModelBlockRenderer;m_111067_(Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lcom/mojang/blaze3d/vertex/VertexConsumer;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/client/resources/model/BakedModel;FFFII)V"),
                @At(value = "INVOKE", ordinal = 1,
                    target = "Lnet/minecraft/client/renderer/block/ModelBlockRenderer;renderModel(Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lcom/mojang/blaze3d/vertex/VertexConsumer;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/client/resources/model/BakedModel;FFFII)V")
            },
            remap = false, require = 1)
    private boolean sdbf$drawCore(ModelBlockRenderer renderer, PoseStack.Pose pose, VertexConsumer out,
                                  BlockState state, BakedModel core, float red, float green, float blue,
                                  int light, int overlay, ManaSpreaderBlockEntity tile) {
        return tile == null || !tile.hasLevel() || !RenderSystem.isOnRenderThread()
                || !SdbfVisuals.draws(tile)
                || !FloraVisuals.core(tile, overlay, state, core);
    }
}
