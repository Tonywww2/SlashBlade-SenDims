package com.tonywww.slashblade_sendims.mixin.titan;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.tonywww.titan_moon.worldgen.structure.TitanStructurePiece", remap = false)
abstract class TitanStructurePieceMixin {
    @Shadow private BlockPos origin;

    // postProcess can snap the origin back down to the seabed and replace the
    // chunk clip with a freshly computed piece box. Raise both together.
    @ModifyVariable(method = "buildDerrick", at = @At("HEAD"), argsOnly = true,
            ordinal = 0, require = 1, allow = 1)
    private BoundingBox sendims$keepDerrickAboveFloor(BoundingBox box, WorldGenLevel level,
            BoundingBox clip, RandomSource random) {
        int lift = level.getMinBuildHeight() + 9 - origin.getY();
        if (lift <= 0) return box;
        origin = origin.above(lift);
        return box.moved(0, lift, 0);
    }

    @Inject(method = "put", at = @At("HEAD"), cancellable = true, require = 1)
    private void sendims$protectTitanFloor(WorldGenLevel level, BlockState state, BlockPos pos,
            BoundingBox clip, CallbackInfo ci) {
        int height = pos.getY() - level.getMinBuildHeight();
        if (height <= 0 || (height < 5 && clip.isInside(pos) && level.getBlockState(pos).is(Blocks.BEDROCK))) {
            ci.cancel();
        }
    }
}
