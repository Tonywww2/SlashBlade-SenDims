package com.tonywww.slashblade_sendims.client.performance;

import com.ccr4ft3r.lightspeed.client.renderer.LazyBlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Lightspeed registers every block entity renderer behind a wrapper that creates the real one on first use.
 * Code that asks what kind of renderer it got sees only the wrapper: Brandon's Core never drew the reactor core.
 */
public final class LazyRenderers {
    private static final boolean PRESENT = LazyRenderers.class.getClassLoader()
            .getResource("com/ccr4ft3r/lightspeed/client/renderer/LazyBlockEntityRenderer.class") != null;

    private LazyRenderers() {}

    @SuppressWarnings("unchecked")
    public static <E extends BlockEntity> BlockEntityRenderer<E> unwrap(BlockEntityRenderer<E> renderer) {
        return PRESENT ? (BlockEntityRenderer<E>) LazyBlockEntityRenderer.unwrap(renderer) : renderer;
    }
}
