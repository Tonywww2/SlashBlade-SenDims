package com.tonywww.slashblade_sendims.worldgen.mega;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.tonywww.slashblade_sendims.worldgen.WorldTreeSeaChunkGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.Structure.GenerationContext;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

import java.util.*;

/** Precompiled door graphs. Rooms, furniture, grades and compass bearings are chosen per start. */
record ExpansePlan(int centralRadius, int deck, ResourceLocation source, List<String> pools,
                   List<Integer> aligned, List<List<Cell>> layouts) {
    static final String[] ROLES = {"hub","hall","cache","skirmish","crossfire","hold","ambush","elite","vault"};
    private static final Codec<List<Cell>> GRAPH = Codec.STRING.xmap(ExpansePlan::parse, ExpansePlan::pack);
    static final Codec<ExpansePlan> CODEC = RecordCodecBuilder.create(i -> i.group(
        Codec.intRange(64,128).fieldOf("central_radius").forGetter(ExpansePlan::centralRadius),
        Codec.intRange(0,48).fieldOf("deck").forGetter(ExpansePlan::deck),
        ResourceLocation.CODEC.fieldOf("source").forGetter(ExpansePlan::source),
        Codec.STRING.listOf().fieldOf("pools").forGetter(ExpansePlan::pools),
        Codec.INT.listOf().fieldOf("aligned").forGetter(ExpansePlan::aligned),
        GRAPH.listOf().fieldOf("layouts").forGetter(ExpansePlan::layouts)
    ).apply(i,ExpansePlan::new));

    record Cell(int x, int z, int height, int zone, int mode, int pool, int ports, int guide) {
        BlockPos position(BlockPos origin, Rotation rot) {
            return origin.offset(new BlockPos(x * 48, height, z * 48).rotate(rot));
        }
    }

    ExpansePlan {
        if (layouts.isEmpty() || pools.isEmpty()) throw new IllegalArgumentException("Empty district");
        for (var layout : layouts) for (var cell : layout) {
            if (cell.pool < 0 || cell.pool >= pools.size() || cell.mode < 0 || cell.mode >= ROLES.length
                    || cell.zone < 1 || cell.zone > 9 || (cell.guide & ~cell.ports) != 0)
                throw new IllegalArgumentException("Invalid district socket " + cell);
        }
    }

    private static List<Cell> parse(String code) {
        List<Cell> cells = new ArrayList<>();
        for (String row : code.split(";")) {
            String[] c = row.split(",");
            if (c.length != 8) throw new IllegalArgumentException("Malformed district graph");
            cells.add(new Cell(Integer.parseInt(c[0]), Integer.parseInt(c[1]), Integer.parseInt(c[2]),
                    Integer.parseInt(c[3]), Integer.parseInt(c[4]), Integer.parseInt(c[5]),
                    Integer.parseInt(c[6]), Integer.parseInt(c[7])));
        }
        return List.copyOf(cells);
    }

    private static String pack(List<Cell> cells) {
        StringJoiner result = new StringJoiner(";");
        for (Cell c : cells) result.add(c.x+","+c.z+","+c.height+","+c.zone+","+c.mode+","+c.pool+","+c.ports+","+c.guide);
        return result.toString();
    }

    // Reserve one of four cells inside a larger square of the original shared placement grid.
    // Even with opposite jitter at both ends, two adjacent plots cannot share a single tile.
    static int period(RandomSpreadStructurePlacement grid, int radius) {
        int step = grid.spacing();
        int gap = 2 * ((radius + 15) >> 4) + 4;
        return 2 + Math.max(0, Math.floorDiv(gap - grid.separation() + step - 1, step));
    }

    static ChunkPos anchor(RandomSpreadStructurePlacement grid, long seed, int period, int i, int j) {
        long bits = net.minecraft.util.Mth.getSeed(i, grid.spacing(), j) ^ seed;
        int cellX = i * period + (int)(bits & 1);
        int cellZ = j * period + (int)((bits >>> 1) & 1);
        return grid.getPotentialStructureChunk(seed, cellX * grid.spacing(), cellZ * grid.spacing());
    }

    boolean eligible(GenerationContext c, int radius) {
        var set = c.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE_SET).get(source);
        if (set == null || !(set.placement() instanceof RandomSpreadStructurePlacement grid)) return false;
        int period = period(grid, radius);
        ChunkPos p = c.chunkPos();
        return anchor(grid, c.seed(), period, Math.floorDiv(p.x, grid.spacing() * period),
                Math.floorDiv(p.z, grid.spacing() * period)).equals(p);
    }

    static Rotation turn(Direction d) { return Rotation.values()[d.get2DDataValue()]; }

    // The vanilla placement check and the spatial index share one generation
    // context. Reuse its successful fit without keeping the world or its chunks
    // alive. A rejected central draw can retry with a different porch on the
    // very same context. Its XZ coordinates and heading must still match.
    private record Fitted(ExpansePlan plan, BlockPos base, int x, int z, Direction facing, List<Cell> cells) {}
    private static final Cache<GenerationContext, Fitted> COURTS =
            CacheBuilder.newBuilder().weakKeys().maximumSize(8).build();

    // Every admission query and every distant tile takes the same decision. Nothing here
    // depends on generated surfaces, neighbouring chunks or the order of exploration.
    List<Cell> choose(GenerationContext c, BlockPos base, MegaRoom entry, int radius) {
        var random = new SplittableRandom(c.seed() ^ base.asLong() ^ 0x64823A1C3CDAF57BL);
        int first = random.nextInt(layouts.size());
        if (!(c.chunkGenerator() instanceof WorldTreeSeaChunkGenerator sea)) return layouts.get(first);
        var previous = COURTS.getIfPresent(c);
        int x = entry.center().getX(), z = entry.center().getZ();
        if (previous != null && previous.plan == this && previous.base.equals(base)
                && previous.x == x && previous.z == z && previous.facing == entry.facing()) return previous.cells;
        var cells = ExpanseLagoon.fit(sea.field(), base, entry, layouts, first, radius);
        if (!cells.isEmpty()) COURTS.put(c, new Fitted(this, base, x, z, entry.facing(), cells));
        return cells;
    }
}
