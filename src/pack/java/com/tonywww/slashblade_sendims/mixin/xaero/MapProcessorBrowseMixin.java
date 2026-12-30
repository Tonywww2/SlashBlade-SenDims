package com.tonywww.slashblade_sendims.mixin.xaero;

import com.tonywww.slashblade_sendims.client.compat.xaero.XaeroLayerBrowse;
import com.tonywww.slashblade_sendims.client.compat.xaero.XaeroReachedLayers;
import com.tonywww.slashblade_sendims.compat.xaero.BrowsedLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xaero.map.MapProcessor;
import xaero.map.file.MapSaveLoad;
import xaero.map.file.RegionDetection;
import xaero.map.region.MapLayer;
import xaero.map.world.MapWorld;

/**
 * 分层浏览：全屏地图改为显示选中的层级，小地图和地图写入仍用玩家所在的层级；
 * 单人世界的浏览层只有到达过的区域才存在，没到过的区域不创建、不读盘。
 */
@Pseudo
@Mixin(value = MapProcessor.class, remap = false)
public abstract class MapProcessorBrowseMixin {
    @Shadow private MapWorld mapWorld;
    @Shadow private MapSaveLoad mapSaveLoad;
    @Shadow private int currentCaveLayer;

    @Inject(method = "updateCaveStart", at = @At("RETURN"))
    private void sdbf$showBrowsedLayer(CallbackInfo ci) {
        XaeroLayerBrowse.setNaturalLayer(this.currentCaveLayer);
        int shown = BrowsedLayer.shown((MapProcessor) (Object) this, this.currentCaveLayer);
        if (shown == this.currentCaveLayer) return;
        this.mapWorld.getCurrentDimension().getLayeredMapRegions().getLayer(shown).setCaveStart(XaeroLayerBrowse.topOf(shown));
        this.currentCaveLayer = shown;
    }

    @Inject(method = "regionDetectionExists", at = @At("HEAD"), cancellable = true)
    private void sdbf$onlyReachedRegions(int caveLayer, int x, int z, CallbackInfoReturnable<Boolean> cir) {
        if (!XaeroLayerBrowse.isWorldSaveId(caveLayer)) return;
        cir.setReturnValue(this.mapSaveLoad.isRegionDetectionComplete() && XaeroReachedLayers.canLoad(
                this.mapWorld.getCurrentDimension().getDimId(), XaeroLayerBrowse.layerOf(caveLayer), x, z));
    }

    /** 领地高亮会让没到过的区域也被创建，这时不给它地形数据，只显示高亮。 */
    @Redirect(method = "getLeafMapRegion", at = @At(value = "INVOKE",
            target = "Lxaero/map/region/MapLayer;getRegionDetection(II)Lxaero/map/file/RegionDetection;"))
    private RegionDetection sdbf$highlightsOnly(MapLayer layer, int x, int z, int caveLayer) {
        if (XaeroLayerBrowse.isWorldSaveId(caveLayer) && !XaeroReachedLayers.hasRegion(
                this.mapWorld.getCurrentDimension().getDimId(), XaeroLayerBrowse.layerOf(caveLayer), x, z)) return null;
        return layer.getRegionDetection(x, z);
    }
}
