package com.tonywww.slashblade_sendims.guide;

import com.tonywww.slashblade_sendims.SenDims;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * 引导系统自己的网络频道，和模组其余的包分开注册。
 * 所有包只在状态变化时发送：开始/结束教程、换步骤、可触发教程列表变化。
 */
@Mod.EventBusSubscriber(modid = SenDims.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class GuideNetwork {
    private GuideNetwork() {
    }

    private static final String VERSION = "6";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(SenDims.MOD_ID, "guide"), () -> VERSION, VERSION::equals, VERSION::equals);

    /** 客户端回报的状态。 */
    public static final int RUNNING = 1, DONE = 2, SKIPPED = 3;

    @SubscribeEvent
    public static void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            int id = 0;
            CHANNEL.registerMessage(id++, Start.class, Start::encode, Start::decode, Start::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
            CHANNEL.registerMessage(id++, Stop.class, Stop::encode, Stop::decode, Stop::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
            CHANNEL.registerMessage(id++, Triggers.class, Triggers::encode, Triggers::decode, Triggers::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
            CHANNEL.registerMessage(id++, Progress.class, Progress::encode, Progress::decode, Progress::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
            CHANNEL.registerMessage(id++, Request.class, Request::encode, Request::decode, Request::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
            com.tonywww.slashblade_sendims.tutorial.Tutorials.register(CHANNEL, id);
        });
    }

    public static void send(ServerPlayer player, Object packet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }

    public static void sendToServer(Object packet) {
        CHANNEL.sendToServer(packet);
    }

    private static void client(Runnable task) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> task);
    }

    // ---------------------------------------------------------------- 服务端 → 客户端

    /** 开始（或续上）一个教程：带完整定义，客户端不预存任何教程。 */
    public record Start(ResourceLocation id, String json, int step, boolean manual, boolean replay, boolean review) {
        public Start(ResourceLocation id, String json, int step, boolean manual, boolean replay) {
            this(id, json, step, manual, replay, false);
        }

        static void encode(Start p, FriendlyByteBuf buf) {
            buf.writeResourceLocation(p.id);
            buf.writeUtf(p.json, 262144);
            buf.writeVarInt(p.step);
            buf.writeBoolean(p.manual);
            buf.writeBoolean(p.replay);
            buf.writeBoolean(p.review);
        }

        static Start decode(FriendlyByteBuf buf) {
            return new Start(buf.readResourceLocation(), buf.readUtf(262144), buf.readVarInt(), buf.readBoolean(), buf.readBoolean(), buf.readBoolean());
        }

        static void handle(Start p, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> client(() -> com.tonywww.slashblade_sendims.client.guide.GuideRuntime.onStart(p.id, p.json, p.step, p.manual, p.replay, p.review)));
            ctx.get().setPacketHandled(true);
        }
    }

    public record Stop(ResourceLocation id) {
        static void encode(Stop p, FriendlyByteBuf buf) {
            buf.writeResourceLocation(p.id);
        }

        static Stop decode(FriendlyByteBuf buf) {
            return new Stop(buf.readResourceLocation());
        }

        static void handle(Stop p, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> client(() -> com.tonywww.slashblade_sendims.client.guide.GuideRuntime.onStop(p.id)));
            ctx.get().setPacketHandled(true);
        }
    }

    /** 这个玩家还能由客户端条件触发的教程（只含触发条件，不含步骤）。 */
    public record Triggers(List<ResourceLocation> ids, List<String> triggers) {
        static void encode(Triggers p, FriendlyByteBuf buf) {
            buf.writeVarInt(p.ids.size());
            for (int i = 0; i < p.ids.size(); i++) {
                buf.writeResourceLocation(p.ids.get(i));
                buf.writeUtf(p.triggers.get(i), 32767);
            }
        }

        static Triggers decode(FriendlyByteBuf buf) {
            int n = buf.readVarInt();
            List<ResourceLocation> ids = new ArrayList<>(n);
            List<String> triggers = new ArrayList<>(n);
            for (int i = 0; i < n; i++) {
                ids.add(buf.readResourceLocation());
                triggers.add(buf.readUtf(32767));
            }
            return new Triggers(ids, triggers);
        }

        static void handle(Triggers p, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> client(() -> com.tonywww.slashblade_sendims.client.guide.GuideTriggers.onSync(p.ids, p.triggers)));
            ctx.get().setPacketHandled(true);
        }
    }

    // ---------------------------------------------------------------- 客户端 → 服务端

    /** 换步骤、完成或跳过。 */
    public record Progress(ResourceLocation id, int step, int status, boolean replay) {
        static void encode(Progress p, FriendlyByteBuf buf) {
            buf.writeResourceLocation(p.id);
            buf.writeVarInt(p.step);
            buf.writeByte(p.status);
            buf.writeBoolean(p.replay);
        }

        static Progress decode(FriendlyByteBuf buf) {
            return new Progress(buf.readResourceLocation(), buf.readVarInt(), buf.readByte(), buf.readBoolean());
        }

        static void handle(Progress p, Supplier<NetworkEvent.Context> ctx) {
            ServerPlayer player = ctx.get().getSender();
            ctx.get().enqueueWork(() -> {
                if (player != null) GuideServer.onProgress(player, p.id, p.step, p.status, p.replay);
            });
            ctx.get().setPacketHandled(true);
        }
    }

    /** 客户端看到触发条件满足（比如打开了加工台），请服务端开始这个教程。 */
    public record Request(ResourceLocation id) {
        static void encode(Request p, FriendlyByteBuf buf) {
            buf.writeResourceLocation(p.id);
        }

        static Request decode(FriendlyByteBuf buf) {
            return new Request(buf.readResourceLocation());
        }

        static void handle(Request p, Supplier<NetworkEvent.Context> ctx) {
            ServerPlayer player = ctx.get().getSender();
            ctx.get().enqueueWork(() -> {
                if (player != null) GuideServer.onRequest(player, p.id);
            });
            ctx.get().setPacketHandled(true);
        }
    }
}
