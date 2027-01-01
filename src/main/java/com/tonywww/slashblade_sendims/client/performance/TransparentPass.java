package com.tonywww.slashblade_sendims.client.performance;

import com.brandon3055.brandonscore.client.render.BlockEntityRendererTransparent;
import com.tonywww.slashblade_sendims.mixin.minecraft.BlockEntityRenderDispatcherAccessor;
import net.minecraft.client.Minecraft;

/** Scope the fast path to the one Brandon's Core caller, not other users of the same iterator. */
public final class TransparentPass {
    private static Object lastRenderers;
    private static boolean allGlobal;
    public static boolean onlyGlobal;

    private TransparentPass() {}

    public static void begin() {
        var table = ((BlockEntityRenderDispatcherAccessor) Minecraft.getInstance()
                .getBlockEntityRenderDispatcher()).sdbf$renderers();
        // Forge replaces the immutable registry on resource reload. Recheck mutable replacements.
        if (table != lastRenderers) {
            allGlobal = true;
            // Lightspeed's wrappers stay closed here, opening them would create every renderer at once.
            // The reactor core has the only transparent renderer in this pack.
            for (var renderer : table.values()) {
                if (renderer instanceof BlockEntityRendererTransparent<?> &&
                        !renderer.getClass().getName().equals("com.brandon3055.draconicevolution.client.render.tile.RenderTileReactorCore")) {
                    allGlobal = false;
                    break;
                }
            }
            lastRenderers = table instanceof com.google.common.collect.ImmutableMap<?, ?> ? table : null;
        }
        // RenderTileReactorCore.shouldRenderOffScreen always returns true in this pack.
        onlyGlobal = allGlobal;
    }
}
