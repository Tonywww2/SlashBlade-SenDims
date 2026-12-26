package com.tonywww.slashblade_sendims.worldgen;

import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseChunk;

/**
 * A chunk-local leaf built after NoiseChunk has bound all samplers and caches.
 * Only the bulk evaluation of clamp(max(scaled + thicknessTerm, cube), -2, 2) changes.
 */
public record DeepOneCaveCell(DensityFunction original, DensityFunction scaled,
                              DensityFunction thicknessTerm, DensityFunction cube)
        implements DensityFunction.SimpleFunction {
    @Override
    public void fillArray(double[] values, ContextProvider provider) {
        if (!(provider instanceof NoiseChunk)) {
            original.fillArray(values, provider);
            return;
        }

        // Fill the shared cache_once array before any scalar reads. Vanilla uses
        // a separate double[] for this ADD operand. Its scaled values fit in the
        // output until each point is consumed, in the same forIndex order.
        thicknessTerm.fillArray(values, provider);
        for (int i = 0; i < values.length; i++) {
            FunctionContext point = provider.forIndex(i);
            double b = cube.compute(point);
            // With b >= 2 even the lower bound on max(a,b) saturates the clamp.
            values[i] = b >= 2.0 ? 2.0
                    : Mth.clamp(Math.max(scaled.compute(point) + values[i], b), -2.0, 2.0);
        }
    }

    @Override public double compute(FunctionContext point) { return original.compute(point); }
    @Override public double minValue() { return original.minValue(); }
    @Override public double maxValue() { return original.maxValue(); }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        throw new UnsupportedOperationException("A bound noise cell cannot be serialized");
    }
}
