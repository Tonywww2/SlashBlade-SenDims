package com.tonywww.slashblade_sendims.compat.xaero;

import com.tonywww.slashblade_sendims.client.compat.xaero.XaeroCaveMode;
import com.tonywww.slashblade_sendims.client.compat.xaero.XaeroDimension;
import com.tonywww.slashblade_sendims.client.compat.xaero.XaeroLayerBrowse;
import com.tonywww.slashblade_sendims.client.compat.xaero.XaeroReachedLayers;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import xaero.map.MapProcessor;
import xaero.map.config.util.WorldMapClientConfigUtils;
import xaero.map.gui.GuiMap;
import xaero.map.region.MapRegion;

/** "分层浏览"档和 Xaero 世界地图之间的换算：全屏地图该显示哪一层，某个地图区域在这一档下能不能读。 */
public final class BrowsedLayer {
    private BrowsedLayer() {}

    /** 全屏地图要显示的洞穴层编号；全屏地图没打开，或者不在分层浏览档时，就是 natural。 */
    public static int shown(MapProcessor processor, int natural) {
        // 声明成 Object：GuiMap 的父类在 Xaero 内嵌的库里，编译时看不到
        Object screen = Minecraft.m_91087_().f_91080_;
        if (!(screen instanceof GuiMap) && !MapProcessor.shouldSkipWorldRender()) return natural;
        XaeroDimension dimension = processor.getMapWorld() == null ? null : (XaeroDimension) processor.getMapWorld().getCurrentDimension();
        if (dimension == null || dimension.sdbf$caveMode() != XaeroCaveMode.BROWSE
                || !WorldMapClientConfigUtils.getEffectiveCaveModeAllowed()) return natural;
        return XaeroLayerBrowse.shownId(dimension);
    }

    /** 单人世界的浏览层：地图从存档生成，只画到达过的区块。 */
    public static boolean isLimited(MapRegion region) {
        return XaeroLayerBrowse.isWorldSaveId(region.getCaveLayer());
    }

    public static boolean isReached(MapRegion region) {
        return isLimited(region) && XaeroReachedLayers.hasRegion(dimension(region), layer(region), region.getRegionX(), region.getRegionZ());
    }

    public static int layer(MapRegion region) {
        return XaeroLayerBrowse.layerOf(region.getCaveLayer());
    }

    public static ResourceKey<Level> dimension(MapRegion region) {
        return region.getDim().getDimId();
    }
}
