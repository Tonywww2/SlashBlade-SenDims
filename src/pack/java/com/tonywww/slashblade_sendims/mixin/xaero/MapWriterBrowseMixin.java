package com.tonywww.slashblade_sendims.mixin.xaero;

import com.tonywww.slashblade_sendims.client.compat.xaero.XaeroLayerBrowse;
import com.tonywww.slashblade_sendims.compat.xaero.BrowsedLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import xaero.map.MapProcessor;
import xaero.map.MapWriter;
import xaero.map.region.LayeredRegionManager;
import xaero.map.region.MapLayer;

import java.util.function.BiConsumer;

/** 分层浏览：浏览别的层级时不写地图，否则玩家周围会被写进正在看的层级；走路时也不必理会浏览过的层。 */
@Pseudo
@Mixin(value = MapWriter.class, remap = false)
public abstract class MapWriterBrowseMixin {
    @Redirect(method = "onRender", at = @At(value = "INVOKE", target = "Lxaero/map/MapProcessor;isWritingPaused()Z"))
    private boolean sdbf$pauseWhileBrowsing(MapProcessor processor) {
        int natural = XaeroLayerBrowse.naturalLayer();
        return processor.isWritingPaused() || BrowsedLayer.shown(processor, natural) != natural;
    }

    /** Xaero 每写一个区块，都把其他已加载层的同一区域标为过时；浏览层有自己的判断，不参与。 */
    @Redirect(method = "writeChunk", at = @At(value = "INVOKE",
            target = "Lxaero/map/region/LayeredRegionManager;applyToEachLoadedLayer(Ljava/util/function/BiConsumer;)V"))
    private void sdbf$skipBrowsedLayers(LayeredRegionManager regions, BiConsumer<Integer, MapLayer> action) {
        regions.applyToEachLoadedLayer((id, layer) -> {
            if (!XaeroLayerBrowse.isWorldSaveId(id)) action.accept(id, layer);
        });
    }
}
