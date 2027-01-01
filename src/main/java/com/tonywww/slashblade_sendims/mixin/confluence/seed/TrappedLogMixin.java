package com.tonywww.slashblade_sendims.mixin.confluence.seed;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "org.confluence.mod.util.OverworldUtils", remap = false)
public abstract class TrappedLogMixin {
    // TreeFeature supplies a real ServerLevel for sapling growth and a WorldGenRegion for terrain.
    @WrapOperation(method = "replaceLogBoulder", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/util/RandomSource;m_188503_(I)I"))
    private static int sendims$onlyWorldgen(RandomSource random, int bound, Operation<Integer> original,
                                            WorldGenLevel level, BlockPos pos, BlockState state, int flags,
                                            Operation<Boolean> place) {
        return level instanceof WorldGenRegion && pos.getY() < 280 ? original.call(random, 20) : 1;
    }
}
