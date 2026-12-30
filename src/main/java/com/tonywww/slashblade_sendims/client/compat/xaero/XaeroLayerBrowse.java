package com.tonywww.slashblade_sendims.client.compat.xaero;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelHeightAccessor;

import java.util.HashMap;
import java.util.Map;

/**
 * "分层浏览"档的选层：全屏地图显示哪一层，由面板上的滑条和输入框决定。
 * <p>
 * 层级 = Y >> 4，每层从顶端往下渲染 {@link XaeroCaveMode#CAVE_DEPTH} 格。没有手动选过时跟随玩家所在的层级，
 * 手动选的层级保留到玩家自己换层为止。只有渲染线程使用。
 */
public final class XaeroLayerBrowse {
    /** 地表，和 Xaero 的地表层编号相同 */
    public static final int SURFACE = Integer.MAX_VALUE;
    /** 单人世界里浏览用的层加上这个数作为编号，地图数据和缓存与前两档分开 */
    private static final int WORLD_SAVE_ID = 4096;
    /** 拖动滑条时停下这么久才换层，途经的层级不加载 */
    private static final long SETTLE_MILLIS = 200;
    private static final int DEFAULT_LOWEST = -4;
    private static final int DEFAULT_HIGHEST = 19;

    private static final String KEY_LAYER = "gui.slashblade_sendims.xaero_layer";
    private static final String KEY_SURFACE = "gui.slashblade_sendims.xaero_layer.surface";
    private static final String KEY_UNREACHED = "gui.slashblade_sendims.xaero_layer.unreached";

    /** 手动选的层级，以及当时玩家所在的层级 */
    private record Choice(int layer, int playerLayer) {}

    private static final Map<ResourceKey<Level>, Choice> CHOICES = new HashMap<>();
    private static int naturalLayer = SURFACE;
    private static ResourceKey<Level> shownDimension;
    private static int shownLayer = SURFACE;
    private static long chosenAt;

    private XaeroLayerBrowse() {}

    /** Xaero 按玩家位置算出的洞穴层，小地图和前两档用的就是它。 */
    public static void setNaturalLayer(int layer) {
        naturalLayer = layer;
    }

    public static int naturalLayer() {
        return naturalLayer;
    }

    public static int layerAt(double y) {
        return Mth.floor(y) >> 4;
    }

    /** 该编号是否属于单人世界的浏览层 */
    public static boolean isWorldSaveId(int id) {
        return id > WORLD_SAVE_ID >> 1 && id != SURFACE;
    }

    /** 浏览层编号对应的层级 */
    public static int layerOf(int id) {
        return isWorldSaveId(id) ? id - WORLD_SAVE_ID : id;
    }

    /** 该层的切片顶端 */
    public static int topOf(int id) {
        return id == SURFACE ? SURFACE : (layerOf(id) << 4) + 15;
    }

    /** 全屏地图现在要显示的洞穴层编号 */
    public static int shownId(XaeroDimension dimension) {
        ResourceKey<Level> key = dimension.sdbf$id();
        if (key != shownDimension || Util.getMillis() - chosenAt >= SETTLE_MILLIS) {
            shownDimension = key;
            shownLayer = selected(dimension);
        }
        return shownLayer != SURFACE && dimension.sdbf$fromWorldSave() ? shownLayer + WORLD_SAVE_ID : shownLayer;
    }

    public static int selected(XaeroDimension dimension) {
        int playerLayer = playerLayer(dimension);
        Choice choice = CHOICES.get(dimension.sdbf$id());
        return choice != null && choice.playerLayer == playerLayer ? choice.layer : playerLayer;
    }

    public static void select(XaeroDimension dimension, int layer) {
        if (layer == selected(dimension)) return;
        CHOICES.put(dimension.sdbf$id(), new Choice(layer, playerLayer(dimension)));
        chosenAt = Util.getMillis();
    }

    public static int lowest(XaeroDimension dimension) {
        LevelHeightAccessor heights = heights(dimension);
        return heights == null ? DEFAULT_LOWEST : heights.getMinSection();
    }

    public static int highest(XaeroDimension dimension) {
        LevelHeightAccessor heights = heights(dimension);
        return heights == null ? DEFAULT_HIGHEST : heights.getMaxSection() - 1;
    }

    /** 滑条文字：地表，或该层的 Y 范围；单人世界里没到过的层级会注明。 */
    public static Component label(XaeroDimension dimension, int layer) {
        if (layer == SURFACE) return Component.translatable(KEY_SURFACE);
        MutableComponent range = Component.translatable(KEY_LAYER, layer << 4, (layer << 4) + 15);
        boolean reached = !dimension.sdbf$fromWorldSave() || XaeroReachedLayers.hasLayer(dimension.sdbf$id(), layer);
        return reached ? range : Component.translatable(KEY_UNREACHED, range);
    }

    static void reset() {
        CHOICES.clear();
        naturalLayer = SURFACE;
        shownDimension = null;
    }

    /** 玩家所在的层级；不在洞穴视图里，或者看的是别的维度时，是地表。 */
    private static int playerLayer(XaeroDimension dimension) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (naturalLayer == SURFACE || player == null || player.level().dimension() != dimension.sdbf$id()) return SURFACE;
        return dimension.sdbf$fromWorldSave() ? layerAt(player.getY()) : naturalLayer;
    }

    private static LevelHeightAccessor heights(XaeroDimension dimension) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.level.dimension() == dimension.sdbf$id()) return mc.level;
        IntegratedServer server = mc.getSingleplayerServer();
        return server == null ? null : server.getLevel(dimension.sdbf$id());
    }
}
