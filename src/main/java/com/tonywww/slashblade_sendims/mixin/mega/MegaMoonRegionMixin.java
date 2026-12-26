package com.tonywww.slashblade_sendims.mixin.mega;

import com.tonywww.slashblade_sendims.worldgen.mega.airport.MoonAirport;
import net.minecraft.server.level.WorldGenRegion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** One region per decoration pass, even when a worker is used for different worlds. */
@Mixin(WorldGenRegion.class)
public abstract class MegaMoonRegionMixin implements MoonAirport.WorkArea {
    @Unique private boolean sdbf$moonWorks;

    @Override public void sdbf$markAirport() { sdbf$moonWorks = true; }
    @Override public boolean sdbf$isAirport() { return sdbf$moonWorks; }
}
