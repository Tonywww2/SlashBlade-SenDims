package com.tonywww.slashblade_sendims.mixin.flywheelflora;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.flywheel.SdbfVisuals;
import com.tonywww.slashblade_sendims.client.flywheel.flora.FloraVisuals;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import vazkii.botania.client.render.block_entity.RunicAltarBlockEntityRenderer;
import vazkii.botania.common.block.block_entity.RunicAltarBlockEntity;

@Mixin(value = RunicAltarBlockEntityRenderer.class, remap = false)
abstract class RunicAltarMixin {
    @Shadow @Final private ModelPart spinningCube;

    @WrapWithCondition(method = "render(Lvazkii/botania/common/block/block_entity/RunicAltarBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At(value = "INVOKE", target = "Lvazkii/botania/client/render/block_entity/RunicAltarBlockEntityRenderer;renderSpinningCubes(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;III)V"),
            remap = false, require = 1)
    private boolean sdbf$drawCubes(RunicAltarBlockEntityRenderer renderer, PoseStack pose, MultiBufferSource buffers,
                                   int overlay, int count, int length, RunicAltarBlockEntity tile) {
        return count != 2 || length != 15 || tile == null || !tile.hasLevel() || !RenderSystem.isOnRenderThread()
                || !SdbfVisuals.draws(tile)
                || !FloraVisuals.cubes(tile, overlay, spinningCube);
    }
}
