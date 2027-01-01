package com.tonywww.slashblade_sendims.mixin.empty;

import net.p3pp3rf1y.sophisticatedstorage.client.render.SimpleMaterialOverlayRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(value = SimpleMaterialOverlayRenderer.class, remap = false)
public interface StorageOverlayInvoker {
    @Invoker("holdsStorageToolThatShowsHiddenOverlay")
    static boolean sdbf$showsHiddenOverlay() {
        return true; // Delegate hidden overlays if this invoker is unavailable.
    }
}
