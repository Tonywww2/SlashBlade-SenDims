package com.tonywww.slashblade_sendims.mixin.minecraft;

import net.minecraft.world.level.levelgen.DensityFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net.minecraft.world.level.levelgen.DensityFunctions$Ap2")
public interface DeepOneBinaryAccessor {
    @Accessor("argument1")
    DensityFunction sendims$first();

    @Accessor("argument2")
    DensityFunction sendims$second();
}
