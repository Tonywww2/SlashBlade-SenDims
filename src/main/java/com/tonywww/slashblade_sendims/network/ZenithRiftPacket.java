package com.tonywww.slashblade_sendims.network;

import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.client.zenith.ZenithRiftClient;
import com.tonywww.slashblade_sendims.sa.ZenithRiftArts;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.function.Supplier;

/**
 * START 只发送一次施术方向和构图焦点。每组第一刀、定格、入鞘、碎裂由实际战斗进度确认。
 * END 提前终止演出。CUT 是独立的 SE「裂空」，不接管屏幕。
 *
 * @param id     这次施放的编号
 * @param caster 施放者实体 ID
 * @param radius 水平半径（格）
 * @param seed   画面随机种子，所有观看者相同
 */
public record ZenithRiftPacket(ResourceLocation dimension, long id, Stage stage, int caster,
        double x, double y, double z, float radius, long seed, float yaw, Vec3 focusOffset) {
    public enum Stage {
        START(0), END(-1), CUT(-1),
        SLASH_1(8), SLASH_2(16), SLASH_3(24), SLASH_4(32),
        FREEZE(ZenithRiftArts.FREEZE), SHEATH(ZenithRiftArts.SHEATH), SHATTER(ZenithRiftArts.SHATTER);

        public final int tick;

        Stage(int tick) {
            this.tick = tick;
        }
    }

    /** Both the camera and the world mesh wait for the same next cue. */
    public static int nextBeat(int confirmed) {
        if (confirmed < ZenithRiftArts.FREEZE) return confirmed + 8;
        if (confirmed < ZenithRiftArts.SHEATH) return ZenithRiftArts.SHEATH;
        if (confirmed < ZenithRiftArts.SHATTER) return ZenithRiftArts.SHATTER;
        return ZenithRiftArts.DURATION;
    }

    public boolean valid() {
        return focusOffset.lengthSqr() <= 64 * 64 && Float.isFinite(yaw) && Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z)
                && Math.abs(x) < 3.0E7 && Math.abs(z) < 3.0E7 && Math.abs(y) < 4096
                && Float.isFinite(radius) && radius > 0.0F && radius <= 64.0F;
    }

    public static void encode(ZenithRiftPacket packet, FriendlyByteBuf buffer) {
        buffer.writeResourceLocation(packet.dimension);
        buffer.writeLong(packet.id);
        buffer.writeEnum(packet.stage);
        buffer.writeVarInt(packet.caster);
        buffer.writeDouble(packet.x);
        buffer.writeDouble(packet.y);
        buffer.writeDouble(packet.z);
        buffer.writeFloat(packet.radius);
        buffer.writeLong(packet.seed);
        buffer.writeFloat(packet.yaw);
        if (packet.stage == Stage.START) {
            buffer.writeFloat((float) packet.focusOffset.x);
            buffer.writeFloat((float) packet.focusOffset.y);
            buffer.writeFloat((float) packet.focusOffset.z);
        }
    }

    public static ZenithRiftPacket decode(FriendlyByteBuf buffer) {
        ResourceLocation dimension = buffer.readResourceLocation();
        long id = buffer.readLong();
        Stage stage = buffer.readEnum(Stage.class);
        return new ZenithRiftPacket(dimension, id, stage, buffer.readVarInt(),
                buffer.readDouble(), buffer.readDouble(), buffer.readDouble(),
                buffer.readFloat(), buffer.readLong(), buffer.readFloat(), stage == Stage.START
                        ? new Vec3(buffer.readFloat(), buffer.readFloat(), buffer.readFloat()) : Vec3.ZERO);
    }

    public static void handle(ZenithRiftPacket packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        if (packet.valid()) {
            context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> ZenithRiftClient.accept(packet)));
        }
        context.setPacketHandled(true);
    }

    /** 发给同一维度、距起点 64 格内的玩家。 */
    public static void send(ServerLevel level, ZenithRiftPacket packet) {
        double range = ZenithRiftArts.VIEW_DISTANCE * ZenithRiftArts.VIEW_DISTANCE;
        for (ServerPlayer observer : level.players()) {
            if (observer.distanceToSqr(packet.x, packet.y, packet.z) <= range) {
                SenDims.NETWORK.send(PacketDistributor.PLAYER.with(() -> observer), packet);
            }
        }
    }
}
