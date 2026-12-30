package com.tonywww.slashblade_sendims.client.compat.xaero;

import com.tonywww.slashblade_sendims.SenDims;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2LongMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * 单人世界里每个维度、每个层级到达过的区块，"分层浏览"只显示这些区块。
 * <p>
 * 地图处于洞穴视图时，把玩家脚下所在层级（Y >> 4）里小地图看得到的区块记为到达过。记录按 Xaero 的地图区域
 * （32×32 区块）存成位图，位置和层级没变就不重复计算；数据保存在存档的 data 目录，有变化才写，每分钟最多一次。
 * 多人世界不需要这份记录：Xaero 在那里只画得出走过的地方。
 * <p>
 * 地图线程也会读取，所以公开方法都加锁。
 */
@Mod.EventBusSubscriber(modid = SenDims.MOD_ID, value = Dist.CLIENT)
public final class XaeroReachedLayers {
    private static final String FILE_NAME = "slashblade_sendims_xaero_layers.dat";
    private static final int REGION_SHIFT = 5;
    private static final int REGION_SIZE = 1 << REGION_SHIFT;
    private static final int MIN_RADIUS = 2;
    /** Xaero 写洞穴地图的最远距离 */
    private static final int MAX_RADIUS = 16;
    /** 快速下落或上升时，途经的层级只记身边这几个区块 */
    private static final int PASSING_RADIUS = 4;
    private static final double PASSING_SPEED = 0.5;
    private static final int TOUCH_INTERVAL = 20;
    private static final int SAVE_INTERVAL = 1200;
    /** 重画要重读整个区域：又到达了新的区块时，和上次至少隔这么久 */
    private static final long EXPAND_MILLIS = 3000;
    /** 没有新的区块、只是玩家又在附近活动过（方块可能变了）时，隔得更久 */
    private static final long REFRESH_MILLIS = 30000;
    /** 区域读取失败，或者有区块还没生成完时，隔这么久再读一次 */
    private static final long RETRY_MILLIS = 5000;
    /** 等区块生成完的最长时间，从玩家最后一次在附近算起 */
    private static final long WAIT_MILLIS = 60000;

    private static final class Region {
        /** 第 z 个整数的第 x 位对应区域内的区块 (x, z) */
        final int[] rows = new int[REGION_SIZE];
        long changedAt;
        /** 当前图片是什么时候的数据，只在本次游戏内有意义 */
        long shownAt;
        long retryAt;
        /** 当前图片里缺少还没生成完的区块，在这个时间之前会重读 */
        long waitUntil;
    }

    private static final class Dimension {
        final Int2ObjectMap<Long2ObjectMap<Region>> layers = new Int2ObjectOpenHashMap<>();
        /** 区域 -> 玩家最后一次在附近的时间：附近的方块可能变过 */
        final Long2LongMap touched = new Long2LongOpenHashMap();
        long savedAt;
    }

    private static final Map<ResourceKey<Level>, Dimension> DIMENSIONS = new HashMap<>();
    private static IntegratedServer world;
    private static Path file;
    private static boolean unsaved;
    private static CompletableFuture<Void> lastWrite = CompletableFuture.completedFuture(null);

    private static int ticks;
    private static ResourceKey<Level> lastDimension;
    private static long lastChunk;
    private static int lastLayer;
    private static int lastRadius;

    private XaeroReachedLayers() {}

    /** 每个客户端 tick 由小地图调用；visibleBlocks 是小地图从中心到边缘的格数。 */
    public static synchronized void onClientTick(double visibleBlocks) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        IntegratedServer server = mc.getSingleplayerServer();
        if (player == null || server == null) return;
        if (server != world) open(server);

        ResourceKey<Level> key = player.level().dimension();
        ChunkPos chunk = player.chunkPosition();
        boolean moved = key != lastDimension || chunk.toLong() != lastChunk;
        ticks++;
        if (moved || ticks % TOUCH_INTERVAL == 0 && mc.screen == null) touch(key, chunk);
        if (ticks % SAVE_INTERVAL == 0) save();

        int layer = XaeroLayerBrowse.layerAt(player.getY());
        int radius = Mth.clamp(Mth.ceil(visibleBlocks / 16), MIN_RADIUS, Math.min(MAX_RADIUS, mc.options.getEffectiveRenderDistance()));
        if (Math.abs(player.getDeltaMovement().y) > PASSING_SPEED) radius = Math.min(radius, PASSING_RADIUS);
        if (XaeroLayerBrowse.naturalLayer() == XaeroLayerBrowse.SURFACE || player.level().isOutsideBuildHeight(layer << 4)) radius = 0;
        if (!moved && layer == lastLayer && radius == lastRadius) return;
        lastDimension = key;
        lastChunk = chunk.toLong();
        lastLayer = layer;
        lastRadius = radius;
        if (radius > 0) reach(key, layer, chunk, radius);
    }

    @SubscribeEvent
    public static synchronized void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        save();
        world = null;
        file = null;
        lastDimension = null;
        DIMENSIONS.clear();
        XaeroLayerBrowse.reset();
    }

    public static synchronized boolean hasLayer(ResourceKey<Level> key, int layer) {
        Dimension dimension = DIMENSIONS.get(key);
        return dimension != null && dimension.layers.containsKey(layer);
    }

    public static synchronized boolean hasRegion(ResourceKey<Level> key, int layer, int x, int z) {
        return region(key, layer, x, z) != null;
    }

    /** 该区域到达过，而且不在读取失败后的等待时间里。 */
    public static synchronized boolean canLoad(ResourceKey<Level> key, int layer, int x, int z) {
        Region region = region(key, layer, x, z);
        return region != null && System.currentTimeMillis() >= region.retryAt;
    }

    /** 开始从存档生成该区域的地图，返回到达过的区块；没到达过返回 null。 */
    public static synchronized int[] startBuild(ResourceKey<Level> key, int layer, int x, int z) {
        Region region = region(key, layer, x, z);
        if (region == null) return null;
        region.shownAt = System.currentTimeMillis();
        region.waitUntil = 0;
        return region.rows.clone();
    }

    /** 有到达过的区块还没生成完，例如刚传送到新地形：玩家在附近时稍后再读一次，读之前要重新存盘。 */
    public static synchronized void chunksMissing(ResourceKey<Level> key, int layer, int x, int z) {
        Region region = region(key, layer, x, z);
        if (region == null) return;
        Dimension dimension = DIMENSIONS.get(key);
        region.waitUntil = dimension.touched.get(ChunkPos.asLong(x, z)) + WAIT_MILLIS;
        dimension.savedAt = 0;
    }

    public static synchronized void buildFailed(ResourceKey<Level> key, int layer, int x, int z) {
        Region region = region(key, layer, x, z);
        if (region != null) region.retryAt = System.currentTimeMillis() + RETRY_MILLIS;
    }

    /** 准备显示缓存图片：记下图片的时间；之后存档又写过这个区域，或者没有缓存，就当作需要重画。 */
    public static synchronized void cacheFound(ResourceKey<Level> key, int layer, int x, int z, long cachedAt, long worldSavedAt) {
        Region region = region(key, layer, x, z);
        if (region != null) region.shownAt = worldSavedAt > cachedAt ? 0 : cachedAt;
    }

    /** 该区域的图片是否已经过时：之后又到达了新的区块，或者玩家又在附近活动过，或者在等区块生成完。 */
    public static synchronized boolean isOutdated(ResourceKey<Level> key, int layer, int x, int z) {
        Region region = region(key, layer, x, z);
        if (region == null) return false;
        long now = System.currentTimeMillis();
        long age = now - region.shownAt;
        return region.changedAt > region.shownAt && age >= EXPAND_MILLIS
                || now < region.waitUntil && age >= RETRY_MILLIS
                || DIMENSIONS.get(key).touched.get(ChunkPos.asLong(x, z)) > region.shownAt && age >= REFRESH_MILLIS;
    }

    /** 读取该区域之前是否要先让服务端把内存里的区块写进存档；存一次对整个维度有效，玩家没再去过附近就不用重复存。 */
    public static synchronized boolean claimWorldSave(ResourceKey<Level> key, int x, int z) {
        Dimension dimension = DIMENSIONS.get(key);
        if (dimension == null || dimension.touched.get(ChunkPos.asLong(x, z)) <= dimension.savedAt) return false;
        dimension.savedAt = System.currentTimeMillis();
        return true;
    }

    private static Region region(ResourceKey<Level> key, int layer, int x, int z) {
        Dimension dimension = DIMENSIONS.get(key);
        Long2ObjectMap<Region> regions = dimension == null ? null : dimension.layers.get(layer);
        return regions == null ? null : regions.get(ChunkPos.asLong(x, z));
    }

    private static void touch(ResourceKey<Level> key, ChunkPos chunk) {
        Dimension dimension = DIMENSIONS.computeIfAbsent(key, k -> new Dimension());
        long now = System.currentTimeMillis();
        for (int x = chunk.x - MAX_RADIUS >> REGION_SHIFT; x <= chunk.x + MAX_RADIUS >> REGION_SHIFT; x++) {
            for (int z = chunk.z - MAX_RADIUS >> REGION_SHIFT; z <= chunk.z + MAX_RADIUS >> REGION_SHIFT; z++) {
                dimension.touched.put(ChunkPos.asLong(x, z), now);
            }
        }
    }

    private static void reach(ResourceKey<Level> key, int layer, ChunkPos chunk, int radius) {
        Long2ObjectMap<Region> regions = DIMENSIONS.computeIfAbsent(key, k -> new Dimension())
                .layers.computeIfAbsent(layer, l -> new Long2ObjectOpenHashMap<>());
        long now = System.currentTimeMillis();
        for (int regionX = chunk.x - radius >> REGION_SHIFT; regionX <= chunk.x + radius >> REGION_SHIFT; regionX++) {
            int firstX = Math.max(chunk.x - radius - (regionX << REGION_SHIFT), 0);
            int lastX = Math.min(chunk.x + radius - (regionX << REGION_SHIFT), REGION_SIZE - 1);
            int row = -1 >>> REGION_SIZE - 1 - (lastX - firstX) << firstX;
            for (int regionZ = chunk.z - radius >> REGION_SHIFT; regionZ <= chunk.z + radius >> REGION_SHIFT; regionZ++) {
                int firstZ = Math.max(chunk.z - radius - (regionZ << REGION_SHIFT), 0);
                int lastZ = Math.min(chunk.z + radius - (regionZ << REGION_SHIFT), REGION_SIZE - 1);
                Region region = regions.computeIfAbsent(ChunkPos.asLong(regionX, regionZ), k -> new Region());
                for (int z = firstZ; z <= lastZ; z++) {
                    if ((region.rows[z] & row) == row) continue;
                    region.rows[z] |= row;
                    region.changedAt = now;
                    unsaved = true;
                }
            }
        }
    }

    private static void open(IntegratedServer server) {
        lastWrite.join();
        world = server;
        file = server.getWorldPath(LevelResource.ROOT).resolve("data").resolve(FILE_NAME);
        lastDimension = null;
        unsaved = false;
        DIMENSIONS.clear();
        if (!Files.isRegularFile(file)) return;
        try {
            CompoundTag root = NbtIo.readCompressed(file.toFile());
            for (String id : root.getAllKeys()) {
                ResourceLocation location = ResourceLocation.tryParse(id);
                if (location != null) DIMENSIONS.put(ResourceKey.create(Registries.DIMENSION, location), read(root.getCompound(id)));
            }
        } catch (IOException | RuntimeException e) {
            SenDims.LOGGER.warn("Failed to read reached map layers from {}", file, e);
        }
    }

    private static void save() {
        if (!unsaved || file == null) return;
        unsaved = false;
        CompoundTag root = new CompoundTag();
        DIMENSIONS.forEach((key, dimension) -> {
            if (!dimension.layers.isEmpty()) root.put(key.location().toString(), write(dimension));
        });
        Path target = file;
        lastWrite = lastWrite.thenRunAsync(() -> write(root, target), Util.ioPool());
    }

    private static void write(CompoundTag root, Path target) {
        Path temporary = target.resolveSibling(FILE_NAME + ".tmp");
        try {
            NbtIo.writeCompressed(root, temporary.toFile());
            Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException | RuntimeException e) {
            SenDims.LOGGER.warn("Failed to save reached map layers to {}", target, e);
        }
    }

    /** 每层一项：regions 是区域坐标，rows 是依次排列的位图，changed 是各区域最后变化的时间。 */
    private static CompoundTag write(Dimension dimension) {
        CompoundTag layers = new CompoundTag();
        dimension.layers.forEach((layer, regions) -> {
            long[] keys = new long[regions.size()];
            int[] rows = new int[regions.size() * REGION_SIZE];
            long[] changed = new long[regions.size()];
            int i = 0;
            for (Long2ObjectMap.Entry<Region> entry : regions.long2ObjectEntrySet()) {
                keys[i] = entry.getLongKey();
                changed[i] = entry.getValue().changedAt;
                System.arraycopy(entry.getValue().rows, 0, rows, i++ * REGION_SIZE, REGION_SIZE);
            }
            CompoundTag tag = new CompoundTag();
            tag.putLongArray("regions", keys);
            tag.putIntArray("rows", rows);
            tag.putLongArray("changed", changed);
            layers.put(Integer.toString(layer), tag);
        });
        return layers;
    }

    private static Dimension read(CompoundTag layers) {
        Dimension dimension = new Dimension();
        for (String layer : layers.getAllKeys()) {
            CompoundTag tag = layers.getCompound(layer);
            long[] keys = tag.getLongArray("regions");
            int[] rows = tag.getIntArray("rows");
            long[] changed = tag.getLongArray("changed");
            Long2ObjectMap<Region> regions = new Long2ObjectOpenHashMap<>();
            for (int i = 0; i < keys.length; i++) {
                Region region = new Region();
                System.arraycopy(rows, i * REGION_SIZE, region.rows, 0, REGION_SIZE);
                region.changedAt = changed[i];
                regions.put(keys[i], region);
            }
            dimension.layers.put(Integer.parseInt(layer), regions);
        }
        return dimension;
    }
}
