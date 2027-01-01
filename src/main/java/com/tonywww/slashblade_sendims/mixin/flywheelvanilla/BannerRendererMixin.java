package com.tonywww.slashblade_sendims.mixin.flywheelvanilla;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tonywww.slashblade_sendims.client.flywheel.vanilla.VanillaVisuals;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.blockentity.BannerRenderer;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BannerRenderer.class)
abstract class BannerRendererMixin {
    // Only the two support calls. Keep the waving cloth and all coplanar pattern passes together.
    @WrapWithCondition(method = {
            "m_6922_(Lnet/minecraft/world/level/block/entity/BannerBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            "render(Lnet/minecraft/world/level/block/entity/BannerBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V"
    }, at = {
            @At(value = "INVOKE", target = "Lnet/minecraft/client/model/geom/ModelPart;m_104301_(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;II)V"),
            @At(value = "INVOKE", target = "Lnet/minecraft/client/model/geom/ModelPart;render(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;II)V")
    }, require = 2, expect = 2, allow = 2, remap = false)
    private boolean sdbf$bannerFrame(ModelPart part, PoseStack pose, VertexConsumer out, int light,
                                      int overlay, BannerBlockEntity entity) {
        return !VanillaVisuals.replaces(entity, VanillaVisuals.Kind.BANNER, light, overlay);
    }
}
