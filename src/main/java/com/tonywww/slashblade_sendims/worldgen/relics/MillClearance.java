package com.tonywww.slashblade_sendims.worldgen.relics;

import com.mojang.serialization.Codec;
import com.tonywww.slashblade_sendims.worldgen.SaturnRingWorldGenRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

/** Twilight's own no_structure filter only sees its landmarks. */
public final class MillClearance extends PlacementFilter {
    public static final Codec<MillClearance> CODEC = Codec.unit(new MillClearance());
    private static final ResourceLocation MILL = ResourceLocation.fromNamespaceAndPath("sdbf", "relics/mill");

    private MillClearance() {}

    @Override
    protected boolean shouldPlace(PlacementContext context, RandomSource random, BlockPos pos) {
        var region = context.getLevel();
        var mill = region.registryAccess().registryOrThrow(Registries.STRUCTURE).get(MILL);
        if (mill == null) return true;
        // Lakes extend east/south of their origin. Hollow trees extend on all sides.
        // References exist before any features run, even for an unfinished adjacent chunk.
        int x = pos.getX() >> 4, z = pos.getZ() >> 4;
        for (int i = x-1; i <= x+1; i++) for (int j = z-1; j <= z+1; j++) {
            var chunk = region.getChunk(i, j, ChunkStatus.STRUCTURE_REFERENCES, false);
            if (chunk != null && !chunk.getReferencesForStructure(mill).isEmpty()) return false;
        }
        return true;
    }

    @Override
    public PlacementModifierType<?> type() {
        return SaturnRingWorldGenRegistry.MILL_CLEARANCE.get();
    }
}
