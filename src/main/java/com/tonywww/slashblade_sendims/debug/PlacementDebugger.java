package com.tonywww.slashblade_sendims.debug;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.logging.LogUtils;
import com.tonywww.slashblade_sendims.SenDims;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.BitStorage;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.Palette;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import net.minecraftforge.registries.ForgeRegistries;
import it.unimi.dsi.fastutil.objects.Reference2IntMap;
import org.slf4j.Logger;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 方块放置与破坏的调试记录（临时，查完放置问题后整组删除）。默认关闭，用 /sdbfplacedebug true|false 开关
 * （需要权限 2；单人游戏里客户端和服务端一起开关）。打开后在日志里按「[SDBF place-debug]」记录这一串过程，
 * 用来对比客户端和服务端看到的是不是同一回事：客户端选中的格子、发出的放置和挖掘、服务端收到的手持格、
 * 手里的物品、方块物品算出来要放的方块、放置结果、事件是否被取消、服务端发回的方块、
 * 最近操作位置附近每一次 setBlock（带调用栈，能看出是谁改的），以及放下后服务端 1 刻、20 刻和客户端 1 秒时
 * 那个位置实际是什么方块。钩子见 mixin/debug 下的各个类和 client/debug/PlacementDebuggerClient。
 * 关闭时每个钩子只多一次布尔判断。
 */
@Mod.EventBusSubscriber(modid = SenDims.MOD_ID)
public final class PlacementDebugger {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String TAG = "[SDBF place-debug] ";
    private static final int RECENT_RADIUS_SQR = 9;
    private static final int SERVER_RECENT_RADIUS_SQR = 1;
    private static final long RECENT_MILLIS = 5000L;
    private static final int TRACE_FRAMES = 16;

    public static volatile boolean enabled;

    /** 服务端：放置或挖掘之后要复查的位置（只在服务端线程上读写）。 */
    private static final List<ServerWatch> SERVER_WATCHES = new ArrayList<>();
    /** 客户端：最近操作过的位置，用来筛选服务端发来的方块更新和客户端的 setBlock。 */
    private static final List<Recent> CLIENT_RECENT = new CopyOnWriteArrayList<>();
    /** 服务端：最近放置或挖掘过的位置，用来筛选服务端的 setBlock。 */
    private static final List<Recent> SERVER_RECENT = new CopyOnWriteArrayList<>();

    private record ServerWatch(ServerLevel level, BlockPos pos, BlockState expected, long dueTick, String label) {
    }

    private record Recent(BlockPos pos, long time) {
    }

    private PlacementDebugger() {
    }

    public static void log(String message, Object... args) {
        LOGGER.info(TAG + message, args);
    }

    public static String item(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return "empty";
        return ForgeRegistries.ITEMS.getKey(stack.getItem()) + "x" + stack.getCount();
    }

    public static String state(BlockState state) {
        return state == null ? "null" : state.toString();
    }

    public static String pos(BlockPos pos) {
        return pos == null ? "null" : pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    public static String hand(Player player) {
        return "selected=" + player.getInventory().selected + " main=" + item(player.getMainHandItem())
                + " off=" + item(player.getOffhandItem());
    }

    /** 服务端：记下现在的方块，1 刻和 20 刻后再看一次，变了就记录。 */
    public static void watchServer(ServerLevel level, BlockPos pos, String label) {
        if (!enabled) return;
        BlockPos fixed = pos.immutable();
        BlockState now = level.getBlockState(fixed);
        long tick = level.getGameTime();
        SERVER_WATCHES.add(new ServerWatch(level, fixed, now, tick + 1, label + "+1t"));
        SERVER_WATCHES.add(new ServerWatch(level, fixed, now, tick + 20, label + "+20t"));
    }

    /** 客户端：记下最近操作的位置。 */
    public static void rememberClient(BlockPos pos) {
        remember(CLIENT_RECENT, pos);
    }

    /** 客户端：这个位置是否在最近 5 秒操作过的位置附近（3 格内）。 */
    public static boolean nearRecentClient(BlockPos pos) {
        return nearRecent(CLIENT_RECENT, pos, RECENT_RADIUS_SQR);
    }

    /** 服务端：记下最近放置或挖掘的位置。 */
    public static void rememberServer(BlockPos pos) {
        remember(SERVER_RECENT, pos);
    }

    /** 服务端：这个位置是否就是最近 5 秒放置或挖掘过的位置，或者紧挨着它。 */
    public static boolean nearRecentServer(BlockPos pos) {
        return nearRecent(SERVER_RECENT, pos, SERVER_RECENT_RADIUS_SQR);
    }

    /** 当前调用栈（去掉调试自身的几层），用来看出是谁改了方块。 */
    public static String trace() {
        StackTraceElement[] frames = Thread.currentThread().getStackTrace();
        StringBuilder builder = new StringBuilder();
        int written = 0;
        for (int i = 3; i < frames.length && written < TRACE_FRAMES; i++) {
            StackTraceElement frame = frames[i];
            if (written > 0) builder.append(" <- ");
            String className = frame.getClassName();
            builder.append(className.substring(className.lastIndexOf('.') + 1)).append('.').append(frame.getMethodName())
                    .append(':').append(frame.getLineNumber());
            written++;
        }
        return builder.toString();
    }

    /**
     * 这个位置所在区块段的存储情况：调色板类型和大小、存储位数、这一格存的编号及其对应的方块、第 0 号方块、
     * 调色板里有没有要放的方块；Radium 调色板还记查不到时的返回值和要放的方块查到的编号；
     * 另记 Emberbium 共享标记和 deeprealm 的装饰保护是否在这个线程上开着。只读，不改任何数据。
     */
    @SuppressWarnings("unchecked")
    public static String sectionInfo(Level level, BlockPos pos, BlockState wanted) {
        try {
            LevelChunk chunk = level.getChunkAt(pos);
            int sectionIndex = chunk.getSectionIndex(pos.getY());
            if (sectionIndex < 0 || sectionIndex >= chunk.getSections().length) return "section=outside";
            LevelChunkSection section = chunk.getSection(sectionIndex);
            PalettedContainer<BlockState> states = section.getStates();
            Object data = field(PalettedContainer.class, "f_188032_").get(states);
            BitStorage storage = (BitStorage) field(data.getClass(), "f_188101_").get(data);
            Palette<BlockState> palette = (Palette<BlockState>) field(data.getClass(), "f_188102_").get(data);
            int cell = ((pos.getY() & 15) << 8) | ((pos.getZ() & 15) << 4) | (pos.getX() & 15);
            int stored = storage.get(cell);
            StringBuilder builder = new StringBuilder();
            builder.append("palette=").append(palette.getClass().getSimpleName()).append(" size=").append(palette.getSize())
                    .append(" bits=").append(storage.getBits()).append(" storage=").append(storage.getClass().getSimpleName())
                    .append(" has=").append(palette.maybeHas(candidate -> candidate == wanted))
                    .append(" stored=").append(stored).append("->").append(paletteValue(palette, stored))
                    .append(" entry0=").append(paletteValue(palette, 0));
            Object table = declaredValue(palette, "table");
            if (table instanceof Reference2IntMap<?> map) {
                builder.append(" absent=").append(map.defaultReturnValue())
                        .append(" lookup=").append(((Reference2IntMap<Object>) map).getInt(wanted));
            }
            builder.append(" shared=").append(flag(states, "embeddium$shared")).append(" foreign=").append(flag(states, "embeddium$foreign"))
                    .append(" guard=").append(guardActive());
            return builder.toString();
        } catch (Throwable error) {
            return "info-error=" + error;
        }
    }

    private static Field field(Class<?> owner, String srgName) {
        return ObfuscationReflectionHelper.findField(owner, srgName);
    }

    private static String paletteValue(Palette<BlockState> palette, int id) {
        try {
            return state(palette.valueFor(id));
        } catch (Throwable error) {
            return "missing";
        }
    }

    private static Object declaredValue(Object target, String name) {
        for (Class<?> type = target.getClass(); type != null; type = type.getSuperclass()) {
            for (Field candidate : type.getDeclaredFields()) {
                if (!candidate.getName().equals(name)) continue;
                try {
                    candidate.setAccessible(true);
                    return candidate.get(target);
                } catch (Throwable error) {
                    return null;
                }
            }
        }
        return null;
    }

    private static String flag(Object target, String prefix) {
        for (Field candidate : target.getClass().getDeclaredFields()) {
            if (!candidate.getName().startsWith(prefix) || candidate.getType() != boolean.class) continue;
            try {
                candidate.setAccessible(true);
                return String.valueOf(candidate.getBoolean(target));
            } catch (Throwable error) {
                return "?";
            }
        }
        return "n/a";
    }

    private static String guardActive() {
        try {
            Field active = Class.forName("com.tonywww.deeprealm4th.worldgen.surface.DecorationGuard").getDeclaredField("ACTIVE");
            active.setAccessible(true);
            return String.valueOf(((ThreadLocal<?>) active.get(null)).get() != null);
        } catch (Throwable error) {
            return "n/a";
        }
    }

    private static void remember(List<Recent> recents, BlockPos pos) {
        if (!enabled || pos == null) return;
        recents.add(new Recent(pos.immutable(), System.currentTimeMillis()));
        if (recents.size() > 32) recents.remove(0);
    }

    private static boolean nearRecent(List<Recent> recents, BlockPos pos, int radiusSqr) {
        if (!enabled || recents.isEmpty()) return false;
        long now = System.currentTimeMillis();
        recents.removeIf(recent -> now - recent.time() > RECENT_MILLIS);
        for (Recent recent : recents) {
            if (recent.pos().distSqr(pos) <= radiusSqr) return true;
        }
        return false;
    }

    @SubscribeEvent
    public static void serverTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || SERVER_WATCHES.isEmpty()) return;
        Iterator<ServerWatch> iterator = SERVER_WATCHES.iterator();
        while (iterator.hasNext()) {
            ServerWatch watch = iterator.next();
            if (watch.level().getGameTime() < watch.dueTick()) continue;
            iterator.remove();
            BlockState now = watch.level().getBlockState(watch.pos());
            if (now != watch.expected()) {
                log("server CHANGED {} at {}: {} -> {}", watch.label(), pos(watch.pos()), state(watch.expected()), state(now));
            } else {
                log("server same {} at {}: {}", watch.label(), pos(watch.pos()), state(now));
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void place(BlockEvent.EntityPlaceEvent event) {
        if (!enabled) return;
        log("{} EntityPlaceEvent at {} placed={} replaced={} by={} canceled={}",
                event.getLevel().isClientSide() ? "client" : "server", pos(event.getPos()), state(event.getPlacedBlock()),
                state(event.getBlockSnapshot().getReplacedBlock()), event.getEntity(), event.isCanceled());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void breakBlock(BlockEvent.BreakEvent event) {
        if (!enabled) return;
        log("{} BreakEvent at {} state={} player={} canceled={}",
                event.getLevel().isClientSide() ? "client" : "server", pos(event.getPos()), state(event.getState()),
                event.getPlayer().getScoreboardName(), event.isCanceled());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void leftClick(PlayerInteractEvent.LeftClickBlock event) {
        if (!enabled) return;
        log("{} LeftClickBlock at {} action={} useItem={} useBlock={} canceled={} {}",
                event.getLevel().isClientSide() ? "client" : "server", pos(event.getPos()), event.getAction(),
                event.getUseItem(), event.getUseBlock(), event.isCanceled(), hand(event.getEntity()));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void rightClick(PlayerInteractEvent.RightClickBlock event) {
        if (!enabled) return;
        log("{} RightClickBlock at {} face={} hand={} useItem={} useBlock={} canceled={} result={} {}",
                event.getLevel().isClientSide() ? "client" : "server", pos(event.getPos()), event.getFace(), event.getHand(),
                event.getUseItem(), event.getUseBlock(), event.isCanceled(), event.getCancellationResult(), hand(event.getEntity()));
    }

    @SubscribeEvent
    public static void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("sdbfplacedebug").requires(source -> source.hasPermission(2))
                .then(Commands.argument("enabled", BoolArgumentType.bool()).executes(context -> {
                    enabled = BoolArgumentType.getBool(context, "enabled");
                    SERVER_WATCHES.clear();
                    SERVER_RECENT.clear();
                    CLIENT_RECENT.clear();
                    log("debug {}", enabled ? "ON" : "OFF");
                    context.getSource().sendSuccess(() -> Component.literal("[SDBF place-debug] " + (enabled ? "ON" : "OFF")), false);
                    return 1;
                })));
    }
}
