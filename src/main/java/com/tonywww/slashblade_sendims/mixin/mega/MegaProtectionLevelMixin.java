package com.tonywww.slashblade_sendims.mixin.mega;

import com.tonywww.slashblade_sendims.worldgen.mega.MegaProtectionBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
public abstract class MegaProtectionLevelMixin {
    @Inject(method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z",
            at = @At("HEAD"), cancellable = true)
    private void sendims$guardWrite(BlockPos pos, BlockState state, int flags, int depth,
                                    CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof ServerLevel level && MegaProtectionBlocks.preventWrite(level, pos, state))
            cir.setReturnValue(false);
    }

    // destroyBlock drops resources before calling setBlock.
    @Inject(method = "destroyBlock(Lnet/minecraft/core/BlockPos;ZLnet/minecraft/world/entity/Entity;I)Z",
            at = @At("HEAD"), cancellable = true)
    private void sendims$guardDestroy(BlockPos pos, boolean drops, Entity breaker, int depth,
                                      CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof ServerLevel level && MegaProtectionBlocks.preventDestroy(level, pos, breaker))
            cir.setReturnValue(false);
    }
}
