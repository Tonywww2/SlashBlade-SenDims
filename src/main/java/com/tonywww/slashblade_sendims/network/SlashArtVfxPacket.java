package com.tonywww.slashblade_sendims.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * SA 施放：客户端按 SA 的 ID 播放对应的特效时间轴。
 *
 * @param user   施放者实体 ID
 * @param art    SA 的 ID
 * @param combo  这次进入的招式
 * @param type   {@code SlashArts.ArtsType} 的序号（普通、Just、超 SA）
 * @param target 锁定目标实体 ID，没有为 -1
 */
public record SlashArtVfxPacket(int user, ResourceLocation art, ResourceLocation combo, int type, int target) {
    public static void encode(SlashArtVfxPacket packet, FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.user);
        buffer.writeResourceLocation(packet.art);
        buffer.writeResourceLocation(packet.combo);
        buffer.writeByte(packet.type);
        buffer.writeVarInt(packet.target + 1);
    }

    public static SlashArtVfxPacket decode(FriendlyByteBuf buffer) {
        return new SlashArtVfxPacket(buffer.readVarInt(), buffer.readResourceLocation(), buffer.readResourceLocation(),
                buffer.readByte(), buffer.readVarInt() - 1);
    }

    public static void handle(SlashArtVfxPacket packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.tonywww.slashblade_sendims.client.bladevfx.sa.SlashArtVfxClient.accept(packet)));
        context.setPacketHandled(true);
    }
}
