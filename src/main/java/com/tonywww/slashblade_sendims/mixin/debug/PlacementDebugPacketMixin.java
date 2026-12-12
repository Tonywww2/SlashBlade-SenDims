package com.tonywww.slashblade_sendims.mixin.debug;

import com.tonywww.slashblade_sendims.debug.PlacementDebugger;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 方块放置调试（PlacementDebugger）：服务端收到的切换格子、右键方块、挖掘数据包。 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class PlacementDebugPacketMixin {
    private static final String ENSURE_THREAD = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/server/level/ServerLevel;)V";

    @Shadow
    public ServerPlayer player;
    @Shadow
    private Vec3 awaitingPositionFromClient;

    @Inject(method = "handleSetCarriedItem", at = @At(value = "INVOKE", target = ENSURE_THREAD, shift = At.Shift.AFTER))
    private void sendims$carriedBefore(ServerboundSetCarriedItemPacket packet, CallbackInfo ci) {
        if (!PlacementDebugger.enabled) return;
        PlacementDebugger.log("server <- SetCarriedItem slot={} (was {})", packet.getSlot(), this.player.getInventory().selected);
    }

    @Inject(method = "handleSetCarriedItem", at = @At("TAIL"))
    private void sendims$carriedAfter(ServerboundSetCarriedItemPacket packet, CallbackInfo ci) {
        if (!PlacementDebugger.enabled) return;
        PlacementDebugger.log("server SetCarriedItem done {}", PlacementDebugger.hand(this.player));
    }

    @Inject(method = "handleUseItemOn", at = @At(value = "INVOKE", target = ENSURE_THREAD, shift = At.Shift.AFTER))
    private void sendims$useItemOnBefore(ServerboundUseItemOnPacket packet, CallbackInfo ci) {
        if (!PlacementDebugger.enabled) return;
        BlockHitResult hit = packet.getHitResult();
        BlockPos pos = hit.getBlockPos();
        BlockPos adjacent = pos.relative(hit.getDirection());
        ServerLevel level = this.player.serverLevel();
        double distance = Math.sqrt(this.player.getEyePosition().distanceToSqr(Vec3.atCenterOf(pos)));
        PlacementDebugger.rememberServer(pos);
        PlacementDebugger.rememberServer(adjacent);
        PlacementDebugger.log("server <- UseItemOn hand={} {} hit={} face={} inside={} seq={} dist={} reach={} awaitingTeleport={} mayInteract={} target={} adjacent={}",
                packet.getHand(), PlacementDebugger.hand(this.player), PlacementDebugger.pos(pos), hit.getDirection(), hit.isInside(),
                packet.getSequence(), String.format("%.2f", distance), this.player.getAttributeValue(ForgeMod.BLOCK_REACH.get()),
                this.awaitingPositionFromClient != null, level.mayInteract(this.player, pos),
                PlacementDebugger.state(level.getBlockState(pos)), PlacementDebugger.state(level.getBlockState(adjacent)));
    }

    @Inject(method = "handleUseItemOn", at = @At("TAIL"))
    private void sendims$useItemOnAfter(ServerboundUseItemOnPacket packet, CallbackInfo ci) {
        if (!PlacementDebugger.enabled) return;
        BlockHitResult hit = packet.getHitResult();
        BlockPos pos = hit.getBlockPos();
        BlockPos adjacent = pos.relative(hit.getDirection());
        ServerLevel level = this.player.serverLevel();
        PlacementDebugger.log("server UseItemOn done -> client gets target={} adjacent={} {}",
                PlacementDebugger.state(level.getBlockState(pos)), PlacementDebugger.state(level.getBlockState(adjacent)),
                PlacementDebugger.hand(this.player));
        PlacementDebugger.watchServer(level, pos, "use-target");
        PlacementDebugger.watchServer(level, adjacent, "use-adjacent");
    }

    @Inject(method = "handlePlayerAction", at = @At(value = "INVOKE", target = ENSURE_THREAD, shift = At.Shift.AFTER))
    private void sendims$actionBefore(ServerboundPlayerActionPacket packet, CallbackInfo ci) {
        if (!PlacementDebugger.enabled) return;
        PlacementDebugger.rememberServer(packet.getPos());
        PlacementDebugger.log("server <- PlayerAction {} at {} face={} seq={} state={} {}",
                packet.getAction(), PlacementDebugger.pos(packet.getPos()), packet.getDirection(), packet.getSequence(),
                PlacementDebugger.state(this.player.serverLevel().getBlockState(packet.getPos())), PlacementDebugger.hand(this.player));
    }

    @Inject(method = "handlePlayerAction", at = @At("TAIL"))
    private void sendims$actionAfter(ServerboundPlayerActionPacket packet, CallbackInfo ci) {
        if (!PlacementDebugger.enabled) return;
        ServerLevel level = this.player.serverLevel();
        PlacementDebugger.log("server PlayerAction {} done state={}", packet.getAction(), PlacementDebugger.state(level.getBlockState(packet.getPos())));
        if (packet.getAction() != ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND
                && packet.getAction() != ServerboundPlayerActionPacket.Action.DROP_ITEM
                && packet.getAction() != ServerboundPlayerActionPacket.Action.DROP_ALL_ITEMS
                && packet.getAction() != ServerboundPlayerActionPacket.Action.RELEASE_USE_ITEM) {
            PlacementDebugger.watchServer(level, packet.getPos(), "dig");
        }
    }
}
