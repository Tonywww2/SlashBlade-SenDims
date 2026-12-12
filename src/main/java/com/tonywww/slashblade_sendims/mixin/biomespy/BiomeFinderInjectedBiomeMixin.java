package com.tonywww.slashblade_sendims.mixin.biomespy;

import com.mojang.datafixers.util.Pair;
import com.tonywww.slashblade_sendims.compat.biomespy.InjectedBiomeSearch;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Predicate;

/** 目标群系不在参数表里时（例如 Confluence 注入的邪恶群系），群系搜索改走原版逐点搜索，见 InjectedBiomeSearch。 */
@Pseudo
@Mixin(targets = "com.moepus.biomespy.biome.BiomeFinder", remap = false)
public abstract class BiomeFinderInjectedBiomeMixin {
    @Inject(method = "findClosestBiome3d", at = @At("HEAD"), cancellable = true, remap = false)
    private static void sendims$searchInjectedBiomes(BlockPos pos, int radius, int horizontalStep, int verticalStep,
                                                     Predicate<Holder<Biome>> predicate, Climate.Sampler sampler,
                                                     LevelReader level, MultiNoiseBiomeSource source,
                                                     CallbackInfoReturnable<Pair<BlockPos, Holder<Biome>>> cir) {
        if (InjectedBiomeSearch.needsVanillaSearch(source, predicate)) {
            cir.setReturnValue(InjectedBiomeSearch.search(source, pos, radius, horizontalStep, verticalStep,
                    predicate, sampler, level));
        }
    }
}
