package com.tonywww.slashblade_sendims.mixin.utf;

import com.tonywww.slashblade_sendims.performance.UtfTileEvent;
import com.tonywww.slashblade_sendims.worldgen.UtfMountainStreams;
import com.pandaismyname1.ultraterraforged.world.worldgen.tile.Tile;
import com.pandaismyname1.ultraterraforged.world.worldgen.tile.filter.WorldFilters;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;
import java.util.concurrent.CompletableFuture;
import com.pandaismyname1.ultraterraforged.world.worldgen.tile.Size;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.pandaismyname1.ultraterraforged.world.worldgen.tile.TileGenerator", remap = false)
abstract class TileGeneratorMixin {
    @Shadow private Size tileSizeChunks;
    @Shadow private int batchCount;
    @Shadow private int batchSize;

    // A bordered 8x8 tile contains 25,600 cells. Limit idle backing arrays, never active generation.
    @ModifyConstant(method = "<init>", constant = @Constant(intValue = 100), require = 2, allow = 2)
    private int sendims$limitIdleArrays(int original) {
        return 16;
    }

    // Distribute a 10x10 generation tile by chunk on larger machines to avoid a long final batch.
    @Inject(method = "<init>", at = @At("RETURN"), require = 1)
    private void sendims$balanceBatches(CallbackInfo ci) {
        if (batchCount == 6 && tileSizeChunks.total() == 10 && Runtime.getRuntime().availableProcessors() >= 16) {
            batchSize = 1;
            batchCount = 10;
        }
    }

    @Shadow private WorldFilters filters;

    @Inject(method = "generate", at = @At(value = "FIELD",
            target = "Lcom/pandaismyname1/ultraterraforged/world/worldgen/tile/TileGenerator;batchCount:I", ordinal = 0),
            locals = LocalCapture.CAPTURE_FAILHARD, require = 1)
    private void sendims$planStreams(int x, int z, CallbackInfoReturnable<CompletableFuture<Tile>> cir, Tile tile) {
        ((UtfMountainStreams.Source) filters).sendims$planner().prepare(tile);
    }

    @Inject(method = "generate", at = @At(value = "INVOKE",
            target = "Ljava/util/concurrent/CompletableFuture;allOf([Ljava/util/concurrent/CompletableFuture;)Ljava/util/concurrent/CompletableFuture;"),
            locals = LocalCapture.CAPTURE_FAILHARD, require = 1)
    private void sendims$includeStreams(int x, int z, CallbackInfoReturnable<CompletableFuture<Tile>> cir,
                                         Tile tile, CompletableFuture<?>[] batches) {
        CompletableFuture<?> plan = ((UtfMountainStreams.Pending) tile).sendims$plan();
        if (plan != null) batches[0] = CompletableFuture.allOf(batches[0], plan);
    }

    @Inject(method = "generate", at = @At("RETURN"), require = 1)
    private void sendims$observeTile(int x, int z, CallbackInfoReturnable<CompletableFuture<Tile>> cir) {
        UtfTileEvent.track(x, z, cir.getReturnValue());
    }
}
