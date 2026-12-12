package com.tonywww.slashblade_sendims.mixin.minecraft;

import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.stream.Stream;

/** 群系源参数表里的群系（不含其他模组在 possibleBiomes 里额外加的）。 */
@Mixin(MultiNoiseBiomeSource.class)
public interface MultiNoiseBiomeSourceInvoker {
    @Invoker("collectPossibleBiomes")
    Stream<Holder<Biome>> sendims$collectPossibleBiomes();
}
