package com.tonywww.slashblade_sendims.mixin.confluence;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "org.confluence.lib.common.worldgen.structure.GridPiece", remap = false)
abstract class GridPieceMixin {
    // GridPiece decodes its own block map and writes directly, bypassing the vanilla clip.
    @Redirect(method = {"m_213694_", "postProcess"}, require = 1, allow = 1,
            at = @At(value = "INVOKE", remap = true,
                    target = "Lnet/minecraft/world/level/WorldGenLevel;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"))
    private boolean sendims$protectBedrock(WorldGenLevel level, BlockPos pos, BlockState state, int flags) {
        if (pos.getY() <= level.getMinBuildHeight() || pos.getY() >= level.getMaxBuildHeight()
                || level.getBlockState(pos).is(Blocks.BEDROCK)) return false;
        return level.setBlock(pos, state, flags);
    }
}
