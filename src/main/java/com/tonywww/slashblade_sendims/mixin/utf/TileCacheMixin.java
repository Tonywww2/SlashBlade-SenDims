package com.tonywww.slashblade_sendims.mixin.utf;

import com.tonywww.slashblade_sendims.performance.UtfTileEvent;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Pseudo
@Mixin(targets = "com.pandaismyname1.ultraterraforged.world.worldgen.tile.TileCache", remap = false)
abstract class TileCacheMixin {
    // A bordered 8x8 tile contains 25,600 cells. Limit retained tiles, leaving the native single-flight cache intact.
    @ModifyConstant(method = "<init>", constant = @Constant(intValue = 256), require = 1, allow = 1)
    private int sendims$limitTiles(int original) {
        return 160;
    }

    @Shadow private int tileSize;
    @Shadow public abstract int chunkToTile(int chunk);

    @Inject(method = "dropAtChunk", at = @At(value = "INVOKE",
            target = "Lcom/pandaismyname1/ultraterraforged/concurrent/cache/Cache;remove(J)V"), cancellable = true, require = 1)
    private void sendims$retire(int x, int z, CallbackInfo ci) {
        // All chunks have finished the UTF stage, but neighboring aquifers and later
        // biome lookups still need this exact tile. Keep its native cache entry and
        // let the existing size/time limits retire it. Never close a tile still in use.
        if (tileSize == 3) {
            UtfTileEvent.record(chunkToTile(x), chunkToTile(z), "retain");
            ci.cancel();
        } else {
            UtfTileEvent.record(chunkToTile(x), chunkToTile(z), "retire");
        }
    }
}
