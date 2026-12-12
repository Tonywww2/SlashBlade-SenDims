package com.tonywww.slashblade_sendims.mixin.debug;

import com.tonywww.slashblade_sendims.client.debug.PlacementDebuggerClient;
import com.tonywww.slashblade_sendims.debug.PlacementDebugger;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 方块放置调试（PlacementDebugger）：客户端选中的格子、发出的放置和挖掘，以及客户端预测后看到的方块。 */
@Mixin(MultiPlayerGameMode.class)
public abstract class PlacementDebugClientGameModeMixin {
    @Shadow
    private int carriedIndex;
    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(method = "ensureHasSentCarriedItem", at = @At("HEAD"))
    private void sendims$carried(CallbackInfo ci) {
        if (!PlacementDebugger.enabled || this.minecraft.player == null) return;
        int selected = this.minecraft.player.getInventory().selected;
        if (selected != this.carriedIndex) {
            PlacementDebugger.log("client -> SetCarriedItem slot={} (last sent {})", selected, this.carriedIndex);
        }
    }

    @Inject(method = "useItemOn", at = @At("HEAD"))
    private void sendims$useItemOnHead(LocalPlayer player, InteractionHand hand, BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
        if (!PlacementDebugger.enabled) return;
        Level level = player.level();
        BlockPos pos = hit.getBlockPos();
        BlockPos adjacent = pos.relative(hit.getDirection());
        PlacementDebugger.rememberClient(pos);
        PlacementDebugger.rememberClient(adjacent);
        PlacementDebugger.log("client -> useItemOn hand={} {} lastSentSlot={} hit={} face={} target={} adjacent={}",
                hand, PlacementDebugger.hand(player), this.carriedIndex, PlacementDebugger.pos(pos), hit.getDirection(),
                PlacementDebugger.state(level.getBlockState(pos)), PlacementDebugger.state(level.getBlockState(adjacent)));
    }

    @Inject(method = "useItemOn", at = @At("RETURN"))
    private void sendims$useItemOnReturn(LocalPlayer player, InteractionHand hand, BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
        if (!PlacementDebugger.enabled) return;
        Level level = player.level();
        BlockPos pos = hit.getBlockPos();
        BlockPos adjacent = pos.relative(hit.getDirection());
        PlacementDebugger.log("client useItemOn result={} predicted target={} adjacent={}", cir.getReturnValue(),
                PlacementDebugger.state(level.getBlockState(pos)), PlacementDebugger.state(level.getBlockState(adjacent)));
        PlacementDebuggerClient.follow(pos, "use-target");
        PlacementDebuggerClient.follow(adjacent, "use-adjacent");
    }

    @Inject(method = "startDestroyBlock", at = @At("HEAD"))
    private void sendims$startDestroy(BlockPos pos, Direction face, CallbackInfoReturnable<Boolean> cir) {
        if (!PlacementDebugger.enabled || this.minecraft.player == null || this.minecraft.level == null) return;
        PlacementDebugger.rememberClient(pos);
        PlacementDebugger.log("client -> startDestroyBlock at {} state={} {}", PlacementDebugger.pos(pos),
                PlacementDebugger.state(this.minecraft.level.getBlockState(pos)), PlacementDebugger.hand(this.minecraft.player));
    }

    @Inject(method = "destroyBlock", at = @At("RETURN"))
    private void sendims$destroyReturn(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (!PlacementDebugger.enabled || this.minecraft.level == null) return;
        PlacementDebugger.rememberClient(pos);
        PlacementDebugger.log("client destroyBlock (predicted) result={} state={}", cir.getReturnValue(),
                PlacementDebugger.state(this.minecraft.level.getBlockState(pos)));
        PlacementDebuggerClient.follow(pos, "dig");
    }
}
