package com.tonywww.slashblade_sendims.mixin.utf;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(StructureStart.class)
abstract class RopeMineStreamMixin {
    // The surface jigsaw cuts the shaft AFTER UTF has filled and protected its riverbed.
    // Keep the shaft open and terminate intersecting water against a stone lip. Only
    // replace free water within this chunk, never the template's rope or support blocks.
    @Inject(method = "placeInChunk", at = @At("RETURN"), require = 1)
    private void sendims$clearShaft(WorldGenLevel level, StructureManager structures,
                                      ChunkGenerator generator, RandomSource random, BoundingBox clip,
                                      ChunkPos chunk, CallbackInfo ci) {
        StructureStart start = (StructureStart) (Object) this;
        if (!(start.getStructure() instanceof JigsawStructure) || start.getPieces().isEmpty()
                || level.getLevel().dimension() != Level.OVERWORLD) return;
        ResourceLocation id = structures.registryAccess().registryOrThrow(Registries.STRUCTURE)
                .getKey(start.getStructure());
        if (id == null || !id.getNamespace().equals("darkerdepths")) return;
        int opening = switch (id.getPath()) {
            case "rope_mine_forest" -> 2;
            case "rope_mine_desert" -> 4;
            default -> 0;
        };
        if (opening == 0) return;
        BoundingBox box = start.getPieces().get(0).getBoundingBox();
        BlockPos center = box.getCenter();
        int minY = Math.max(level.getSeaLevel(), Math.max(box.minY(), clip.minY()));
        int maxY = Math.min(box.maxY(), clip.maxY());
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dz = -opening - 1; dz <= opening + 1; dz++) {
            for (int dx = -opening - 1; dx <= opening + 1; dx++) {
                int x = center.getX() + dx;
                int z = center.getZ() + dz;
                if (!clip.isInside(x, maxY, z)) continue;
                boolean rim = Math.max(Math.abs(dx), Math.abs(dz)) > opening;
                for (int y = maxY; y >= minY; y--) {
                    pos.set(x, y, z);
                    if (level.getBlockState(pos).is(Blocks.WATER)) {
                        level.setBlock(pos, (rim ? Blocks.STONE : Blocks.AIR).defaultBlockState(), 2);
                    }
                }
            }
        }
    }
}
