package com.tonywww.slashblade_sendims.worldgen.mega;

import com.tonywww.slashblade_sendims.worldgen.SaturnRingChunkGenerator;
import com.tonywww.slashblade_sendims.worldgen.WorldTreeField;
import com.tonywww.slashblade_sendims.worldgen.WorldTreeSeaChunkGenerator;
import com.tonywww.slashblade_sendims.worldgen.relics.RelicStructure;
import com.tonywww.slashblade_sendims.worldgen.mega.airport.MoonAirport;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.Structure.GenerationContext;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** One layout and rotation. Only the source generator is consulted, even at the far end of a wing. */
public final class MegaSiting {
    private static final int FAIL = Integer.MIN_VALUE;
    private static final ResourceLocation FROST = ResourceLocation.parse("yungscavebiomes:frosted_caves");
    private static final ResourceLocation DELTA = ResourceLocation.parse("regions_unexplored:ancient_delta");
    private static final int[][] KEEL = {{0,0},{-48,0},{48,0},{-96,0},{96,0}};
    private static final int[][] WELL_WALL = {{-48,0},{48,0},{0,-48},{0,48}};
    private static final int[][] RIBS = {{-60,0},{60,0},{-30,-52},{30,-52},{-30,52},{30,52}};
    private static final int[][] CORNERS = {{-16,-16},{16,-16},{-16,16},{16,16}};
    private static final int[][] TIES = {{-30,-24},{30,-24},{-30,24},{30,24}};
    // X, Z, lowest and highest local Y. Only the crowns of the two arches span the full height.
    private static final int[][] RING = {
        {0,0,-14,80},{-6,0,-13,79},{6,0,-13,79},{0,-6,-13,79},{0,6,-13,79},
        {-115,0,-1,62},{115,0,-1,62},{0,-79,-1,62},{0,79,-1,62},
        {-60,0,-9,75},{60,0,-9,75},{0,-45,-9,75},{0,45,-9,75}
    };

    private final GenerationContext c;
    private final Rotation rot;
    private final BlockPos origin;
    private final MegaRoom entrance;
    private final BlockPos outside;
    private final Map<Long, NoiseColumn> columns = new HashMap<>();
    private final int sea, bottom, top, low, high, minY, maxY;

    public static int locate(GenerationContext c, String site, Rotation rot, List<MegaRoom> rooms) {
        int min = site.equals("ring") ? -14 : -1;
        int max = switch (site) {
            case "ring" -> 80;
            case "rain" -> 47;
            case "well" -> 57;
            case "port" -> 49;
            case "tide" -> 69;
            case "wax" -> 59;
            case "dock" -> 70;
            default -> 0;
        };
        MegaRoom entry = null;
        for (MegaRoom room : rooms) {
            min = Math.min(min, room.box().minY());
            max = Math.max(max, room.box().maxY());
            if (room.role().equals("entry")) entry = room;
        }
        if (entry == null) return FAIL;
        MegaSiting s = new MegaSiting(c, rot, entry, min, max);
        int limit = Level.MAX_LEVEL_SIZE - 128;
        if (s.low > s.high || Math.abs((long)s.origin.getX()) >= limit || Math.abs((long)s.origin.getZ()) >= limit) return FAIL;
        int y = switch (site) {
            case "port" -> MoonAirport.DECK-16;
            case "dock" -> s.terrace(rooms);
            case "well" -> RelicStructure.isDeepOne(c) ? s.cavern(false, rooms) : FAIL;
            case "wax" -> s.cavern(true, rooms);
            case "rain" -> s.suspended(rooms);
            case "tide" -> s.lagoon(rooms);
            case "ring" -> s.orbit(rooms);
            default -> FAIL;
        };
        if (y == FAIL || y < s.low || y > s.high) return FAIL;
        for (NoiseColumn col : s.columns.values()) {
            for (int h = y + min; h <= y + max; h++) {
                var state = col.getBlock(h);
                if (state.is(Blocks.BEDROCK) || !state.getFluidState().isEmpty()) return FAIL;
            }
        }
        return y;
    }

    private MegaSiting(GenerationContext c, Rotation rot, MegaRoom entry, int min, int max) {
        this.c = c;
        this.rot = rot;
        entrance = entry;
        minY = min;
        maxY = max;
        origin = new BlockPos(c.chunkPos().getMiddleBlockX(), 0, c.chunkPos().getMiddleBlockZ());
        // The 7-block porch ends at radius 18 from the entry room. Its centre may be cleared later.
        outside = entry.entry().relative(entry.facing(), 3);
        var gen = c.chunkGenerator();
        sea = gen.getSeaLevel();
        bottom = Math.max(c.heightAccessor().getMinBuildHeight(), gen.getMinY());
        top = Math.min(c.heightAccessor().getMaxBuildHeight(), gen.getMinY() + gen.getGenDepth()) - 1;
        // MegaStructure reserves the outermost layer. Noise columns also predate bedrock gradients.
        int margin = gen instanceof SaturnRingChunkGenerator ? 1 : 6;
        low = bottom + margin - min;
        high = top - margin - max;
    }

    private NoiseColumn column(BlockPos p) {
        return columns.computeIfAbsent(ChunkPos.asLong(p.getX(), p.getZ()), ignored ->
            c.chunkGenerator().getBaseColumn(p.getX(), p.getZ(), c.heightAccessor(), c.randomState()));
    }

    private BlockPos local(int x, int z) {
        return origin.offset(new BlockPos(x, 0, z).rotate(rot));
    }

    private static boolean rock(NoiseColumn col, int y) {
        var b = col.getBlock(y);
        return !b.isAir() && !b.canBeReplaced() && !b.is(Blocks.BEDROCK) && b.getFluidState().isEmpty();
    }

    private static boolean clear(NoiseColumn col, int from, int to) {
        for (int y = from; y <= to; y++) if (!col.getBlock(y).isAir()) return false;
        return true;
    }

    private static boolean footing(NoiseColumn col, int start, int stop) {
        for (int y = start; y > stop; y--) if (rock(col, y) && rock(col, y - 1)) return true;
        return false;
    }

    private int surface(NoiseColumn col, int thickness) {
        for (int y = top; y >= sea - 1 && y - thickness >= bottom + 5; y--) {
            if (col.getBlock(y).isAir()) continue;
            for (int h = y; h > y - thickness; h--) if (!rock(col, h)) return FAIL;
            return y;
        }
        return FAIL;
    }

    // Intersect the grading limits with a one-step approach. The underground deck is 16 lower.
    private int terrace(List<MegaRoom> rooms) {
        int approach = surface(column(outside), 2);
        if (approach < 87) return FAIL;
        int lo = Math.max(low + 16, approach - 1), hi = Math.min(high + 16, approach + 1);
        for (MegaRoom room:rooms) if (room.role().equals("entry") || room.role().equals("gate")) {
            // Both portals face the outside. The final porch block is at distance 18.
            for(int i=19;i<=21;i++){
                int landing=surface(column(room.center().relative(room.facing(),i)),2);
                if(landing<87)return FAIL;
                lo=Math.max(lo,landing-1);hi=Math.min(hi,landing+1);
                if(lo>hi)return FAIL;
            }
        }
        for (int[] p : KEEL) {
            NoiseColumn a = column(local(p[0], p[1]));
            int ground = surface(a,21);
            // Glacio's surface rule starts above 87. Base columns still contain glacio_stone.
            if (ground < 87) return FAIL;
            lo = Math.max(lo, ground - 6);
            hi = Math.min(hi, ground + 7);
            if (lo > hi) return FAIL;
            int foot = ground - 20;
            while (foot > lo - 16 + minY - 2 && rock(a, foot - 1)) foot--;
            lo = Math.max(lo, foot - minY + 18);
            if (lo > hi) return FAIL;
        }
        for (Wing wing : extremes(rooms)) {
            int g = surface(column(wing.post()),12);
            if (g == FAIL) return FAIL;
            lo = Math.max(lo, g - 6);
            hi = Math.min(hi, g+9);
            if (lo > hi) return FAIL;
        }
        return Math.max(lo, Math.min(hi, approach)) - 16;
    }

    private record Wing(MegaRoom room, BlockPos post) {}

    private Wing[] extremes(List<MegaRoom> rooms) {
        MegaRoom[] edge = {entrance, entrance, entrance, entrance};
        for (MegaRoom r : rooms) {
            if (r.box().getXSpan() < 23 || r.box().getZSpan() < 23 || r.role().equals("scenery")) continue;
            if (r.box().minX() < edge[0].box().minX()) edge[0] = r;
            if (r.box().maxX() > edge[1].box().maxX()) edge[1] = r;
            if (r.box().minZ() < edge[2].box().minZ()) edge[2] = r;
            if (r.box().maxZ() > edge[3].box().maxZ()) edge[3] = r;
        }
        // One different MegaPiece corner per side, even when a single bay is outermost on two sides.
        Wing[] wings = new Wing[4];
        for (int i = 0; i < 4; i++) {
            MegaRoom room = edge[i];
            int r = room.role().equals("arena") ? 20 : 9;
            wings[i] = new Wing(room, room.center().offset(i == 0 || i == 3 ? -r : r, 0, i % 2 == 0 ? -r : r));
        }
        return wings;
    }

    private static int opening(NoiseColumn col, int from, int to) {
        int run = 0, longest = 0;
        for (int y = from; y <= to; y++) {
            run = col.getBlock(y).isAir() ? run + 1 : 0;
            longest = Math.max(longest, run);
        }
        return longest;
    }

    private boolean safeMine(BlockPos p, int y) {
        var biome = c.biomeSource().getNoiseBiome(QuartPos.fromBlock(p.getX()), QuartPos.fromBlock(y),
            QuartPos.fromBlock(p.getZ()), c.randomState().sampler());
        // Ice and delta pools can arrive after the density pass.
        return !biome.is(FROST) && !biome.is(DELTA) && c.validBiome().test(biome);
    }

    private static boolean ledge(NoiseColumn col, int floor) {
        return rock(col, floor) && clear(col, floor + 1, floor + 3);
    }

    private static int step(NoiseColumn col, int floor) {
        if (ledge(col, floor)) return floor;
        if (ledge(col, floor - 1)) return floor - 1;
        return ledge(col, floor + 1) ? floor + 1 : FAIL;
    }

    // Find the natural walk-in first. The well entrance is on the upper deck, the hive's at the bottom.
    private int cavern(boolean hive, List<MegaRoom> rooms) {
        int from = Math.max(low, hive ? sea - minY : 151 - Math.min(minY, -10));
        int to = Math.min(high, (hive ? 230 : 319) - maxY);
        int offset = entrance.entry().getY() - 1;
        NoiseColumn lip = column(outside);
        Wing[] wings = extremes(rooms);
        int best = FAIL, score = FAIL;
        for (int y = from; y <= to; y++) {
            int floor = y + offset;
            int edge = step(lip, floor);
            if (edge == FAIL) continue;
            int path = edge;
            for (int d = 1; d <= 3 && path != FAIL; d++) {
                path = step(column(outside.relative(entrance.facing(), d)), path);
            }
            if (path == FAIL) continue;
            if (!hive && (!safeMine(outside, floor + 1) || !safeMine(origin, y + 2))) continue;

            int gap = opening(column(origin), y + (hive ? 16 : 1), y + (hive ? 46 : 38));
            if (hive && gap < 16) continue;
            int feet = 0, voids = 0;
            for (int[] p : CORNERS) {
                NoiseColumn a = column(local(p[0], p[1]));
                if (footing(a, y - 2, hive ? Math.max(sea, y - 18) : y - 10)) feet++;
                int air = opening(a, y + (hive ? 16 : 1), y + (hive ? 46 : 38));
                if (air >= (hive ? 12 : 5)) voids++;
                if (!hive) gap = Math.max(gap, air);
            }
            if (hive ? voids < 2 : feet < 2 || gap < 5) continue;

            int mid = 0, upper = 0, sides = 0;
            for (int[] p : hive ? RIBS : WELL_WALL) {
                NoiseColumn a = column(local(p[0], p[1]));
                boolean first = footing(a, y + 20, y + 14), second = footing(a, y + 36, y + 30);
                if (first) mid++;
                if (second) upper++;
                if (first || second) sides++;
            }
            if (hive ? feet + sides < 2 : mid < 1 || upper < 1 || sides < 2) continue;
            int rank = Math.min(gap, 20) + 3 * feet + mid + upper + voids - 2 * Math.abs(edge - floor);
            if (rank <= score) continue;
            if (!hive) {
                boolean unsafe = false;
                for (Wing wing : wings) {
                    if (!safeMine(wing.post(), y + wing.post().getY() + 2)) {
                        unsafe = true;
                        break;
                    }
                }
                if (unsafe) continue;
            }
            score = rank;
            best = y;
        }
        return best;
    }

    // Y=128 is the start of the wasteland band. Stop at the first lip and require real roof thickness.
    private static boolean tie(NoiseColumn col, int roof, int reach) {
        for (int y = roof + 1; y <= Math.min(125, roof + reach); y++) {
            if (!col.getBlock(y).isAir()) return rock(col, y) && rock(col, y + 1) && rock(col, y + 2);
        }
        return false;
    }

    private int suspended(List<MegaRoom> rooms) {
        int from = Math.max(low, sea + 6 - minY);
        int to = Math.min(high, 124 - maxY);
        NoiseColumn mouth = column(outside);
        Wing[] wings = extremes(rooms);
        for (int y = to; y >= from; y--) {
            int roof = y + maxY;
            if (!clear(mouth, y - 5, y + 5)) continue;
            NoiseColumn hub = column(origin);
            if (!clear(hub, y + minY - 5, roof) || !tie(hub, roof, 32)) continue;
            int tied = 0;
            for (int[] p : TIES) {
                NoiseColumn a = column(local(p[0], p[1]));
                if (clear(a, y + minY - 4, roof) && tie(a, roof, 32)) tied++;
            }
            if (tied < 3) continue;
            int open = 0;
            for (Wing wing : wings) {
                NoiseColumn a = column(wing.post());
                var box = wing.room().box();
                int cap = y + box.maxY();
                if (clear(a, y + box.minY() - 4, cap) && tie(a, cap, 80)) open++;
            }
            if (open >= 3) return y;
        }
        return FAIL;
    }

    private boolean channel(WorldTreeField field, BlockPos p) {
        var a = field.column(p.getX(), p.getZ());
        if (a.kind(sea - 2) != WorldTreeField.Kind.WATER || a.kind(sea - 1) != WorldTreeField.Kind.WATER) return false;
        for (int y = sea; y <= sea + 3; y++) if (a.kind(y) != WorldTreeField.Kind.AIR) return false;
        return true;
    }

    private int lagoon(List<MegaRoom> rooms) {
        if (!(c.chunkGenerator() instanceof WorldTreeSeaChunkGenerator gen)) return FAIL;
        // Direct generator columns distinguish the reef floor and roots from the high canopy.
        var field = gen.field();
        var forward = entrance.facing();
        var across = forward.getClockWise();
        if (!channel(field, outside) || !channel(field, outside.relative(forward, 3)) || !channel(field, outside.relative(forward, 6))
            || !channel(field, outside.relative(across, -2)) || !channel(field, outside.relative(across, 2))) return FAIL;
        // Include hollow trunks: a sample inside the hollow would see air.
        for (var tree : field.nearby(origin.getX(), origin.getZ())) {
            double radius = tree.radius * 1.8 + 12;
            double distance = Math.hypot(tree.x - origin.getX(), tree.z - origin.getZ());
            if (distance > 96 + radius) continue;
            if (distance <= 24 + radius) return FAIL;
            for (MegaRoom r : rooms) {
                var box = r.box();
                double dx = Math.max(0, Math.max(box.minX() - tree.x, tree.x - box.maxX()));
                double dz = Math.max(0, Math.max(box.minZ() - tree.z, tree.z - box.maxZ()));
                if (dx * dx + dz * dz <= radius * radius) return FAIL;
            }
        }
        int shallow = 0;
        for (int[] p : CORNERS) {
            var q = local(p[0], p[1]);
            var a = field.column(q.getX(), q.getZ());
            // A stilted cloister can straddle the steep outer edge of the reef.
            // Keep a genuine landfall on one side and take the long piles down to the bed.
            if (a.floor < bottom + 2 || a.floor > sea + 5) return FAIL;
            if (a.floor >= sea - 11) shallow++;
            for (int y = sea + 6; y <= sea + maxY; y += 4) if (a.woodAt(y)) return FAIL;
        }
        for (Wing wing : extremes(rooms)) {
            var p = wing.post();
            var a = field.column(p.getX(), p.getZ());
            if (a.floor < bottom + 2 || a.floor > sea + p.getY() + 5) return FAIL;
            if (a.floor >= sea - 11) shallow++;
        }
        return shallow >= 1 ? sea : FAIL;
    }

    private int orbit(List<MegaRoom> rooms) {
        if (!(c.chunkGenerator() instanceof SaturnRingChunkGenerator)) return FAIL;
        Wing[] wings = extremes(rooms);
        int below = orbitSpace(false, wings), above = orbitSpace(true, wings);
        if (Math.max(below, above) < 0) return FAIL;
        // Share spare clearance between the belt and the world boundary. Prefer the underside
        // on ties because spikes and floating fragments are added above the rock after this pass.
        return below >= above ? low + below / 2 : high - above / 2;
    }

    private int orbitSpace(boolean above, Wing[] wings) {
        int slack = Math.min(8, high - low);
        for (int[] p : RING) {
            slack = clearance(column(local(p[0], p[1])), above, p[2], p[3], slack);
            if (slack < 0) return -1;
        }
        for (Wing wing : wings) {
            var b = wing.room().box();
            slack = clearance(column(wing.post()), above, b.minY(), b.maxY(), slack);
            if (slack < 0) return -1;
        }
        int feet = entrance.entry().getY();
        return clearance(column(outside), above, feet - 2, feet + 5, slack);
    }

    private int clearance(NoiseColumn col, boolean above, int min, int max, int slack) {
        int base = above ? high : low;
        if (!clear(col, base + min, base + max)) return -1;
        for (int i = 1; i <= slack; i++) {
            if (!col.getBlock(above ? base + min - i : base + max + i).isAir()) return i - 1;
        }
        return slack;
    }
}
