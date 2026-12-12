package com.tonywww.slashblade_sendims.compat.confluence;

import com.mojang.logging.LogUtils;
import com.tonywww.slashblade_sendims.SenDims;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

import java.lang.reflect.Method;

/**
 * Confluence 只在主世界刷新地牢门口的老人（NPCSpawner.tickDungeonResidents）。这里在深境一层也调用同一个方法，
 * 它通过 iterateDungeon 找地牢门楼，在深境一层会找到 sdbf:deep_realm_1/dungeon。骷髅王被击败后它自己什么也不做。
 * 只做反射联动：没装 Confluence 或方法变了就停用并记一次日志。
 */
@Mod.EventBusSubscriber(modid = SenDims.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DeepRealmDungeonResidents {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String NPC_SPAWNER = "org.confluence.mod.common.data.spawner.NPCSpawner";
    /** 与 Confluence 在主世界的调用间隔相同。 */
    private static final long INTERVAL = 40L;

    private static Object spawner;
    private static Method tickDungeonResidents;
    private static boolean disabled;

    private DeepRealmDungeonResidents() {
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (disabled || event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) {
            return;
        }
        if (!DeepRealmDungeon.DIMENSION.equals(level.dimension()) || level.getGameTime() % INTERVAL != 0L) {
            return;
        }
        if (tickDungeonResidents == null && !resolve()) {
            return;
        }
        try {
            tickDungeonResidents.invoke(spawner, level);
        } catch (ReflectiveOperationException | RuntimeException e) {
            disabled = true;
            LOGGER.warn("Confluence dungeon residents tick failed in deep realm 1; Old Man spawning there is disabled", e);
        }
    }

    private static boolean resolve() {
        if (!ModList.get().isLoaded("confluence")) {
            disabled = true;
            return false;
        }
        try {
            Class<?> type = Class.forName(NPC_SPAWNER);
            spawner = type.getField("INSTANCE").get(null);
            tickDungeonResidents = type.getMethod("tickDungeonResidents", ServerLevel.class);
            return true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            disabled = true;
            LOGGER.warn("Could not find Confluence NPCSpawner.tickDungeonResidents; Old Man will not appear at deep realm 1 dungeons", e);
            return false;
        }
    }
}
