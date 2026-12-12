package com.tonywww.slashblade_sendims.mixin.debug;

import com.tonywww.slashblade_sendims.debug.PlacementDebugger;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 方块放置调试（PlacementDebugger）：方块物品自己算出来要放什么方块、放到哪里、结果如何（客户端和服务端都记）。 */
@Mixin(BlockItem.class)
public abstract class PlacementDebugBlockItemMixin {
    @Inject(method = "place", at = @At("HEAD"))
    private void sendims$placeHead(BlockPlaceContext context, CallbackInfoReturnable<InteractionResult> cir) {
        if (!PlacementDebugger.enabled || context.getPlayer() == null) return;
        PlacementDebugger.log("{} BlockItem.place start item={} at {} replaceClicked={} canPlace={} current={}",
                side(context), PlacementDebugger.item(context.getItemInHand()), PlacementDebugger.pos(context.getClickedPos()),
                context.replacingClickedOnBlock(), context.canPlace(),
                PlacementDebugger.state(context.getLevel().getBlockState(context.getClickedPos())));
    }

    @Inject(method = "placeBlock", at = @At("HEAD"))
    private void sendims$placeBlock(BlockPlaceContext context, BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (!PlacementDebugger.enabled || context.getPlayer() == null) return;
        PlacementDebugger.log("{} BlockItem.placeBlock wants {} at {}", side(context), PlacementDebugger.state(state),
                PlacementDebugger.pos(context.getClickedPos()));
    }

    @Inject(method = "place", at = @At("RETURN"))
    private void sendims$placeReturn(BlockPlaceContext context, CallbackInfoReturnable<InteractionResult> cir) {
        if (!PlacementDebugger.enabled || context.getPlayer() == null) return;
        PlacementDebugger.log("{} BlockItem.place result={} now={} itemNow={}", side(context), cir.getReturnValue(),
                PlacementDebugger.state(context.getLevel().getBlockState(context.getClickedPos())),
                PlacementDebugger.item(context.getItemInHand()));
    }

    private static String side(BlockPlaceContext context) {
        return context.getLevel().isClientSide() ? "client" : "server";
    }
}
