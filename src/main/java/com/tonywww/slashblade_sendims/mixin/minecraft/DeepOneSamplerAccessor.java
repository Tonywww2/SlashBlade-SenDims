package com.tonywww.slashblade_sendims.mixin.minecraft;

import net.minecraft.world.level.levelgen.DensityFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net.minecraft.world.level.levelgen.DensityFunctions$WeirdScaledSampler")
public interface DeepOneSamplerAccessor {
    @Accessor("input")
    DensityFunction sendims$scaledInput();

    @Accessor("noise")
    DensityFunction.NoiseHolder sendims$scaledNoise();
}
