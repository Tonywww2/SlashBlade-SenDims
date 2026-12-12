package com.tonywww.slashblade_sendims.guide;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/**
 * 给 KubeJS 和其他代码用的入口。KubeJS 里：
 * <pre>
 * const GuideApi = Java.loadClass('com.tonywww.slashblade_sendims.guide.GuideApi')
 * GuideApi.start(player, 'slashblade_sendims:tetra_blade')      // 服务端脚本，例如 FTB 任务奖励里
 * GuideApi.registerCondition('my_check', player => ...)         // 客户端脚本，教程里写 {"type": "custom", "name": "my_check"}
 * </pre>
 */
public final class GuideApi {
    private GuideApi() {
    }

    private static final Map<String, Predicate<Player>> CONDITIONS = new ConcurrentHashMap<>();

    // ---------------------------------------------------------------- 服务端

    /** 从第一步开始教程，打断正在进行的其他教程。找不到教程返回 false。 */
    public static boolean start(ServerPlayer player, String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        return rl != null && GuideServer.start(player, rl, true);
    }

    /** 只在没完成过、也没有其他教程在进行时开始（和触发器一样）。 */
    public static boolean trigger(ServerPlayer player, String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        return rl != null && GuideServer.start(player, rl, false);
    }

    public static boolean stop(ServerPlayer player) {
        return GuideServer.stop(player);
    }

    public static void reset(ServerPlayer player, String id) {
        GuideServer.reset(player, id == null || id.isEmpty() ? null : ResourceLocation.tryParse(id));
    }

    public static boolean isFinished(Player player, String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        return rl != null && GuideProgress.finished(player, rl);
    }

    public static boolean isRunning(Player player, String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        return rl != null && rl.equals(GuideProgress.running(player));
    }

    // ---------------------------------------------------------------- 客户端

    /** 注册一个自定义条件，在客户端每 tick 对本地玩家求值（只在教程进行中）。 */
    public static void registerCondition(String name, Predicate<Player> test) {
        CONDITIONS.put(name, test);
    }

    public static Predicate<Player> condition(String name) {
        return CONDITIONS.get(name);
    }
}
