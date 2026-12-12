package com.tonywww.slashblade_sendims.mixin.debug;

import com.tonywww.slashblade_sendims.debug.PlacementDebugger;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 方块放置调试（PlacementDebugger）：服务端实际执行的放置、挖掘和破坏。 */
@Mixin(ServerPlayerGameMode.class)
public abstract class PlacementDebugGameModeMixin {
    @Shadow
    protected ServerLevel level;
    @Shadow
    @Final
    protected ServerPlayer player;

    @Inject(method = "useItemOn", at = @At("HEAD"))
    private void sendims$useItemOnHead(ServerPlayer player, Level level, ItemStack stack, InteractionHand hand, BlockHitResult hit,
                                       CallbackInfoReturnable<InteractionResult> cir) {
        if (!PlacementDebugger.enabled) return;
        BlockPos pos = hit.getBlockPos();
        PlacementDebugger.log("server useItemOn start stack={} hand={} mode={} target={} adjacent={}",
                PlacementDebugger.item(stack), hand, ((ServerPlayerGameMode) (Object) this).getGameModeForPlayer(),
                PlacementDebugger.state(level.getBlockState(pos)), PlacementDebugger.state(level.getBlockState(pos.relative(hit.getDirection()))));
    }

    @Inject(method = "useItemOn", at = @At("RETURN"))
    private void sendims$useItemOnReturn(ServerPlayer player, Level level, ItemStack stack, InteractionHand hand, BlockHitResult hit,
                                         CallbackInfoReturnable<InteractionResult> cir) {
        if (!PlacementDebugger.enabled) return;
        BlockPos pos = hit.getBlockPos();
        PlacementDebugger.log("server useItemOn result={} stackNow={} target={} adjacent={}",
                cir.getReturnValue(), PlacementDebugger.item(stack),
                PlacementDebugger.state(level.getBlockState(pos)), PlacementDebugger.state(level.getBlockState(pos.relative(hit.getDirection()))));
    }

    @Inject(method = "handleBlockBreakAction", at = @At("HEAD"))
    private void sendims$breakActionHead(BlockPos pos, ServerboundPlayerActionPacket.Action action, Direction face, int maxBuildHeight, int sequence,
                                         CallbackInfo ci) {
        if (!PlacementDebugger.enabled) return;
        PlacementDebugger.log("server handleBlockBreakAction {} at {} state={} mode={}", action, PlacementDebugger.pos(pos),
                PlacementDebugger.state(this.level.getBlockState(pos)), ((ServerPlayerGameMode) (Object) this).getGameModeForPlayer());
    }

    @Inject(method = "destroyBlock", at = @At("HEAD"))
    private void sendims$destroyHead(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (!PlacementDebugger.enabled) return;
        PlacementDebugger.log("server destroyBlock start at {} state={} {}", PlacementDebugger.pos(pos),
                PlacementDebugger.state(this.level.getBlockState(pos)), PlacementDebugger.hand(this.player));
    }

    @Inject(method = "destroyBlock", at = @At("RETURN"))
    private void sendims$destroyReturn(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (!PlacementDebugger.enabled) return;
        PlacementDebugger.log("server destroyBlock result={} state={}", cir.getReturnValue(), PlacementDebugger.state(this.level.getBlockState(pos)));
    }
}
