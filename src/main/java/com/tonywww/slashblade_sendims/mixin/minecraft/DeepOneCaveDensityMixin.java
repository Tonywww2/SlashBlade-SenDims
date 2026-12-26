package com.tonywww.slashblade_sendims.mixin.minecraft;

import com.tonywww.slashblade_sendims.worldgen.DeepOneCaveCell;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.NoiseChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Short-circuit the saturated part of sdbf:level_1/caves/spaghetti_2d after noise seeding. */
@Mixin(NoiseChunk.class)
abstract class DeepOneCaveDensityMixin {
    @Unique
    private static final ResourceLocation sendims$deepOneNoise =
            new ResourceLocation("sdbf", "deep_realm_level_1");

    // Rewrite before the wrapped-function lookup. The second pass over finalDensity
    // must find the same cell cache, including its shared cache_once thickness.
    @ModifyVariable(method = "wrap", at = @At("HEAD"), argsOnly = true)
    private DensityFunction sendims$boundCaveMaximum(DensityFunction node) {
        if (!(node instanceof DensityFunctions.MarkerOrMarked marker)
                || !(marker.wrapped() instanceof DeepOneClampAccessor clamp)
                || node.minValue() != -2.0 || node.maxValue() != 2.0
                || !(clamp.sendims$clampInput() instanceof DeepOneBinaryAccessor max)
                || !(max.sendims$first() instanceof DeepOneBinaryAccessor sum)
                || !(sum.sendims$first() instanceof DeepOneSamplerAccessor sampler)
                || !sampler.sendims$scaledNoise().noiseData().is(sendims$deepOneNoise)) {
            return node;
        }

        DensityFunction modulator = sampler.sendims$scaledInput();
        if (modulator instanceof DensityFunctions.HolderHolder ref) modulator = ref.function().value();
        DensityFunction scaled = max.sendims$first();
        DensityFunction cube = max.sendims$second();
        DensityFunction cubeType = DensityFunctions.zero().cube();
        if (!node.equals(DensityFunctions.cacheAllInCell(marker.wrapped()))
                || !clamp.sendims$clampInput().equals(DensityFunctions.max(scaled, cube))
                || !scaled.equals(DensityFunctions.add(sum.sendims$first(), sum.sendims$second()))
                || modulator.getClass() != DensityFunctions.noise(sampler.sendims$scaledNoise().noiseData()).getClass()
                || cube.getClass() != cubeType.getClass() || cube.codec() != cubeType.codec()
                || cube.maxValue() < 2.0) {
            return node;
        }

        return DensityFunctions.cacheAllInCell(new DeepOneCaveCell(
                marker.wrapped(), sum.sendims$first(), sum.sendims$second(), cube));
    }
}
