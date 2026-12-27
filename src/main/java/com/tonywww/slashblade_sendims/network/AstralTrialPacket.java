package com.tonywww.slashblade_sendims.network;

import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.client.astral.AstralWorldPass;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.function.Supplier;

/** Short-lived world-space telegraphs, sent on transitions and refreshed once per second. */
public record AstralTrialPacket(ResourceLocation dimension, int id, Vec3 center, int flags, Vec3 origin, int age) {
    public static final int MOON = 1, OUTER = 2, WARNING = 4, CHARGE = 8, PULSE = 16, COLLAPSE = 32;
    public static final int PULSE_TICKS = 32;

    public static double pulseRadius(float tick) { return tick * 0.5; }

    public static void encode(AstralTrialPacket packet, FriendlyByteBuf buf) {
        buf.writeResourceLocation(packet.dimension);
        buf.writeVarInt(packet.id);
        buf.writeByte(packet.flags);
        buf.writeDouble(packet.center.x).writeDouble(packet.center.y).writeDouble(packet.center.z);
        if ((packet.flags & (CHARGE | PULSE)) != 0) {
            buf.writeFloat((float) (packet.origin.x - packet.center.x));
            buf.writeFloat((float) (packet.origin.y - packet.center.y));
            buf.writeFloat((float) (packet.origin.z - packet.center.z));
            buf.writeVarInt(packet.age);
        }
    }

    public static AstralTrialPacket decode(FriendlyByteBuf buf) {
        var dimension = buf.readResourceLocation();
        int id = buf.readVarInt(), flags = buf.readUnsignedByte();
        Vec3 center = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
        boolean fire = (flags & (CHARGE | PULSE)) != 0;
        Vec3 origin = fire ? center.add(buf.readFloat(), buf.readFloat(), buf.readFloat()) : center;
        return new AstralTrialPacket(dimension, id, center, flags, origin, fire ? buf.readVarInt() : 0);
    }

    public static void handle(AstralTrialPacket packet, Supplier<NetworkEvent.Context> supplier) {
        var context = supplier.get();
        if (Double.isFinite(packet.center.lengthSqr()) && Double.isFinite(packet.origin.lengthSqr())
                && packet.age >= 0 && packet.age <= 120) {
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> AstralWorldPass.accept(packet)));
        }
        context.setPacketHandled(true);
    }

    public static void send(Entity gate, int flags, Vec3 origin, int age) {
        var packet = new AstralTrialPacket(gate.level().dimension().location(), gate.getId(), gate.position(), flags, origin, age);
        SenDims.NETWORK.send(PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(
                gate.getX(), gate.getY(), gate.getZ(), 64, gate.level().dimension())), packet);
    }
}
