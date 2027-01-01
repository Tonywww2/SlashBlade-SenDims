package com.tonywww.slashblade_sendims.mixin.empty;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.tonywww.slashblade_sendims.client.flywheel.SdbfVisuals;
import com.tonywww.slashblade_sendims.client.flywheel.snapshot.SnapshotVisuals;
import com.tonywww.slashblade_sendims.client.performance.ExtraEmptyRenderers;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Filter only the local result in render(). Section lists and renderItem() still see the actual renderer. */
@Mixin(BlockEntityRenderDispatcher.class)
public abstract class WorldRenderFilterMixin {
    // Explicit SRG and development names, as in RendererLookupMixin. The dispatcher already handles null.
    @ModifyExpressionValue(method = {"m_112267_", "render"}, remap = false, require = 0, at = {
            @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/blockentity/BlockEntityRenderDispatcher;m_112265_(Lnet/minecraft/world/level/block/entity/BlockEntity;)Lnet/minecraft/client/renderer/blockentity/BlockEntityRenderer;"),
            @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/blockentity/BlockEntityRenderDispatcher;getRenderer(Lnet/minecraft/world/level/block/entity/BlockEntity;)Lnet/minecraft/client/renderer/blockentity/BlockEntityRenderer;")
    })
    private <E extends BlockEntity> BlockEntityRenderer<E> sdbf$filterWorldDraw(BlockEntityRenderer<E> actual, E be) {
        if (ExtraEmptyRenderers.drawsNothingThisFrame(actual, be)) return null;
        return SdbfVisuals.snapshotsEnabled() && SnapshotVisuals.drawsAll(actual, be) ? null : actual;
    }
}
