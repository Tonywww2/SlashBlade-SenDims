package com.tonywww.slashblade_sendims.mixin.netmusic;

import com.github.tartaricacid.netmusic.client.renderer.BigMegaphoneRenderer;
import com.github.tartaricacid.netmusic.tileentity.TileEntityBigMegaphone;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.flywheel.SdbfVisuals;
import com.tonywww.slashblade_sendims.client.flywheel.netmusic.NetMusicVisuals;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Cover both broadcast branches without intercepting direct item renderer calls to renderBody. */
@Mixin(value = BigMegaphoneRenderer.class, remap = false)
abstract class BigMegaphoneRendererMixin {
    @WrapWithCondition(method = "render(Lcom/github/tartaricacid/netmusic/tileentity/TileEntityBigMegaphone;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At(value = "INVOKE", target = "Lcom/github/tartaricacid/netmusic/client/renderer/BigMegaphoneRenderer;renderBody(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/core/Direction;Lnet/minecraft/resources/ResourceLocation;)V"),
            remap = false, require = 2, expect = 2)
    private boolean sdbf$renderBody(BigMegaphoneRenderer renderer, PoseStack poses, MultiBufferSource buffers,
                                    int light, Direction facing, ResourceLocation texture,
                                    TileEntityBigMegaphone tile) {
        return !RenderSystem.isOnRenderThread() || tile.getLevel() == null || !SdbfVisuals.draws(tile)
                || !NetMusicVisuals.replacesBody(tile, light);
    }
}
