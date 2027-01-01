package com.tonywww.slashblade_sendims.mixin.flywheelshowcase;

import net.minecraftforge.items.ItemStackHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Accessor;

@Pseudo
@Mixin(targets = "igentuman.nc.block.entity.ChargingStationBE", remap = false)
public interface ChargingStationAccessor {
    @Accessor("items") ItemStackHandler sdbf$items();
}
