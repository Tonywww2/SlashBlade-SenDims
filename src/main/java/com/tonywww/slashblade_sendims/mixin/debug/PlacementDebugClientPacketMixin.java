package com.tonywww.slashblade_sendims.mixin.debug;

import com.tonywww.slashblade_sendims.debug.PlacementDebugger;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockChangedAckPacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 方块放置调试（PlacementDebugger）：客户端收到的、最近操作位置附近的方块更新和预测确认。 */
@Mixin(ClientPacketListener.class)
public abstract class PlacementDebugClientPacketMixin {
    private static final String ENSURE_THREAD = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/util/thread/BlockableEventLoop;)V";

    @Inject(method = "handleBlockUpdate", at = @At(value = "INVOKE", target = ENSURE_THREAD, shift = At.Shift.AFTER))
    private void sendims$blockUpdate(ClientboundBlockUpdatePacket packet, CallbackInfo ci) {
        if (!PlacementDebugger.enabled || !PlacementDebugger.nearRecentClient(packet.getPos())) return;
        PlacementDebugger.log("client <- BlockUpdate {} {}", PlacementDebugger.pos(packet.getPos()), PlacementDebugger.state(packet.getBlockState()));
    }

    @Inject(method = "handleChunkBlocksUpdate", at = @At(value = "INVOKE", target = ENSURE_THREAD, shift = At.Shift.AFTER))
    private void sendims$sectionUpdate(ClientboundSectionBlocksUpdatePacket packet, CallbackInfo ci) {
        if (!PlacementDebugger.enabled) return;
        packet.runUpdates((pos, state) -> {
            if (PlacementDebugger.nearRecentClient(pos)) {
                PlacementDebugger.log("client <- SectionUpdate {} {}", PlacementDebugger.pos(pos), PlacementDebugger.state(state));
            }
        });
    }

    @Inject(method = "handleBlockChangedAck", at = @At(value = "INVOKE", target = ENSURE_THREAD, shift = At.Shift.AFTER))
    private void sendims$changedAck(ClientboundBlockChangedAckPacket packet, CallbackInfo ci) {
        if (!PlacementDebugger.enabled) return;
        PlacementDebugger.log("client <- BlockChangedAck seq={}", packet.sequence());
    }
}
