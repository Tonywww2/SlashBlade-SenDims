package com.tonywww.slashblade_sendims.mixin.debug;

import com.tonywww.slashblade_sendims.debug.PlacementDebugger;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 方块放置调试（PlacementDebugger）：最近操作位置上的每一次 setBlock，带调用栈和区块段存储情况；写入失败时再记一次写后的存储情况。 */
@Mixin(Level.class)
public abstract class PlacementDebugLevelMixin {
    private static final String SET_BLOCK = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z";

    @Inject(method = SET_BLOCK, at = @At("HEAD"))
    private void sendims$setBlock(BlockPos pos, BlockState state, int flags, int recursionLeft, CallbackInfoReturnable<Boolean> cir) {
        if (!PlacementDebugger.enabled || !sendims$watched(pos)) return;
        Level level = (Level) (Object) this;
        PlacementDebugger.log("{} setBlock {} {} -> {} flags={} before[{}] by {}", level.isClientSide() ? "client" : "server",
                PlacementDebugger.pos(pos), PlacementDebugger.state(level.getBlockState(pos)), PlacementDebugger.state(state), flags,
                PlacementDebugger.sectionInfo(level, pos, state), PlacementDebugger.trace());
    }

    @Inject(method = SET_BLOCK, at = @At("RETURN"))
    private void sendims$setBlockResult(BlockPos pos, BlockState state, int flags, int recursionLeft, CallbackInfoReturnable<Boolean> cir) {
        if (!PlacementDebugger.enabled || cir.getReturnValue() || !sendims$watched(pos)) return;
        Level level = (Level) (Object) this;
        PlacementDebugger.log("{} setBlock FAILED {} wanted {} now {} after[{}]", level.isClientSide() ? "client" : "server",
                PlacementDebugger.pos(pos), PlacementDebugger.state(state), PlacementDebugger.state(level.getBlockState(pos)),
                PlacementDebugger.sectionInfo(level, pos, state));
    }

    private boolean sendims$watched(BlockPos pos) {
        return ((Level) (Object) this).isClientSide() ? PlacementDebugger.nearRecentClient(pos) : PlacementDebugger.nearRecentServer(pos);
    }
}
