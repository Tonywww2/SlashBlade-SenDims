package com.tonywww.slashblade_sendims.mixin.flywheelvillagers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.flywheel.easyvillagers.SceneVisuals;
import de.maxhenkel.easyvillagers.blocks.tileentity.FakeWorldTileentity;
import de.maxhenkel.easyvillagers.blocks.tileentity.render.BreederRenderer;
import de.maxhenkel.easyvillagers.blocks.tileentity.render.ConverterRenderer;
import de.maxhenkel.easyvillagers.blocks.tileentity.render.FarmerRenderer;
import de.maxhenkel.easyvillagers.blocks.tileentity.render.IncubatorRenderer;
import de.maxhenkel.easyvillagers.blocks.tileentity.render.IronFarmRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = {BreederRenderer.class, ConverterRenderer.class, FarmerRenderer.class,
        IncubatorRenderer.class, IronFarmRenderer.class}, remap = false)
abstract class SceneRendererMixin {
    @Inject(method = {
            "render(Lde/maxhenkel/easyvillagers/blocks/tileentity/BreederTileentity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            "render(Lde/maxhenkel/easyvillagers/blocks/tileentity/ConverterTileentity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            "render(Lde/maxhenkel/easyvillagers/blocks/tileentity/FarmerTileentity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            "render(Lde/maxhenkel/easyvillagers/blocks/tileentity/IncubatorTileentity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            "render(Lde/maxhenkel/easyvillagers/blocks/tileentity/IronFarmTileentity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V"
    }, at = @At("HEAD"), cancellable = true, require = 0)
    private void sdbf$renderScene(@Coerce FakeWorldTileentity tile, float frame, PoseStack pose,
                                   MultiBufferSource buffers, int light, int overlay, CallbackInfo ci) {
        if (SceneVisuals.replaces(tile, overlay)) ci.cancel();
    }
}
