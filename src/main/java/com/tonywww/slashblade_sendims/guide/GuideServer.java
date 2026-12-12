package com.tonywww.slashblade_sendims.guide;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.tonywww.slashblade_sendims.SenDims;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.AdvancementEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 服务端：加载教程、保存进度、处理触发和命令。
 * 判断“玩家做完了没有”在客户端做（大多是界面状态），服务端只记账：
 * 收到换步骤时只检查是不是正在进行的那个教程、步骤号在范围内。进度只影响提示，不发奖励。
 */
@Mod.EventBusSubscriber(modid = SenDims.MOD_ID)
public final class GuideServer {
    private GuideServer() {
    }

    /** 由客户端判断的触发类型；其余（first_join、advancement、item_pickup）在服务端判断。 */
    private static final String CLIENT_TRIGGER = "screen_open";
    private static final Map<UUID, Replay> REPLAYS = new HashMap<>();

    private record Replay(ResourceLocation id, int step) {}

    @SubscribeEvent
    public static void reload(AddReloadListenerEvent event) {
        event.addListener(GuideData.INSTANCE);
    }

    /** 登录时（player 不为空）或 /reload 后（对所有人）：同步可触发列表，续上进行中的教程。 */
    @SubscribeEvent
    public static void datapackSync(OnDatapackSyncEvent event) {
        if (event.getPlayer() != null) {
            sync(event.getPlayer());
        } else {
            event.getPlayerList().getPlayers().forEach(GuideServer::sync);
        }
    }

    private static void sync(ServerPlayer player) {
        endReplay(player);
        ResourceLocation running = GuideProgress.running(player);
        if (running != null) {
            GuideData.Entry entry = GuideData.get(running);
            if (entry == null) {
                GuideProgress.clear(player, running);
            } else {
                int step = Math.min(GuideProgress.step(player, running), entry.steps() - 1);
                GuideNetwork.send(player, new GuideNetwork.Start(running, entry.json(), step, false, false));
            }
        }
        sendTriggers(player);
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        for (GuideData.Entry entry : GuideData.all().values()) {
            if (isTrigger(entry, "first_join") && GuideProgress.status(player, entry.id()) == GuideProgress.NONE && start(player, entry.id(), false)) return;
        }
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        REPLAYS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void advancement(AdvancementEvent.AdvancementEarnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        String earned = event.getAdvancement().getId().toString();
        for (GuideData.Entry entry : GuideData.all().values()) {
            if (isTrigger(entry, "advancement") && earned.equals(GsonHelper.getAsString(entry.trigger(), "advancement", "")) && start(player, entry.id(), false)) return;
        }
    }

    @SubscribeEvent
    public static void pickup(PlayerEvent.ItemPickupEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ItemStack stack = event.getStack();
        for (GuideData.Entry entry : GuideData.all().values()) {
            if (isTrigger(entry, "item_pickup") && itemMatches(stack, GsonHelper.getAsString(entry.trigger(), "item", "")) && start(player, entry.id(), false)) return;
        }
    }

    private static boolean isTrigger(GuideData.Entry entry, String type) {
        return entry.trigger() != null && type.equals(GsonHelper.getAsString(entry.trigger(), "type", ""));
    }

    static boolean itemMatches(ItemStack stack, String spec) {
        if (stack.isEmpty() || spec.isEmpty()) return false;
        if (spec.startsWith("#")) {
            ResourceLocation tag = ResourceLocation.tryParse(spec.substring(1));
            return tag != null && stack.getTags().anyMatch(t -> t.location().equals(tag));
        }
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return key != null && key.toString().equals(spec);
    }

    // ---------------------------------------------------------------- 开始、停止、重置

    /**
     * 开始教程。force 为 false 时（触发器）：已经完成或跳过的“只一次”教程不再开始，已有教程在进行时也不打断。
     * force 为 true 时（命令、脚本）：总是从第一步开始，打断正在进行的其他教程。
     */
    public static boolean start(ServerPlayer player, ResourceLocation id, boolean force) {
        return start(player, id, force, false);
    }

    private static boolean start(ServerPlayer player, ResourceLocation id, boolean force, boolean manual) {
        GuideData.Entry entry = GuideData.get(id);
        if (entry == null) return false;
        ResourceLocation running = GuideProgress.running(player);
        if (!force) {
            if (running != null || REPLAYS.containsKey(player.getUUID())) return false;
            if (entry.once() && GuideProgress.finished(player, id)) return false;
        } else if (running != null && !running.equals(id)) {
            GuideProgress.clear(player, running);
            GuideNetwork.send(player, new GuideNetwork.Stop(running));
        }
        if (force) endReplay(player);
        GuideProgress.set(player, id, GuideProgress.RUNNING, 0);
        GuideNetwork.send(player, new GuideNetwork.Start(id, entry.json(), 0, manual, false));
        sendTriggers(player);
        return true;
    }

    private static boolean endReplay(ServerPlayer player) {
        Replay replay = REPLAYS.remove(player.getUUID());
        if (replay == null) return false;
        GuideNetwork.send(player, new GuideNetwork.Stop(replay.id()));
        return true;
    }

    /** 中止正在进行的教程，不记为完成（之后还能再触发）。 */
    public static boolean stop(ServerPlayer player) {
        ResourceLocation running = GuideProgress.running(player);
        if (running == null) {
            if (!endReplay(player)) return false;
            sendTriggers(player);
            return true;
        }
        GuideProgress.clear(player, running);
        GuideNetwork.send(player, new GuideNetwork.Stop(running));
        sendTriggers(player);
        return true;
    }

    /** 清除记录，可以重看；id 为 null 时清除全部。 */
    public static void reset(ServerPlayer player, ResourceLocation id) {
        Replay replay = REPLAYS.get(player.getUUID());
        if (replay != null && (id == null || id.equals(replay.id()))) endReplay(player);
        ResourceLocation running = GuideProgress.running(player);
        if (running != null && (id == null || id.equals(running))) GuideNetwork.send(player, new GuideNetwork.Stop(running));
        if (id == null) GuideProgress.clearAll(player);
        else GuideProgress.clear(player, id);
        sendTriggers(player);
    }

    static void sendTriggers(ServerPlayer player) {
        List<ResourceLocation> ids = new ArrayList<>();
        List<String> triggers = new ArrayList<>();
        ResourceLocation running = GuideProgress.running(player);
        for (GuideData.Entry entry : GuideData.all().values()) {
            if (!isTrigger(entry, CLIENT_TRIGGER) || entry.id().equals(running)) continue;
            if (entry.once() && GuideProgress.finished(player, entry.id())) continue;
            ids.add(entry.id());
            triggers.add(entry.trigger().toString());
        }
        GuideNetwork.send(player, new GuideNetwork.Triggers(ids, triggers));
    }

    // ---------------------------------------------------------------- 客户端发来的包

    static void onProgress(ServerPlayer player, ResourceLocation id, int step, int status, boolean replaying) {
        GuideData.Entry entry = GuideData.get(id);
        if (replaying) {
            Replay replay = REPLAYS.get(player.getUUID());
            if (entry == null || replay == null || !id.equals(replay.id())) return;
            if (status == GuideNetwork.RUNNING && step >= 0 && step < entry.steps()) {
                REPLAYS.put(player.getUUID(), new Replay(id, step));
            } else if (status == GuideNetwork.DONE || status == GuideNetwork.SKIPPED) {
                REPLAYS.remove(player.getUUID());
                sendTriggers(player);
            }
            return;
        }
        if (entry == null || !id.equals(GuideProgress.running(player))) return;
        switch (status) {
            case GuideNetwork.RUNNING -> {
                if (step >= 0 && step < entry.steps()) GuideProgress.set(player, id, GuideProgress.RUNNING, step);
            }
            case GuideNetwork.DONE, GuideNetwork.SKIPPED -> {
                GuideProgress.set(player, id, status, Math.max(0, Math.min(step, entry.steps() - 1)));
                sendTriggers(player);
            }
            default -> {
            }
        }
    }

    static void onRequest(ServerPlayer player, ResourceLocation id) {
        GuideData.Entry entry = GuideData.get(id);
        if (entry != null && isTrigger(entry, CLIENT_TRIGGER)) start(player, id, false);
    }

    // ---------------------------------------------------------------- 命令

    @SubscribeEvent
    public static void commands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> d = event.getDispatcher();
        d.register(Commands.literal("sdbfguide")
                .then(Commands.literal("open").requires(s -> s.getEntity() instanceof ServerPlayer)
                        .then(Commands.argument("guide", ResourceLocationArgument.id())
                                .suggests((c, b) -> SharedSuggestionProvider.suggestResource(GuideData.all().values().stream()
                                        .filter(GuideData.Entry::playerOpen).map(GuideData.Entry::id), b))
                                .executes(GuideServer::cmdOpen)))
                .then(Commands.literal("start").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .then(Commands.argument("guide", ResourceLocationArgument.id())
                                        .suggests((c, b) -> SharedSuggestionProvider.suggestResource(GuideData.all().keySet(), b))
                                        .executes(GuideServer::cmdStart))))
                .then(Commands.literal("stop").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(c -> {
                                    int n = 0;
                                    for (ServerPlayer p : EntityArgument.getPlayers(c, "targets")) if (stop(p)) n++;
                                    int count = n;
                                    c.getSource().sendSuccess(() -> Component.translatable("sdbf_guide.command.stop", count), true);
                                    return n;
                                })))
                .then(Commands.literal("reset").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(c -> cmdReset(c, null))
                                .then(Commands.argument("guide", ResourceLocationArgument.id())
                                        .suggests((c, b) -> SharedSuggestionProvider.suggestResource(GuideData.all().keySet(), b))
                                        .executes(c -> cmdReset(c, ResourceLocationArgument.getId(c, "guide"))))))
                .then(Commands.literal("list").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("target", EntityArgument.player())
                                .executes(GuideServer::cmdList))));
    }

    private static int cmdOpen(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer player = c.getSource().getPlayerOrException();
        ResourceLocation id = ResourceLocationArgument.getId(c, "guide");
        GuideData.Entry entry = GuideData.get(id);
        if (entry == null || !entry.playerOpen()) {
            c.getSource().sendFailure(Component.translatable("sdbf_guide.command.not_open", id.toString()));
            return 0;
        }
        ResourceLocation running = GuideProgress.running(player);
        Replay replay = REPLAYS.get(player.getUUID());
        ResourceLocation active = running != null ? running : replay == null ? null : replay.id();
        if (active != null && !id.equals(active)) {
            c.getSource().sendFailure(Component.translatable("sdbf_guide.command.busy"));
            return 0;
        }
        if (running != null) {
            int step = Math.max(0, Math.min(GuideProgress.step(player, id), entry.steps() - 1));
            GuideNetwork.send(player, new GuideNetwork.Start(id, entry.json(), step, true, false));
        } else if (GuideProgress.finished(player, id)) {
            int step = replay == null ? 0 : replay.step();
            REPLAYS.put(player.getUUID(), new Replay(id, step));
            GuideNetwork.send(player, new GuideNetwork.Start(id, entry.json(), step, true, true));
        } else {
            return start(player, id, false, true) ? 1 : 0;
        }
        return 1;
    }

    private static int cmdStart(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ResourceLocation id = ResourceLocationArgument.getId(c, "guide");
        if (GuideData.get(id) == null) {
            c.getSource().sendFailure(Component.translatable("sdbf_guide.command.unknown", id.toString()));
            return 0;
        }
        Collection<ServerPlayer> players = EntityArgument.getPlayers(c, "targets");
        int n = 0;
        for (ServerPlayer p : players) if (start(p, id, true)) n++;
        int count = n;
        c.getSource().sendSuccess(() -> Component.translatable("sdbf_guide.command.start", id.toString(), count), true);
        return n;
    }

    private static int cmdReset(CommandContext<CommandSourceStack> c, ResourceLocation id) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(c, "targets");
        for (ServerPlayer p : players) reset(p, id);
        int count = players.size();
        c.getSource().sendSuccess(() -> Component.translatable("sdbf_guide.command.reset", id == null ? "*" : id.toString(), count), true);
        return count;
    }

    private static int cmdList(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = EntityArgument.getPlayer(c, "target");
        for (GuideData.Entry entry : GuideData.all().values()) {
            int s = GuideProgress.status(p, entry.id());
            int step = GuideProgress.step(p, entry.id());
            c.getSource().sendSuccess(() -> Component.literal(entry.id() + "  ")
                    .append(Component.translatable("sdbf_guide.status." + s, step + 1, entry.steps())), false);
        }
        return GuideData.all().size();
    }
}
