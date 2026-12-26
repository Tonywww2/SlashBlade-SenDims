package com.tonywww.slashblade_sendims.network;

import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.client.bladevfx.sa.UnlimitedVoidVisuals;
import com.tonywww.slashblade_sendims.sa.UnlimitedVoid;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.UUID;
import java.util.function.Supplier;

/** 一个领域一个编号。定时广播进度以便中途进入的观察者同步，只有服务端能触发收束。 */
public record UnlimitedVoidPacket(ResourceLocation dimension, long id, Vec3 origin, float yaw, int age, UUID owner) {
    public static final int CANCEL = -1;

    public static void encode(UnlimitedVoidPacket packet, FriendlyByteBuf buffer) {
        buffer.writeResourceLocation(packet.dimension);
        buffer.writeLong(packet.id);
        buffer.writeDouble(packet.origin.x);
        buffer.writeDouble(packet.origin.y);
        buffer.writeDouble(packet.origin.z);
        buffer.writeFloat(packet.yaw);
        buffer.writeByte(packet.age);
        // Optional suffix. A v13 server without owner data can still show the domain.
        if (packet.owner != null) buffer.writeUUID(packet.owner);
    }

    public static UnlimitedVoidPacket decode(FriendlyByteBuf buffer) {
        return new UnlimitedVoidPacket(buffer.readResourceLocation(), buffer.readLong(),
                new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble()), buffer.readFloat(),
                buffer.readByte(), buffer.readableBytes() >= 16 ? buffer.readUUID() : null);
    }

    public static void handle(UnlimitedVoidPacket packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        if (packet.age >= CANCEL && packet.age <= UnlimitedVoid.DURATION && Float.isFinite(packet.yaw)
                && Double.isFinite(packet.origin.lengthSqr())) {
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> UnlimitedVoidVisuals.accept(packet)));
        }
        context.setPacketHandled(true);
    }

    public static void send(ServerLevel level, long id, Vec3 origin, float yaw, int age, UUID owner) {
        var packet = new UnlimitedVoidPacket(level.dimension().location(), id, origin, yaw, age, owner);
        SenDims.NETWORK.send(PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(
                origin.x, origin.y, origin.z, 160.0D, level.dimension())), packet);
    }
}
