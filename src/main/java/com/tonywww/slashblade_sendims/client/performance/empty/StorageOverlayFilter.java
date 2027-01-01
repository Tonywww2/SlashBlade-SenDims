package com.tonywww.slashblade_sendims.client.performance.empty;

import com.tonywww.slashblade_sendims.mixin.empty.StorageOverlayInvoker;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.block.ControllerBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.block.ISimpleMaterialHolder;
import net.p3pp3rf1y.sophisticatedstorage.init.ModItems;

/** Sophisticated Storage 1.5.32.2285 uses the same hidden-material pass on ports and controllers. */
public final class StorageOverlayFilter {
    private StorageOverlayFilter() {}

    public static boolean emptyOverlay(BlockEntity be) {
        // Preserve the renderer's own tool-mode cache, including its refresh on the first hidden overlay.
        return be instanceof ISimpleMaterialHolder holder
                && (!holder.isOverlayHidden() || !StorageOverlayInvoker.sdbf$showsHiddenOverlay());
    }

    public static boolean emptyController(BlockEntity be) {
        if (!(be instanceof ControllerBlockEntity) || !emptyOverlay(be)) return false;
        var player = Minecraft.getInstance().player;
        if (player == null) return true;

        // ControllerRenderer also draws links and debug info independently of the cached overlay mode.
        // Match InventoryHelper.getItemFromEitherHand without creating optionals or capturing consumers.
        var main = player.getMainHandItem().getItem();
        var off = player.getOffhandItem().getItem();
        var debug = ModItems.DEBUG_TOOL.get();
        var storage = ModItems.STORAGE_TOOL.get();
        return main != debug && off != debug && main != storage && off != storage;
    }
}
