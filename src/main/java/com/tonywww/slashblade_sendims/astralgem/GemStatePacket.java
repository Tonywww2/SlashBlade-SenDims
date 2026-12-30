package com.tonywww.slashblade_sendims.astralgem;

import com.tonywww.slashblade_sendims.SenDims;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Supplier;

/** 主世界是否夜晚、玩家攻击力：客户端自己拿不到，界面里的实时分数要用。每秒检查一次，变了才发。 */
public record GemStatePacket(boolean night, double attack) {
    private static final Map<Player, GemStatePacket> SENT = new WeakHashMap<>();

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.tickCount % 20 != 0) return;
        if (!(event.player instanceof ServerPlayer player)) return;
        double attack = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        GemStatePacket now = new GemStatePacket(GemState.night(player), attack);
        if (now.equals(SENT.put(player, now))) return;
        SenDims.NETWORK.send(PacketDistributor.PLAYER.with(() -> player), now);
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeBoolean(night);
        buffer.writeDouble(attack);
    }

    public static GemStatePacket decode(FriendlyByteBuf buffer) {
        return new GemStatePacket(buffer.readBoolean(), buffer.readDouble());
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> {
            GemState.clientNight = night;
            GemState.clientAttack = attack;
        });
        context.get().setPacketHandled(true);
    }
}
