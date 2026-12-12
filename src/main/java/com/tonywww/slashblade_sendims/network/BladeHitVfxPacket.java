package com.tonywww.slashblade_sendims.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * 新特效刀的命中：同一 tick 内同一持刀者的命中合成一个包，发给能看到持刀者的玩家。
 *
 * @param user    持刀者实体 ID
 * @param flags   {@link #CRIT}、{@link #FINISHER}、{@link #SLASH_ART}
 * @param targets 被命中实体 ID
 * @param points  每个目标的命中点（服务端估的，客户端找不到实体时用），长度为 3 × 目标数
 */
public record BladeHitVfxPacket(int user, int flags, int[] targets, float[] points) {
    public static final int CRIT = 1, FINISHER = 2, SLASH_ART = 4;
    public static final int MAX_TARGETS = 24;

    public static void encode(BladeHitVfxPacket packet, FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.user);
        buffer.writeByte(packet.flags);
        int n = Math.min(MAX_TARGETS, packet.targets.length);
        buffer.writeVarInt(n);
        for (int i = 0; i < n; i++) {
            buffer.writeVarInt(packet.targets[i]);
            buffer.writeFloat(packet.points[i * 3]);
            buffer.writeFloat(packet.points[i * 3 + 1]);
            buffer.writeFloat(packet.points[i * 3 + 2]);
        }
    }

    public static BladeHitVfxPacket decode(FriendlyByteBuf buffer) {
        int user = buffer.readVarInt();
        int flags = buffer.readByte();
        int n = Math.min(MAX_TARGETS, buffer.readVarInt());
        int[] targets = new int[n];
        float[] points = new float[n * 3];
        for (int i = 0; i < n; i++) {
            targets[i] = buffer.readVarInt();
            points[i * 3] = buffer.readFloat();
            points[i * 3 + 1] = buffer.readFloat();
            points[i * 3 + 2] = buffer.readFloat();
        }
        return new BladeHitVfxPacket(user, flags, targets, points);
    }

    public static void handle(BladeHitVfxPacket packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.tonywww.slashblade_sendims.client.bladevfx.BladeHitClient.accept(packet)));
        context.setPacketHandled(true);
    }
}
