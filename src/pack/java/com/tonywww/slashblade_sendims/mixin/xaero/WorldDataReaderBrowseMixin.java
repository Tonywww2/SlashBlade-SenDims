package com.tonywww.slashblade_sendims.mixin.xaero;

import com.tonywww.slashblade_sendims.client.compat.xaero.XaeroReachedLayers;
import com.tonywww.slashblade_sendims.compat.xaero.BrowsedLayer;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.storage.ChunkStorage;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import xaero.map.executor.Executor;
import xaero.map.file.worldsave.WorldDataReader;
import xaero.map.region.MapRegion;
import xaero.map.region.MapTileChunk;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/** 分层浏览：从存档生成浏览层时只读到达过的区块，其余当作不存在，不读盘也不解析。 */
@Pseudo
@Mixin(value = WorldDataReader.class, remap = false)
public abstract class WorldDataReaderBrowseMixin {
    @Unique private static final int[] SDBF$NOTHING = new int[32];
    @Unique private static final CompletableFuture<Optional<CompoundTag>> SDBF$NO_CHUNK = CompletableFuture.completedFuture(Optional.empty());
    /** 正在生成的区域里到达过的区块；null = 不是浏览层，照常读取 */
    @Unique private int[] sdbf$reached;

    @Inject(method = "buildRegion", at = @At("HEAD"))
    private void sdbf$loadReached(MapRegion region, ServerLevel level, HolderLookup<Block> blockLookup, Registry<Block> blocks,
                                  Registry<Fluid> fluids, boolean loading, int[] chunkCount, Executor renderExecutor,
                                  CallbackInfoReturnable<Boolean> cir) {
        this.sdbf$reached = null;
        if (!BrowsedLayer.isLimited(region)) return;
        int[] reached = XaeroReachedLayers.startBuild(BrowsedLayer.dimension(region), BrowsedLayer.layer(region),
                region.getRegionX(), region.getRegionZ());
        this.sdbf$reached = reached == null ? SDBF$NOTHING : reached;
    }

    @Inject(method = "buildRegion", at = @At("RETURN"))
    private void sdbf$noteMissingChunks(MapRegion region, ServerLevel level, HolderLookup<Block> blockLookup, Registry<Block> blocks,
                                        Registry<Fluid> fluids, boolean loading, int[] chunkCount, Executor renderExecutor,
                                        CallbackInfoReturnable<Boolean> cir) {
        if (this.sdbf$reached == null || !cir.getReturnValueZ()) return;
        for (int i = 0; i < 1024; i++) {
            int x = i & 31;
            int z = i >> 5;
            if ((this.sdbf$reached[z] >>> x & 1) == 0) continue;
            MapTileChunk tiles = region.getChunk(x >> 2, z >> 2);
            if (tiles != null && tiles.getTile(x & 3, z & 3) != null) continue;
            XaeroReachedLayers.chunksMissing(BrowsedLayer.dimension(region), BrowsedLayer.layer(region), region.getRegionX(), region.getRegionZ());
            return;
        }
    }

    /** Xaero 每生成一个区域都让服务端存一次区块；浏览层只在玩家去过附近之后存一次。 */
    @Redirect(method = "buildRegion", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/MinecraftServer;m_18707_(Ljava/lang/Runnable;)Ljava/util/concurrent/CompletableFuture;"))
    private CompletableFuture<Void> sdbf$saveOnlyIfNeeded(MinecraftServer server, Runnable save, MapRegion region) {
        if (this.sdbf$reached != null && !XaeroReachedLayers.claimWorldSave(BrowsedLayer.dimension(region), region.getRegionX(), region.getRegionZ())) {
            return CompletableFuture.completedFuture(null);
        }
        return server.m_18707_(save);
    }

    @Redirect(method = "readChunkNBTCompounds", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/chunk/storage/ChunkStorage;m_223454_(Lnet/minecraft/world/level/ChunkPos;)Ljava/util/concurrent/CompletableFuture;"))
    private CompletableFuture<Optional<CompoundTag>> sdbf$readReachedChunk(ChunkStorage storage, ChunkPos chunk) {
        if (this.sdbf$reached != null && (this.sdbf$reached[chunk.f_45579_ & 31] >>> (chunk.f_45578_ & 31) & 1) == 0) return SDBF$NO_CHUNK;
        return storage.m_223454_(chunk);
    }

    /** 区域外面一圈的区块只用来混合边缘的群系颜色，浏览层不读。 */
    @Redirect(method = "handleTileChunkOutsideRegion", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/chunk/storage/ChunkStorage;m_223454_(Lnet/minecraft/world/level/ChunkPos;)Ljava/util/concurrent/CompletableFuture;"))
    private CompletableFuture<Optional<CompoundTag>> sdbf$skipNeighbour(ChunkStorage storage, ChunkPos chunk) {
        return this.sdbf$reached != null ? SDBF$NO_CHUNK : storage.m_223454_(chunk);
    }
}
