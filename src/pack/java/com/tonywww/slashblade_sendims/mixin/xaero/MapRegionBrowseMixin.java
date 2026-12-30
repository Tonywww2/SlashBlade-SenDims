package com.tonywww.slashblade_sendims.mixin.xaero;

import com.tonywww.slashblade_sendims.client.compat.xaero.XaeroReachedLayers;
import com.tonywww.slashblade_sendims.compat.xaero.BrowsedLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xaero.map.region.MapRegion;

/** 分层浏览：又到达了新的区块，或者玩家又在附近活动过，这个区域才在下次看到时重画。 */
@Pseudo
@Mixin(value = MapRegion.class, remap = false)
public abstract class MapRegionBrowseMixin {
    @Inject(method = "caveStartOutdated", at = @At("RETURN"), cancellable = true)
    private void sdbf$reachedMore(CallbackInfoReturnable<Boolean> cir) {
        MapRegion region = (MapRegion) (Object) this;
        if (cir.getReturnValueZ() || !BrowsedLayer.isLimited(region)) return;
        cir.setReturnValue(XaeroReachedLayers.isOutdated(BrowsedLayer.dimension(region), BrowsedLayer.layer(region),
                region.getRegionX(), region.getRegionZ()));
    }
}
