package com.tonywww.slashblade_sendims.mixin.confluence.seed;

import com.tonywww.slashblade_sendims.seed.BeeGroves;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.grower.AbstractTreeGrower;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractTreeGrower.class)
public abstract class BeeGrowerMixin {
    @Inject(method = "growTree", at = @At("RETURN"))
    private void sendims$islandBee(ServerLevel level, ChunkGenerator generator, BlockPos pos, BlockState sapling,
                                   RandomSource random, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) BeeGroves.islandTree(level, pos, sapling, random);
    }
}
