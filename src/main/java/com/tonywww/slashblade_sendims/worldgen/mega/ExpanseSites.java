package com.tonywww.slashblade_sendims.worldgen.mega;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

/**
 * A satellite is never a vanilla structure reference. Predict the exact owning start (including
 * the biome, exclusions and constrained Jigsaw pass) from the original grid. No chunk tickets,
 * no global scan and no writes to the central chunk when the edge is generated first.
 */
public final class ExpanseSites {
    private static final Map<ServerLevel, Optional<Atlas>> BY_LEVEL = new WeakHashMap<>();
    private static final Map<ResourceLocation, String> SITES = Map.of(
        new ResourceLocation("sdbf:deep_realm_level_1"), "well",
        new ResourceLocation("sdbf:deep_realm_level_2"), "tide",
        new ResourceLocation("undergarden:undergarden"), "rain",
        new ResourceLocation("the_bumblezone:the_bumblezone"), "wax",
        new ResourceLocation("slashblade_sendims:saturn_ring"), "ring",
        new ResourceLocation("ad_astra:glacio"), "dock"
    );

    private ExpanseSites() {}

    static String site(ServerLevel level) {
        return SITES.get(level.dimension().location());
    }

    private static Atlas atlas(ServerLevel level) {
        String site = site(level);
        if (site == null) return null;
        synchronized (BY_LEVEL) {
            return BY_LEVEL.computeIfAbsent(level, key -> Atlas.forLevel(key, site)).orElse(null);
        }
    }

    /** On an accepted plot the shared draw falls through to its landmark. Outside real
     * building envelopes every draw and every fallback belongs to the original pool. */
    public static boolean reserved(ServerLevel level, StructureSet.StructureSelectionEntry entry, ChunkPos chunk) {
        Atlas atlas = atlas(level);
        if (atlas == null) return false;
        if (entry.structure().value() == atlas.mega)
            return atlas.find(level, chunk, true, 0);
        return atlas.find(level, chunk, false, 8);
    }

    public static boolean excluded(ServerLevel level, MegaStructure target, ChunkPos chunk) {
        Atlas atlas = atlas(level);
        return atlas == null || atlas.mega != target || atlas.find(level, chunk, true, 0);
    }

    public static void place(WorldGenLevel world, ChunkAccess chunk) {
        Atlas atlas = atlas(world.getLevel());
        if (atlas != null) atlas.decorate(world, chunk);
    }

    private static final class Atlas {
        final MegaStructure mega;
        final RandomSpreadStructurePlacement grid;
        final int step, stride, period, reach, jitter;
        final long seed;
        // The value is immutable geometry and IDs only. A resource reload obtains fresh
        // templates from the level; neither the cache nor its keys keep the level alive.
        final Cache<Long, Optional<ExpanseMap>> plans = CacheBuilder.newBuilder().maximumSize(48).build();

        Atlas(MegaStructure mega, RandomSpreadStructurePlacement grid, long seed) {
            this.mega = mega;
            this.grid = grid;
            this.seed = seed;
            step = grid.spacing();
            period = ExpansePlan.period(grid, mega.radius());
            stride = period * step;
            reach = (mega.radius() + 15) >> 4;
            jitter = 2 * step - grid.separation() - 1;
        }

        static Optional<Atlas> forLevel(ServerLevel level, String site) {
            if (!level.getServer().getWorldData().worldGenOptions().generateStructures()) return Optional.empty();
            var id = new ResourceLocation("sdbf", "mega/" + site);
            if (!(level.registryAccess().registryOrThrow(Registries.STRUCTURE).get(id) instanceof MegaStructure mega)
                    || mega.plan() == null) return Optional.empty();
            var state = level.getChunkSource().getGeneratorState();
            for (var holder : state.possibleStructureSets()) {
                if (!holder.is(mega.plan().source())) continue;
                var set = holder.value();
                if (set.placement() instanceof RandomSpreadStructurePlacement grid
                        && set.structures().stream().anyMatch(e -> e.structure().value() == mega))
                    return Optional.of(new Atlas(mega, grid, state.getLevelSeed()));
            }
            return Optional.empty();
        }

        private Optional<ExpanseMap> assemble(ServerLevel level, ChunkPos start) {
            var generator = level.getChunkSource().getGenerator();
            var state = level.getChunkSource().getGeneratorState();
            if (!grid.isStructureChunk(state, start.x, start.z)) return Optional.empty();
            // Never replace one of the three progression dungeons, even when our rooms
            // extend beyond the old central exclusion zone.
            if (mega.site().equals("well")) {
                var key = new ResourceLocation("sdbf", "deep_realm_1/dungeon");
                var dungeon = level.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).get(key);
                if (dungeon != null && dungeon.placement() instanceof ConcentricRingsStructurePlacement rings) {
                    var points = state.getRingPositionsFor(rings);
                    if (points != null) for (ChunkPos point : points)
                        if (Math.abs(point.x - start.x) <= reach + 8 && Math.abs(point.z - start.z) <= reach + 8)
                            return Optional.empty();
                }
            }
            var context = new Structure.GenerationContext(level.registryAccess(), generator, generator.getBiomeSource(),
                    state.randomState(), level.getStructureManager(), seed, start, level, mega.biomes()::contains);
            var stub = mega.findValidGenerationPoint(context).orElse(null);
            if (stub == null) return Optional.empty();
            var pieces = stub.getPiecesBuilder().build().pieces();
            for (var piece : pieces) {
                if (piece instanceof MegaPiece core && core.room().role().equals("entry")) {
                    return Optional.of(ExpanseMap.create(context, mega, stub.position(), core.room(), pieces));
                }
            }
            return Optional.empty();
        }

        private ExpanseMap map(ServerLevel level, ChunkPos start) {
            return plans.asMap().computeIfAbsent(start.toLong(), ignored -> assemble(level, start)).orElse(null);
        }

        private int low(int x, int margin) {
            return -Math.floorDiv(-x + reach + margin + jitter, stride);
        }

        private int high(int x, int margin) {
            return Math.floorDiv(x + reach + margin, stride);
        }

        boolean find(ServerLevel level, ChunkPos at, boolean own, int margin) {
            if (own) {
                var start = ExpansePlan.anchor(grid, seed, period, Math.floorDiv(at.x, stride), Math.floorDiv(at.z, stride));
                return !start.equals(at) || map(level, start) == null;
            }
            for (int i = low(at.x, margin); i <= high(at.x, margin); i++) {
                for (int j = low(at.z, margin); j <= high(at.z, margin); j++) {
                    var start = ExpansePlan.anchor(grid, seed, period, i, j);
                    if (Math.abs(start.x - at.x) > reach + margin || Math.abs(start.z - at.z) > reach + margin) continue;
                    var plot = map(level, start);
                    if (plot != null && plot.intersects(at, margin)) return true;
                }
            }
            return false;
        }

        void decorate(WorldGenLevel world, ChunkAccess chunk) {
            var at = chunk.getPos();
            for (int i = low(at.x, 0); i <= high(at.x, 0); i++) {
                for (int j = low(at.z, 0); j <= high(at.z, 0); j++) {
                    var start = ExpansePlan.anchor(grid, seed, period, i, j);
                    if (Math.abs(start.x - at.x) > reach || Math.abs(start.z - at.z) > reach) continue;
                    var plot = map(world.getLevel(), start);
                    if (plot != null) plot.decorate(world, chunk);
                }
            }
        }
    }
}
