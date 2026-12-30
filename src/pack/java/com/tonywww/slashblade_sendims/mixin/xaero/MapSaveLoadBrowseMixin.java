package com.tonywww.slashblade_sendims.mixin.xaero;

import com.tonywww.slashblade_sendims.client.compat.xaero.XaeroReachedLayers;
import com.tonywww.slashblade_sendims.compat.xaero.BrowsedLayer;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xaero.map.biome.BiomeGetter;
import xaero.map.file.MapSaveLoad;
import xaero.map.region.MapRegion;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** 分层浏览：单人世界的浏览层何时用缓存图片、何时从存档重画。 */
@Pseudo
@Mixin(value = MapSaveLoad.class, remap = false)
public abstract class MapSaveLoadBrowseMixin {
    @Shadow public abstract File getFile(MapRegion region);

    /** 先前只为显示领地高亮而创建的区域，到达之后要能读取地形。 */
    @Redirect(method = "run", at = @At(value = "INVOKE", target = "Lxaero/map/region/MapRegion;hasHadTerrain()Z", ordinal = 0))
    private boolean sdbf$terrainOnceReached(MapRegion region) {
        if (!region.hasHadTerrain() && BrowsedLayer.isReached(region)) region.setHasHadTerrain();
        return region.hasHadTerrain();
    }

    @Redirect(method = "run", at = @At(value = "INVOKE", target = "Lxaero/map/region/MapRegion;setLookedForCache(Z)V"))
    private void sdbf$compareCacheWithWorld(MapRegion region, boolean looked) {
        region.setLookedForCache(looked);
        if (!BrowsedLayer.isLimited(region)) return;
        File cache = region.getCacheFile();
        File world = this.getFile(region);
        XaeroReachedLayers.cacheFound(BrowsedLayer.dimension(region), BrowsedLayer.layer(region), region.getRegionX(), region.getRegionZ(),
                cache == null ? 0 : cache.lastModified(), world == null ? 0 : world.lastModified());
    }

    /** 刚探索到的区域可能还没写进区域文件，但生成地图时能直接从服务端读到，不能因为文件不存在就放弃。 */
    @Redirect(method = "loadRegion", at = @At(value = "INVOKE", target = "Ljava/io/File;exists()Z", ordinal = 0))
    private boolean sdbf$unsavedRegionExists(File file, MapRegion region) {
        return file.exists() || BrowsedLayer.isReached(region);
    }

    @Redirect(method = "loadRegion", at = @At(value = "INVOKE", target = "Ljava/nio/file/Files;size(Ljava/nio/file/Path;)J", ordinal = 0))
    private long sdbf$unsavedRegionSize(Path path, MapRegion region) throws IOException {
        return BrowsedLayer.isReached(region) ? Long.MAX_VALUE : Files.size(path);
    }

    @Inject(method = "loadRegion", at = @At("RETURN"))
    private void sdbf$retryLater(MapRegion region, HolderLookup<Block> blockLookup, Registry<Block> blocks, Registry<Fluid> fluids,
                                 BiomeGetter biomes, boolean debug, int extraAttempts, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() || !BrowsedLayer.isLimited(region)) return;
        XaeroReachedLayers.buildFailed(BrowsedLayer.dimension(region), BrowsedLayer.layer(region), region.getRegionX(), region.getRegionZ());
    }
}
