package com.tonywww.slashblade_sendims.network;

import com.tonywww.slashblade_sendims.items.EstusFlask;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Request only. The server selects an owned flask and checks its shared cooldown. */
public record UseEstusPacket() {
    public static void encode(UseEstusPacket packet, FriendlyByteBuf buffer) {}

    public static UseEstusPacket decode(FriendlyByteBuf buffer) {
        return new UseEstusPacket();
    }

    public static void handle(UseEstusPacket packet, Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context ctx = context.get();
        ServerPlayer player = ctx.getSender();
        if (player != null) ctx.enqueueWork(() -> EstusFlask.useCarried(player));
        ctx.setPacketHandled(true);
    }
}
