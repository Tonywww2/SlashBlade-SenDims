package com.tonywww.slashblade_sendims.mixin.ae2;

import appeng.blockentity.crafting.MolecularAssemblerBlockEntity;
import appeng.client.render.crafting.MolecularAssemblerRenderer;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.flywheel.ae2.AeVisuals;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = MolecularAssemblerRenderer.class, remap = false)
abstract class AeAssemblerRendererMixin {
    // The preceding renderStatus call also advances the animation and spawns particles.
    @WrapWithCondition(method = "render(Lappeng/blockentity/crafting/MolecularAssemblerBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At(value = "INVOKE", target = "Lappeng/client/render/crafting/MolecularAssemblerRenderer;renderPowerLight(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V"),
            remap = false, require = 1)
    private boolean sdbf$powerLayer(MolecularAssemblerRenderer renderer, PoseStack pose, MultiBufferSource buffers,
                                    int light, int overlay, MolecularAssemblerBlockEntity assembler) {
        return !AeVisuals.replaces(assembler, overlay, renderer);
    }
}
