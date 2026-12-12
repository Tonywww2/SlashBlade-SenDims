package com.tonywww.slashblade_sendims.compat.confluence;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Confluence 的血月、史莱姆雨放到主包维度时共用的部分。只做反射联动，不依赖 Confluence 编译：
 * 调用 GameEventSystem.customSpawner、读 ModCommonConfigs 里的事件配置、按维度收集玩家、清理事件刷出的怪。
 * 反射失败时记一次日志，额外维度停止刷怪，事件在主世界照常进行；读不到的配置用 Confluence 的默认值。
 */
public final class ConfluenceEventCompat {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String GAME_EVENT_SYSTEM = "org.confluence.mod.common.gameevent.GameEventSystem";
    private static final String GAME_EVENT = "org.confluence.mod.common.gameevent.GameEvent";
    private static final String COMMON_CONFIGS = "org.confluence.mod.common.ModCommonConfigs";

    public static final ResourceKey<Level> DEEP_REALM_1 = dimension("sdbf", "deep_realm_level_1");
    public static final ResourceKey<Level> TWILIGHT_FOREST = dimension("twilightforest", "twilight_forest");
    public static final ResourceKey<Level> AETHER = dimension("aether", "the_aether");

    /** 与 Confluence 史莱姆雨相同：刷在玩家头顶 64 格、水平 24～32 格处。 */
    private static final double SLIME_RAIN_HEIGHT = 64.0;
    private static final double SPAWN_DISTANCE_MIN = 24.0;
    private static final double SPAWN_DISTANCE_MAX = 32.0;
    private static final String SLIME_RAIN_TAG = "spawn_during_slime_rain";

    private static final Map<String, Supplier<?>> CONFIGS = new ConcurrentHashMap<>();
    private static final Set<String> MISSING_CONFIGS = ConcurrentHashMap.newKeySet();
    private static Method customSpawner;
    private static boolean customSpawnerDisabled;

    private ConfluenceEventCompat() {
    }

    private static ResourceKey<Level> dimension(String namespace, String path) {
        return ResourceKey.create(Registries.DIMENSION, new ResourceLocation(namespace, path));
    }

    /**
     * 调用 GameEventSystem.customSpawner（与 Confluence 的事件刷怪器同一套逻辑）。不可用时返回 0。
     */
    public static int customSpawner(Object event, ServerLevel level, Set<Entity> spawned, int base, int perPlayer,
                                    float intervalFactor,
                                    WeightedRandomList<MobSpawnSettings.SpawnerData> spawnerData,
                                    String entityTag, boolean setTarget) {
        if (customSpawnerDisabled || (customSpawner == null && !resolveCustomSpawner())) {
            return 0;
        }
        try {
            Object result = customSpawner.invoke(null, event, level, spawned, base, perPlayer, intervalFactor,
                    spawnerData, entityTag, setTarget);
            return result instanceof Integer count ? count : 0;
        } catch (ReflectiveOperationException | RuntimeException e) {
            customSpawnerDisabled = true;
            LOGGER.warn("Confluence GameEventSystem.customSpawner failed; event spawning in extra dimensions is disabled", e);
            return 0;
        }
    }

    private static boolean resolveCustomSpawner() {
        try {
            Class<?> system = Class.forName(GAME_EVENT_SYSTEM);
            Class<?> gameEvent = Class.forName(GAME_EVENT);
            customSpawner = system.getMethod("customSpawner", gameEvent, ServerLevel.class, Set.class,
                    int.class, int.class, float.class, WeightedRandomList.class, String.class, boolean.class);
            return true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            customSpawnerDisabled = true;
            LOGGER.warn("Could not find Confluence GameEventSystem.customSpawner; event spawning in extra dimensions is disabled", e);
            return false;
        }
    }

    public static int intConfig(String field, int fallback) {
        Object value = config(field);
        return value instanceof Number number ? number.intValue() : fallback;
    }

    public static double doubleConfig(String field, double fallback) {
        Object value = config(field);
        return value instanceof Number number ? number.doubleValue() : fallback;
    }

    private static Object config(String field) {
        Supplier<?> supplier = CONFIGS.get(field);
        if (supplier == null) {
            if (MISSING_CONFIGS.contains(field)) {
                return null;
            }
            try {
                Object value = Class.forName(COMMON_CONFIGS).getField(field).get(null);
                if (value == null) {
                    // 配置还没建好，下次再取
                    return null;
                }
                if (!(value instanceof Supplier<?> found)) {
                    throw new IllegalStateException(field + " is not a config value");
                }
                supplier = found;
                CONFIGS.put(field, supplier);
            } catch (ReflectiveOperationException | RuntimeException e) {
                MISSING_CONFIGS.add(field);
                LOGGER.warn("Could not read Confluence config {}; using the default value", field, e);
                return null;
            }
        }
        try {
            return supplier.get();
        } catch (RuntimeException e) {
            // 配置文件还没加载
            return null;
        }
    }

    /** 这些维度里的玩家（维度不存在就跳过）。 */
    @SafeVarargs
    public static List<ServerPlayer> playersIn(MinecraftServer server, ResourceKey<Level>... dimensions) {
        List<ServerPlayer> players = new ArrayList<>();
        for (ResourceKey<Level> key : dimensions) {
            ServerLevel level = server.getLevel(key);
            if (level != null) {
                players.addAll(level.players());
            }
        }
        return players;
    }

    /** 清掉记录里的怪并清空记录。 */
    public static void discardAll(Set<Entity> spawned) {
        for (Entity entity : spawned) {
            entity.discard();
        }
        spawned.clear();
    }

    /** 同 GameEventSystem.removeUnTracked：所在区块没加载的怪清掉，已移除的从记录里去掉。 */
    public static void removeUntracked(Set<Entity> spawned, ServerLevel level) {
        spawned.removeIf(entity -> {
            ChunkPos pos = entity.chunkPosition();
            if (level.getChunkSource().getChunkNow(pos.x, pos.z) == null) {
                entity.discard();
                return true;
            }
            return entity.isRemoved();
        });
    }

    /**
     * 史莱姆雨在额外维度里的一次刷怪，照搬 SlimeRainGameEvent.tick 的主世界部分：
     * 数量上限、间隔系数、每批数量读 Confluence 的史莱姆雨配置；区块刷怪速度按默认值（不吃和平蜡烛等区块效果）。
     */
    public static void slimeRainTick(ServerLevel level, Set<Entity> spawned,
                                     WeightedRandomList<MobSpawnSettings.SpawnerData> spawnerData) {
        removeUntracked(spawned, level);
        List<ServerPlayer> players = level.players();
        if (players.isEmpty()) {
            return;
        }
        int max = intConfig("SLIME_RAIN_EVENT_MAX_ENEMIES_BASE", 25)
                + players.size() * intConfig("SLIME_RAIN_EVENT_MAX_ENEMIES_PER_PLAYER", 25);
        if (spawned.size() >= max) {
            return;
        }
        int interval = Math.max(1, Mth.floor(20.0 * doubleConfig("SLIME_RAIN_EVENT_SPAWN_INTERVAL_FACTOR", 1.0)));
        int tryTimes = intConfig("SLIME_RAIN_EVENT_SPAWN_GROUP_SIZE", 4);
        RandomSource random = level.random;
        for (ServerPlayer player : players) {
            if (random.nextInt(interval) != 0) {
                continue;
            }
            Vec3 position = player.position();
            double y = position.y + SLIME_RAIN_HEIGHT;
            for (int i = 0; i < tryTimes; i++) {
                Optional<MobSpawnSettings.SpawnerData> picked = spawnerData.getRandom(random);
                if (picked.isEmpty()) {
                    continue;
                }
                MobSpawnSettings.SpawnerData data = picked.get();
                int count = random.nextIntBetweenInclusive(data.minCount, data.maxCount);
                for (int j = 0; j < count; j++) {
                    double x = randomAround(random, position.x);
                    double z = randomAround(random, position.z);
                    if (level.getChunkSource().getChunkNow(SectionPos.posToSectionCoord(x),
                            SectionPos.posToSectionCoord(z)) == null) {
                        continue;
                    }
                    Entity entity = data.type.spawn(level, BlockPos.containing(x, y, z), MobSpawnType.EVENT);
                    if (entity == null) {
                        continue;
                    }
                    entity.addTag(SLIME_RAIN_TAG);
                    spawned.add(entity);
                    if (entity instanceof Mob mob && player.canBeSeenAsEnemy()) {
                        mob.setTarget(player);
                    }
                }
            }
        }
    }

    /** 同 LibMathUtils.randomFromTo：在中心两侧 24～32 格内随机取一个坐标。 */
    private static double randomAround(RandomSource random, double center) {
        if (random.nextBoolean()) {
            return Mth.nextDouble(random, center + SPAWN_DISTANCE_MIN, center + SPAWN_DISTANCE_MAX);
        }
        return Mth.nextDouble(random, center - SPAWN_DISTANCE_MAX, center - SPAWN_DISTANCE_MIN);
    }
}
