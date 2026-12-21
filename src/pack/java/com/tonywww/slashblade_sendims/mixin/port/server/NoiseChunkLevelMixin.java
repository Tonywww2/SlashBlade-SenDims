package com.tonywww.slashblade_sendims.mixin.port.server;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

@Pseudo
@Mixin(targets = {"net.minecraft.world.level.levelgen.NoiseChunk"}, remap = false, priority = 1000)
public abstract class NoiseChunkLevelMixin {
    @Unique private ResourceKey<Level> sdbf$level;

    public ResourceKey<Level> getLevel() { return sdbf$level; }
}
