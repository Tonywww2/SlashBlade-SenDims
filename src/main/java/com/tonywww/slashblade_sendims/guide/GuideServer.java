package com.tonywww.slashblade_sendims.guide;

import com.tonywww.slashblade_sendims.tutorial.AutoServer;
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
import net.minecraftforge.eventbus.api.EventPriority;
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

    private record Replay(ResourceLocation id, int step, boolean review, int historyIndex) {}

    @SubscribeEvent
    public static void reload(AddReloadListenerEvent event) {
        event.addListener(GuideData.INSTANCE);
    }

    /** /reload 后对所有人重新同步；玩家首次登录/重连统一在 PlayerLoggedInEvent 中按顺序同步。 */
    @SubscribeEvent
    public static void datapackSync(OnDatapackSyncEvent event) {
        if (event.getPlayer() == null) {
            event.getPlayerList().getPlayers().forEach(GuideServer::sync);
        }
    }

    private static void sync(ServerPlayer player) {
        endReplay(player);
        syncRunning(player);
        sendTriggers(player);
        AutoServer.syncHistory(player);
    }

    private static void syncKeepReplay(ServerPlayer player) {
        Replay replay = REPLAYS.get(player.getUUID());
        if (replay != null) {
            GuideData.Entry entry = GuideData.get(replay.id());
            if (entry == null) {
                REPLAYS.remove(player.getUUID());
                syncRunning(player);
            } else {
                int step = Math.max(0, Math.min(replay.step(), entry.steps() - 1));
                GuideNetwork.send(player, new GuideNetwork.Start(replay.id(), entry.json(), step, false, true, replay.review()));
            }
        } else {
            syncRunning(player);
        }
        sendTriggers(player);
        AutoServer.syncHistory(player);
    }

    private static void syncRunning(ServerPlayer player) {
        ResourceLocation running = GuideProgress.running(player);
        if (running != null) {
            GuideData.Entry entry = GuideData.get(running);
            if (entry == null) {
                GuideProgress.clear(player, running);
            } else {
                int step = Math.max(0, Math.min(GuideProgress.step(player, running), entry.steps() - 1));
                GuideNetwork.send(player, AutoServer.resume(player, new GuideNetwork.Start(running, entry.json(), step, false, false, false)));
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        // 先初始化并同步自动引导会话状态，再续上当前进行中的引导，避免重连时客户端/服务端状态错序。
        AutoServer.onLogin(player);
        sync(player);
        if (AutoServer.isPaused(player) || GuideProgress.running(player) != null) return;
        for (GuideData.Entry entry : GuideData.all().values()) {
            if (isTrigger(entry, "first_join") && GuideProgress.status(player, entry.id()) == GuideProgress.NONE && start(player, entry.id(), false)) return;
        }
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        AutoServer.onRespawn(player);
        syncKeepReplay(player);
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
        if (!force && !manual && AutoServer.isPaused(player)) return false;
        ResourceLocation running = GuideProgress.running(player);
        if (!force) {
            if (running != null || REPLAYS.containsKey(player.getUUID())) return false;
            if (entry.once() && GuideProgress.finished(player, id)) return false;
        } else if (running != null && !running.equals(id)) {
            AutoServer.recordHistory(player, running);
            GuideProgress.clear(player, running);
            GuideNetwork.send(player, new GuideNetwork.Stop(running));
        }
        if (force) endReplay(player);
        AutoServer.started(player, id);
        GuideProgress.set(player, id, GuideProgress.RUNNING, 0);
        GuideNetwork.send(player, AutoServer.resume(player, new GuideNetwork.Start(id, entry.json(), 0, manual, false, false)));
        sendTriggers(player);
        AutoServer.syncHistory(player);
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
            AutoServer.syncHistory(player);
            return true;
        }
        endReplay(player);
        AutoServer.recordHistory(player, running);
        GuideProgress.clear(player, running);
        GuideNetwork.send(player, new GuideNetwork.Stop(running));
        sendTriggers(player);
        AutoServer.syncHistory(player);
        return true;
    }

    /** A handbook session is always a free review, including the first reading. */
    public static boolean openHandbook(ServerPlayer player, ResourceLocation id) {
        GuideData.Entry target = GuideData.get(id);
        if (target == null || !target.playerOpen() || !AutoServer.unlocked(player, id)) {
            player.displayClientMessage(Component.translatable("sdbf_guide.locked"), true);
            return false;
        }
        endReplay(player);
        REPLAYS.put(player.getUUID(), new Replay(id, 0, true, -1));
        GuideNetwork.send(player, new GuideNetwork.Start(id, target.json(), 0, true, true, true));
        AutoServer.syncHistory(player);
        return true;
    }

    /** 查看历史记录中的上一个引导（以回看模式打开，不覆盖当前进度）。 */
    public static boolean openPrevious(ServerPlayer player) {
        List<ResourceLocation> history = AutoServer.historyList(player);
        Replay replay = REPLAYS.get(player.getUUID());
        int targetIndex = findPreviousIndex(player, history, replay);
        if (targetIndex < 0) {
            String key = replay != null && replay.review() ? "sdbf_guide.prev.oldest" : "sdbf_guide.prev.none";
            player.displayClientMessage(Component.translatable(key), true);
            AutoServer.syncHistory(player);
            return false;
        }
        ResourceLocation targetId = history.get(targetIndex);
        GuideData.Entry target = GuideData.get(targetId);
        if (target == null) return false;
        REPLAYS.put(player.getUUID(), new Replay(targetId, 0, true, targetIndex));
        GuideNetwork.send(player, new GuideNetwork.Start(targetId, target.json(), 0, false, true, true));
        AutoServer.syncHistory(player);
        return true;
    }

    public static boolean canOpenPrevious(ServerPlayer player) {
        return findPreviousIndex(player, AutoServer.historyList(player), REPLAYS.get(player.getUUID())) >= 0;
    }

    private static int findPreviousIndex(ServerPlayer player, List<ResourceLocation> history, Replay replay) {
        if (history.isEmpty()) return -1;
        if (replay != null && replay.review()) {
            for (int i = Math.min(replay.historyIndex() - 1, history.size() - 1); i >= 0; i--) {
                if (GuideData.get(history.get(i)) != null) return i;
            }
            return -1;
        }
        ResourceLocation current = replay != null ? replay.id() : GuideProgress.running(player);
        for (int i = history.size() - 1; i >= 0; i--) {
            ResourceLocation candidate = history.get(i);
            if (!candidate.equals(current) && GuideData.get(candidate) != null) return i;
        }
        return -1;
    }

    /** 清除记录，可以重看；id 为 null 时清除全部。 */
    public static void reset(ServerPlayer player, ResourceLocation id) {
        Replay replay = REPLAYS.get(player.getUUID());
        if (replay != null && (id == null || id.equals(replay.id()))) endReplay(player);
        ResourceLocation running = GuideProgress.running(player);
        if (running != null && (id == null || id.equals(running))) GuideNetwork.send(player, new GuideNetwork.Stop(running));
        if (id == null) GuideProgress.clearAll(player);
        else GuideProgress.clear(player, id);
        AutoServer.reset(player, id);
        sendTriggers(player);
    }

    private static boolean clientTrigger(GuideData.Entry entry) {
        // AutoContext handles all pack screens, including Tetra's shared workbench.
        return isTrigger(entry, CLIENT_TRIGGER) && !AutoServer.inCatalog(entry.id());
    }

    static void sendTriggers(ServerPlayer player) {
        List<ResourceLocation> ids = new ArrayList<>();
        List<String> triggers = new ArrayList<>();
        ResourceLocation running = GuideProgress.running(player);
        for (GuideData.Entry entry : GuideData.all().values()) {
            if (!clientTrigger(entry) || entry.id().equals(running)) continue;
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
                REPLAYS.put(player.getUUID(), new Replay(id, step, replay.review(), replay.historyIndex()));
            } else if (status == GuideNetwork.DONE || status == GuideNetwork.SKIPPED) {
                if (status == GuideNetwork.DONE && step == entry.steps() - 1)
                    AutoServer.read(player, id);
                REPLAYS.remove(player.getUUID());
                // 若回看前还有正在进行的引导，退出回看后自动续回原进度。
                syncRunning(player);
                AutoServer.syncHistory(player);
                sendTriggers(player);
            }
            return;
        }
        if (entry == null || !id.equals(GuideProgress.running(player))) return;
        if (status == GuideNetwork.DONE && step != entry.steps() - 1) return;
        switch (status) {
            case GuideNetwork.RUNNING -> {
                if (step >= 0 && step < entry.steps()) GuideProgress.set(player, id, GuideProgress.RUNNING, step);
            }
            case GuideNetwork.DONE, GuideNetwork.SKIPPED -> {
                GuideProgress.set(player, id, status, Math.max(0, Math.min(step, entry.steps() - 1)));
                AutoServer.recordHistory(player, id);
                AutoServer.progress(player, id, status);
                sendTriggers(player);
            }
            default -> {
            }
        }
    }

    static void onRequest(ServerPlayer player, ResourceLocation id) {
        GuideData.Entry entry = GuideData.get(id);
        if (entry != null && clientTrigger(entry)) start(player, id, false);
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
                .then(Commands.literal("prev").requires(s -> s.getEntity() instanceof ServerPlayer)
                        .executes(c -> openPrevious(c.getSource().getPlayerOrException()) ? 1 : 0))
                .then(Commands.literal("pause").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(c -> cmdPause(c, null))
                                .then(Commands.literal("on").executes(c -> cmdPause(c, Boolean.TRUE)))
                                .then(Commands.literal("off").executes(c -> cmdPause(c, Boolean.FALSE)))))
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
        if (!AutoServer.unlocked(player, id)) {
            c.getSource().sendFailure(Component.translatable("sdbf_guide.locked"));
            player.displayClientMessage(Component.translatable("sdbf_guide.locked"), true);
            return 0;
        }
        AutoServer.manual(player, id);
        Replay replay = REPLAYS.get(player.getUUID());
        if (replay != null && replay.review() && !id.equals(replay.id())) {
            REPLAYS.remove(player.getUUID());
            replay = null;
        }
        ResourceLocation running = GuideProgress.running(player);
        ResourceLocation active = running != null ? running : replay == null ? null : replay.id();
        if (active != null && !id.equals(active)) {
            c.getSource().sendFailure(Component.translatable("sdbf_guide.command.busy"));
            return 0;
        }
        if (running != null) {
            int step = Math.max(0, Math.min(GuideProgress.step(player, id), entry.steps() - 1));
            GuideNetwork.send(player, AutoServer.resume(player, new GuideNetwork.Start(id, entry.json(), step, true, false, false)));
            AutoServer.syncHistory(player);
        } else if (GuideProgress.finished(player, id)) {
            int step = replay == null ? 0 : replay.step();
            REPLAYS.put(player.getUUID(), new Replay(id, step, false, -1));
            GuideNetwork.send(player, AutoServer.resume(player, new GuideNetwork.Start(id, entry.json(), step, true, true, false)));
            AutoServer.syncHistory(player);
        } else {
            return start(player, id, false, true) ? 1 : 0;
        }
        return 1;
    }

    private static int cmdPause(CommandContext<CommandSourceStack> c, Boolean value) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(c, "targets");
        int pausedCount = 0;
        for (ServerPlayer p : players) {
            boolean next = value == null ? !AutoServer.isPaused(p) : value;
            AutoServer.setPaused(p, next);
            if (next) pausedCount++;
        }
        int total = players.size();
        int finalPaused = pausedCount;
        if (value == null) {
            c.getSource().sendSuccess(() -> Component.translatable("sdbf_guide.command.pause_toggle", finalPaused, total - finalPaused), true);
        } else {
            c.getSource().sendSuccess(() -> Component.translatable(value ? "sdbf_guide.command.pause_on" : "sdbf_guide.command.pause_off", total), true);
        }
        return total;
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
