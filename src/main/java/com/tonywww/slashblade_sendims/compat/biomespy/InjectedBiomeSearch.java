package com.tonywww.slashblade_sendims.compat.biomespy;

import com.mojang.datafixers.util.Pair;
import com.tonywww.slashblade_sendims.mixin.minecraft.MultiNoiseBiomeSourceInvoker;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;

import javax.annotation.Nullable;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * BiomeSpy 接管了 multi_noise 维度的群系搜索（/locate biome、自然指南针），但只认群系源参数表里的群系：
 * 先按参数表算目标群系的气候外包框做预筛，再按参数表取最近条目，不经过 getNoiseBiome。
 * 其他模组在 getNoiseBiome 里额外放进去的群系（Confluence 的腐化、猩红、发光蘑菇）因此永远找不到。
 * 目标里有参数表之外的群系时，改用原版的逐点搜索；目标都在参数表里时仍交给 BiomeSpy。
 */
public final class InjectedBiomeSearch {
    private InjectedBiomeSearch() {
    }

    public static boolean needsVanillaSearch(MultiNoiseBiomeSource source, Predicate<Holder<Biome>> predicate) {
        Set<Holder<Biome>> listed = ((MultiNoiseBiomeSourceInvoker) source).sendims$collectPossibleBiomes()
                .collect(Collectors.toSet());
        for (Holder<Biome> biome : source.possibleBiomes()) {
            if (predicate.test(biome) && !listed.contains(biome)) return true;
        }
        return false;
    }

    /** 与原版 BiomeSource.findClosestBiome3d 相同。 */
    @Nullable
    public static Pair<BlockPos, Holder<Biome>> search(MultiNoiseBiomeSource source, BlockPos pos, int radius,
                                                       int horizontalStep, int verticalStep,
                                                       Predicate<Holder<Biome>> predicate,
                                                       Climate.Sampler sampler, LevelReader level) {
        Set<Holder<Biome>> targets = source.possibleBiomes().stream().filter(predicate)
                .collect(Collectors.toUnmodifiableSet());
        if (targets.isEmpty()) return null;
        int rings = Math.floorDiv(radius, horizontalStep);
        int[] heights = Mth.outFromOrigin(pos.getY(), level.getMinBuildHeight() + 1, level.getMaxBuildHeight(),
                verticalStep).toArray();
        for (BlockPos.MutableBlockPos offset : BlockPos.spiralAround(BlockPos.ZERO, rings, Direction.EAST, Direction.SOUTH)) {
            int x = pos.getX() + offset.getX() * horizontalStep;
            int z = pos.getZ() + offset.getZ() * horizontalStep;
            int quartX = QuartPos.fromBlock(x);
            int quartZ = QuartPos.fromBlock(z);
            for (int y : heights) {
                Holder<Biome> biome = source.getNoiseBiome(quartX, QuartPos.fromBlock(y), quartZ, sampler);
                if (targets.contains(biome)) return Pair.of(new BlockPos(x, y, z), biome);
            }
        }
        return null;
    }
}
