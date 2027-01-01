package com.tonywww.slashblade_sendims.mixin.flywheelsign;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.flywheel.SdbfVisuals;
import com.tonywww.slashblade_sendims.client.flywheel.sign.SignVisuals;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.SignRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.properties.WoodType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Both renderers use this method after choosing the model parts. Leave both text passes intact. */
@Mixin(SignRenderer.class)
abstract class SignRendererMixin {
    // MixinExtras has no annotation processor in this build. Supply both production and mapped selectors.
    @WrapWithCondition(method = {"m_278756_", "renderSignWithText"}, at = {
            @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/blockentity/SignRenderer;m_278784_(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IILnet/minecraft/world/level/block/state/properties/WoodType;Lnet/minecraft/client/model/Model;)V"),
            @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/blockentity/SignRenderer;renderSign(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IILnet/minecraft/world/level/block/state/properties/WoodType;Lnet/minecraft/client/model/Model;)V")
    }, remap = false, require = 1, allow = 1)
    private boolean sdbf$drawSignBody(SignRenderer renderer, PoseStack pose, MultiBufferSource buffers,
                                      int light, int overlay, WoodType wood, Model model, SignBlockEntity sign) {
        return overlay != OverlayTexture.NO_OVERLAY || !RenderSystem.isOnRenderThread()
                || sign.getLevel() == null || sign.getLevel() != Minecraft.getInstance().level
                || !SdbfVisuals.draws(sign) || !SignVisuals.replaces(sign, renderer, wood, model, light);
    }
}
