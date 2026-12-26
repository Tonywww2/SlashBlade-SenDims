package com.tonywww.slashblade_sendims.mixin.mega;

import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.StructureManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The biome alone cannot distinguish the Moon from a custom lunar biome dimension. */
@Mixin(StructureManager.class)
public interface MegaStructureManagerAccessor {
    @Accessor("level")
    LevelAccessor sdbf$airportLevel();
}
