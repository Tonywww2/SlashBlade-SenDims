package com.tonywww.slashblade_sendims.mixin.minecraft;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.tonywww.slashblade_sendims.client.performance.EmptyRenderers;
import com.tonywww.slashblade_sendims.client.performance.ExtraEmptyRenderers;
import com.tonywww.slashblade_sendims.client.performance.LazyRenderers;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Callers get the real renderer, or none: vanilla and Embeddium both leave a block entity without one out of its section. */
@Mixin(BlockEntityRenderDispatcher.class)
public abstract class RendererLookupMixin {
    // Named explicitly: the build has no MixinExtras annotation processor, so nothing would reach the refmap.
    @ModifyReturnValue(method = {"m_112265_", "getRenderer"}, at = @At("RETURN"), remap = false)
    private <E extends BlockEntity> BlockEntityRenderer<E> sdbf$lookUp(BlockEntityRenderer<E> renderer, E blockEntity) {
        var actual = LazyRenderers.unwrap(renderer);
        return EmptyRenderers.drawsNothing(actual, blockEntity) || ExtraEmptyRenderers.alwaysEmpty(actual) ? null : actual;
    }
}
