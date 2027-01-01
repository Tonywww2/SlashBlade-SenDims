package com.tonywww.slashblade_sendims.mixin.flywheelshowcase;

import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Invoker;

@Pseudo
@Mixin(targets = {
        "net.tracen.umapyoi.block.entity.UmaPedestalBlockEntity",
        "net.tracen.umapyoi.block.entity.SupportAlbumPedestalBlockEntity",
        "net.tracen.umapyoi.block.entity.SilverUmaPedestalBlockEntity",
        "net.tracen.umapyoi.block.entity.SilverSupportAlbumPedestalBlockEntity"
}, remap = false)
public interface UmaPedestalAccessor {
    @Invoker("getStoredItem") ItemStack sdbf$storedItem();
    @Invoker("getAnimationTime") int sdbf$animationTime();
}
