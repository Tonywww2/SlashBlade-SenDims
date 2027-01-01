package com.tonywww.slashblade_sendims.mixin.botania;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tonywww.slashblade_sendims.client.flywheel.SdbfVisuals;
import com.tonywww.slashblade_sendims.client.flywheel.botania.BotaniaPylonVisual;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import vazkii.botania.client.model.PylonModel;
import vazkii.botania.client.render.block_entity.PylonBlockEntityRenderer;
import vazkii.botania.common.block.block_entity.PylonBlockEntity;

/** Leave renderCrystal and its VertexConsumer intact for Botania's glow shader and botania-shader-compat. */
@Mixin(value = PylonBlockEntityRenderer.class, remap = false)
abstract class PylonBlockEntityRendererMixin {
    @WrapWithCondition(method = "render(Lvazkii/botania/common/block/block_entity/PylonBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At(value = "INVOKE", target = "Lvazkii/botania/client/model/PylonModel;renderRing(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;II)V"),
            remap = false, require = 1)
    private boolean sdbf$renderPylonRing(PylonModel model, PoseStack pose, VertexConsumer vertices, int light,
                                         int overlay, PylonBlockEntity pylon) {
        // TEISR passes null for every item display context, including GUI and first person.
        return pylon == null || overlay != OverlayTexture.NO_OVERLAY || !RenderSystem.isOnRenderThread()
                || pylon.getLevel() != Minecraft.getInstance().level || !SdbfVisuals.draws(pylon)
                || !BotaniaPylonVisual.replacesRing(pylon, model);
    }
}
