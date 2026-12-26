package com.tonywww.slashblade_sendims.mixin.mega;

import com.tonywww.slashblade_sendims.worldgen.mega.MegaProtectionBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FlowingFluid.class)
public abstract class MegaProtectionFluidMixin {
    @Inject(method = "spreadTo", at = @At("HEAD"), cancellable = true)
    private void sendims$beforeFluidDrops(LevelAccessor world, BlockPos pos, BlockState target, Direction direction,
                                          FluidState fluid, CallbackInfo ci) {
        if (world instanceof ServerLevel level && level.getServer().isSameThread()
                && MegaProtectionBlocks.protectedCell(level, pos)) ci.cancel();
    }
}
