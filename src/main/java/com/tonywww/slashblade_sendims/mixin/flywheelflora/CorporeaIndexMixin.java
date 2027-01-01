package com.tonywww.slashblade_sendims.mixin.flywheelflora;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tonywww.slashblade_sendims.client.flywheel.SdbfVisuals;
import com.tonywww.slashblade_sendims.client.flywheel.flora.FloraVisuals;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import vazkii.botania.client.render.block_entity.CorporeaIndexBlockEntityRenderer;
import vazkii.botania.common.block.block_entity.corporea.CorporeaIndexBlockEntity;

@Mixin(value = CorporeaIndexBlockEntityRenderer.class, remap = false)
abstract class CorporeaIndexMixin {
    @Shadow @Final private ModelPart ring;
    @Shadow @Final private ModelPart cube;

    @WrapWithCondition(method = "render(Lvazkii/botania/common/block/block_entity/corporea/CorporeaIndexBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = {
                @At(value = "INVOKE", target = "Lnet/minecraft/client/model/geom/ModelPart;m_104301_(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;II)V"),
                @At(value = "INVOKE", target = "Lnet/minecraft/client/model/geom/ModelPart;render(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;II)V")
            },
            remap = false, require = 3)
    private boolean sdbf$drawPart(ModelPart part, PoseStack pose, VertexConsumer out, int light, int overlay,
                                  CorporeaIndexBlockEntity tile) {
        return tile == null || !tile.hasLevel() || !RenderSystem.isOnRenderThread()
                || !SdbfVisuals.draws(tile)
                || !FloraVisuals.index(tile, overlay, ring, cube);
    }
}
