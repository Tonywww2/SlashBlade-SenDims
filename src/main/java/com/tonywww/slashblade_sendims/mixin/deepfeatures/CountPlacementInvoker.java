package com.tonywww.slashblade_sendims.mixin.deepfeatures;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.CountPlacement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(CountPlacement.class)
public interface CountPlacementInvoker {
    @Invoker("count")
    int sdbf$placementCount(RandomSource random, BlockPos pos);
}
