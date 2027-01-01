package com.tonywww.slashblade_sendims.mixin.botania;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.flywheel.SdbfVisuals;
import com.tonywww.slashblade_sendims.client.flywheel.botania.FlowerVisuals;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import vazkii.botania.client.patchouli.PatchouliUtils;
import vazkii.botania.client.render.block_entity.FloatingFlowerBlockEntityRenderer;

/** Reuse the island pass's early return only. The calling special flower BER still draws its range. */
@Mixin(value = FloatingFlowerBlockEntityRenderer.class, remap = false)
abstract class FlowerIslandRendererMixin {
    @ModifyExpressionValue(method = "renderFloatingIsland(Lnet/minecraft/world/level/block/entity/BlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lvazkii/botania/xplat/BotaniaConfig$ClientConfigAccess;staticFloaters()Z"),
            remap = false, require = 1)
    private static boolean sdbf$skipDrawnIsland(boolean staticFloaters, BlockEntity flower, float partialTick,
                                                 PoseStack pose, MultiBufferSource buffers, int overlay) {
        if (staticFloaters) return true;
        return flower != null && overlay == OverlayTexture.NO_OVERLAY && RenderSystem.isOnRenderThread()
                && flower.hasLevel() && flower.getLevel() == Minecraft.getInstance().level
                && !PatchouliUtils.isInVisualizer() && SdbfVisuals.draws(flower) && FlowerVisuals.replacesIsland(flower);
    }
}
