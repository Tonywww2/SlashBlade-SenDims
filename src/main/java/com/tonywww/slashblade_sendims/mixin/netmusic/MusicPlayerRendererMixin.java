package com.tonywww.slashblade_sendims.mixin.netmusic;

import com.github.tartaricacid.netmusic.client.renderer.MusicPlayerRenderer;
import com.github.tartaricacid.netmusic.tileentity.TileEntityMusicPlayer;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.flywheel.SdbfVisuals;
import com.tonywww.slashblade_sendims.client.flywheel.netmusic.NetMusicVisuals;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Keep the separate renderLyric call and its original font, translations and light. */
@Mixin(value = MusicPlayerRenderer.class, remap = false)
abstract class MusicPlayerRendererMixin {
    @WrapWithCondition(method = "render(Lcom/github/tartaricacid/netmusic/tileentity/TileEntityMusicPlayer;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At(value = "INVOKE", target = "Lcom/github/tartaricacid/netmusic/client/renderer/MusicPlayerRenderer;renderMusicPlayer(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/core/Direction;)V"),
            remap = false, require = 1, expect = 1)
    private boolean sdbf$renderBody(MusicPlayerRenderer renderer, PoseStack poses, MultiBufferSource buffers,
                                    int light, Direction facing, TileEntityMusicPlayer tile) {
        return !RenderSystem.isOnRenderThread() || tile.getLevel() == null || !SdbfVisuals.draws(tile)
                || !NetMusicVisuals.replacesBody(tile, light);
    }
}
