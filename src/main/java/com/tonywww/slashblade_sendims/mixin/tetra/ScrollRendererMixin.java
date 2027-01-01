package com.tonywww.slashblade_sendims.mixin.tetra;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tonywww.slashblade_sendims.client.flywheel.SdbfVisuals;
import com.tonywww.slashblade_sendims.client.flywheel.tetra.ScrollModels;
import com.tonywww.slashblade_sendims.client.flywheel.tetra.ScrollVisual;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import se.mickelus.tetra.blocks.scroll.QuadRenderer;
import se.mickelus.tetra.blocks.scroll.ScrollData;
import se.mickelus.tetra.blocks.scroll.ScrollRenderer;
import se.mickelus.tetra.blocks.scroll.ScrollTile;

@Mixin(value = ScrollRenderer.class, remap = false)
abstract class ScrollRendererMixin {
    @Shadow @Final private ModelPart[] rolledModel;
    @Shadow @Final private ModelPart ribbonModel;
    @Shadow @Final private ModelPart[] wallModel;
    @Shadow @Final private QuadRenderer[][] wallGlyphs;
    @Shadow @Final private ModelPart[] openModel;
    @Shadow @Final private QuadRenderer[][] openGlyphs;
    @Shadow private int getGlyphColor(int material) { throw new AssertionError(); }
    @Shadow private boolean shouldDrawLabel(ScrollData[] scrolls, BlockPos pos) { throw new AssertionError(); }

    @Unique private ScrollModels sdbf$models;

    @Inject(method = "render(Lse/mickelus/tetra/blocks/scroll/ScrollTile;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At("HEAD"), cancellable = true)
    private void sdbf$renderScroll(ScrollTile tile, float tick, PoseStack pose, MultiBufferSource buffers,
                                   int light, int overlay, CallbackInfo ci) {
        if (!RenderSystem.isOnRenderThread() || !SdbfVisuals.draws(tile)) return;
        if (sdbf$models == null) {
            sdbf$models = new ScrollModels(rolledModel, ribbonModel, wallModel, wallGlyphs, openModel, openGlyphs,
                    new int[]{getGlyphColor(0), getGlyphColor(1), getGlyphColor(2)});
        }
        if (ScrollVisual.replaces(tile, sdbf$models, light, overlay)
                && !shouldDrawLabel(tile.getScrolls(), tile.getBlockPos())) ci.cancel();
    }

    // When targeted, leave the original label's camera transform, translations and font passes untouched.
    @WrapWithCondition(method = "render(Lse/mickelus/tetra/blocks/scroll/ScrollTile;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = {
                    @At(value = "INVOKE", target = "Lse/mickelus/tetra/blocks/scroll/ScrollRenderer;renderRolled([Lse/mickelus/tetra/blocks/scroll/ScrollData;Lcom/mojang/blaze3d/vertex/PoseStack;IILcom/mojang/blaze3d/vertex/VertexConsumer;)V"),
                    @At(value = "INVOKE", target = "Lse/mickelus/tetra/blocks/scroll/ScrollRenderer;renderWall([Lse/mickelus/tetra/blocks/scroll/ScrollData;Lcom/mojang/blaze3d/vertex/PoseStack;IILcom/mojang/blaze3d/vertex/VertexConsumer;)V"),
                    @At(value = "INVOKE", target = "Lse/mickelus/tetra/blocks/scroll/ScrollRenderer;renderOpen([Lse/mickelus/tetra/blocks/scroll/ScrollData;Lcom/mojang/blaze3d/vertex/PoseStack;IILcom/mojang/blaze3d/vertex/VertexConsumer;)V")
            }, remap = false, require = 3, expect = 3)
    private boolean sdbf$drawGeometry(ScrollRenderer renderer, ScrollData[] scrolls, PoseStack pose,
                                      int light, int overlay, VertexConsumer vertices, ScrollTile tile) {
        return !RenderSystem.isOnRenderThread() || !SdbfVisuals.draws(tile) || !ScrollVisual.drawing(tile);
    }
}
