package com.tonywww.slashblade_sendims.network;

import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.client.leader.LeaderParryFeedback;
import mods.flammpfeil.slashblade.capability.inputstate.CapabilityInputState;
import mods.flammpfeil.slashblade.util.InputCommand;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Private action cues. Unlike Leader state, these are never replayed when tracking an entity. */
public record LeaderParryFeedbackPacket(int entityId, Effect effect) {
    public enum Effect { BREAK, ABSORB, RUSH, RISE, LEFT, RIGHT, FORWARD, BACK, SUPER }

    public static void sendMotion(ServerPlayer player, Effect effect) {
        SenDims.NETWORK.send(PacketDistributor.PLAYER.with(() -> player),
                new LeaderParryFeedbackPacket(player.getId(), effect));
    }

    public static void sendDodge(ServerPlayer player) {
        var direction = player.getCapability(CapabilityInputState.INPUT_STATE).map(state -> {
            var keys = state.getCommands();
            if (keys.contains(InputCommand.LEFT)) return Effect.LEFT;
            if (keys.contains(InputCommand.RIGHT)) return Effect.RIGHT;
            if (keys.contains(InputCommand.BACK)) return Effect.BACK;
            return Effect.FORWARD;
        }).orElse(Effect.FORWARD);
        sendMotion(player, direction);
    }

    public static void encode(LeaderParryFeedbackPacket message, FriendlyByteBuf buffer) {
        buffer.writeVarInt(message.entityId);
        buffer.writeEnum(message.effect);
    }

    public static LeaderParryFeedbackPacket decode(FriendlyByteBuf buffer) {
        return new LeaderParryFeedbackPacket(buffer.readVarInt(), buffer.readEnum(Effect.class));
    }

    public static void handle(LeaderParryFeedbackPacket message, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> LeaderParryFeedback.accept(message)));
        context.setPacketHandled(true);
    }
}
