package com.tonywww.slashblade_sendims.worldgen.mega;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure.GenerationContext;
import java.util.Arrays;
import java.util.List;

/** Resolve the shared deck once from noise. At FEATURES time only the current column is touched. */
final class ExpanseTerrain {
    private ExpanseTerrain() {}

    static int deck(GenerationContext c, BlockPos base, ExpansePlan plan, String site,
                    List<ExpansePlan.Cell> cells, Rotation rotation) {
        if (site.equals("ring")) {
            int min = 0, max = 0;
            for (var node : cells) {
                min = Math.min(min, node.height() - 3);
                max = Math.max(max, node.height() + 20);
            }
            // Belt centre Y=96. Leave the largest bridge (±14), its weathering and a gap
            // alone, even on the opposite side of the ring from the original core.
            int y = base.getY();
            if (y < 64) return Mth.clamp(plan.deck(), 4 - min - y, 75 - max - y);
            return Mth.clamp(plan.deck(), 118 - min - y, 187 - max - y);
        }
        if (!site.equals("dock")) return plan.deck();
        // One datum for the entire keel, never per-chunk offsets tearing a connected deck.
        int[] samples = new int[13];
        int n = 0;
        for (int k = 0; k < samples.length; k++) {
            var node = cells.get(k * (cells.size() - 1) / (samples.length - 1));
            var p = node.position(base, rotation);
            int y = c.chunkGenerator().getBaseHeight(p.getX(), p.getZ(),
                    Heightmap.Types.WORLD_SURFACE_WG, c.heightAccessor(), c.randomState());
            if (y >= 80) samples[n++] = y - p.getY() + 3;
        }
        if (n < 5) return plan.deck();
        Arrays.sort(samples, 0, n);
        return Mth.clamp(samples[n / 2], plan.deck() - 7, plan.deck() + 7);
    }

    /** The underside follows the actual hull and the ceiling follows the actual roofs.
     * Empty columns at a chamfer and rock above a closed vault are not rectangular cuts. */
    static int top(MegaRoom room, MegaBlocks blocks, int offset, int x, int z) {
        int last = blocks.last(offset);
        if (room.role().equals("passage") || last < 0) return last;
        if (blocks.first(offset) > 3) return last;
        int open = 9 + (int)(Mth.getSeed(x >> 2, 29, z >> 2) & 3);
        return Math.max(open, last);
    }

    // A common floor owns its full interior. On stairs only the sealed tube owns its voids. The open
    // wings carry sparse trusses, cables and eaves across natural terrain.
    static boolean openWing(MegaRoom room, MegaBlocks blocks, int u) {
        return room.role().equals("passage") && !room.sharedBay() && Math.abs(u - blocks.width / 2) > 4;
    }

    /** Match the rotated footprint used by paint(). Allow a little headroom on ledges
     * while walking, but never protect the original stone above/below against mining. */
    static boolean inside(ServerLevel level, MegaRoom room, BlockPos pos, boolean walking) {
        var blocks = ExpanseTemplates.get(level, room);
        int dx = pos.getX() - room.center().getX(), dz = pos.getZ() - room.center().getZ();
        var dir = room.facing();
        int x = dx * dir.getStepZ() - dz * dir.getStepX() + blocks.width / 2;
        int z = dx * dir.getStepX() + dz * dir.getStepZ() + blocks.depth / 2;
        if (x < 0 || x >= blocks.width || z < 0 || z >= blocks.depth) return false;
        int offset = blocks.index(x, z);
        int first = blocks.first(offset);
        int y = pos.getY() - room.box().minY();
        if (y < first || first >= blocks.height) return false;
        if (openWing(room, blocks, x))
            return y < blocks.height && blocks.cells[offset + y] != MegaBlocks.KEEP;
        int high = top(room, blocks, offset, pos.getX(), pos.getZ());
        if (walking) high = Math.max(high + 3, room.role().equals("passage") ? high : 14);
        return y <= high;
    }

    static void finishColumn(WorldGenLevel world, MegaRoom room, BlockPos.MutableBlockPos p,
                             int x, int z, int foot, int roof) {
        if (room.site().equals("ring") || room.role().equals("passage")) return;
        int u = Math.abs(x - room.center().getX()), v = Math.abs(z - room.center().getZ());
        int a = Math.abs(u - 13), b = Math.abs(v - 13);
        if (room.site().equals("dock") && foot <= room.center().getY()) {
            // Ground-contact ice only. Do not grow a solid cuboid across an open dock.
            int d = Math.min(20 - Math.max(u, v), 33 - u - v);
            int weather = (int)(Mth.getSeed(x >> 1, 19, z >> 1) & 3);
            if (d >= 0 && d <= 5) apron(world, p, x, z, foot, 1 + d + weather);
            if (a+b >= 2 && a+b <= 4 && a+b <= 3+(weather & 1))
                drift(world, p, x, z, foot, 4-a-b+(weather & 1));
            if (weather == 1 && d >= 0 && d < 7 && roof > room.center().getY() + 6
                    && world.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) == roof + 1
                    && world.getBlockState(p.set(x, roof + 1, z)).isAir() && world.getBlockState(p.setY(roof)).isFaceSturdy(world, p, Direction.UP)) {
                world.setBlock(p.setY(roof + 1), Blocks.SNOW.defaultBlockState(), 18);
            }
        }
        if (a + b > 1) {
            if (a + b <= 4 && (a == 0 || b == 0 || a + b == 2) && foot <= room.center().getY()
                    && (room.site().equals("tide") || room.site().equals("dock")))
                bracket(world, p, x, z, room.center().getY(), foot, a, b, room.site().equals("tide"));
            return;
        }
        boolean ceiling = room.site().equals("rain");
        int start = ceiling ? roof + 1 : foot - 1;
        boolean main = a + b == 0;
        Block stem = switch (room.site()) {
            case "tide" -> Blocks.DARK_OAK_LOG;
            case "wax" -> Blocks.BROWN_TERRACOTTA;
            case "rain" -> Blocks.POLISHED_BASALT;
            case "dock" -> Blocks.DEEPSLATE_TILES;
            default -> Blocks.DEEPSLATE_BRICKS;
        };
        if (tie(world, p, room.site(), x, z, start, ceiling ? 1 : -1, stem, main)) return;
        // A cave can open for more than the entire anchorage depth below the floor.
        // In that case take the load from the vault, never leave a pole ending mid-air.
        if (room.site().equals("well") || room.site().equals("wax"))
            tie(world, p, room.site(), x, z, roof + 1, 1, stem, main);
    }

    // A bracket grows down from a real deck column. No beam crosses into a
    // neighbouring chunk, and short piers die back at rock, water and snow.
    private static void bracket(WorldGenLevel world, BlockPos.MutableBlockPos p, int x, int z, int floor,
                                int foot, int a, int b, boolean timber) {
        int reach = a + b;
        boolean diagonal = a == 1 && b == 1;
        int toe = floor - (timber ? 8 : 9) + reach + (diagonal ? 1 : 0);
        Direction.Axis run = a == 0 ? Direction.Axis.Z : Direction.Axis.X;
        for (int y = foot - 1; y >= toe && y >= world.getMinBuildHeight(); y--) {
            if (!world.getBlockState(p.set(x, y, z)).isAir()) break;
            BlockState state;
            if (timber) {
                // Horizontal ties under the eaves, a stepped wooden corbel at
                // each arm and a darker saddle at the four corners of the pile.
                if (diagonal || y == toe) {
                    state = (reach == 2 && !diagonal ? Blocks.POLISHED_ANDESITE : Blocks.DARK_OAK_PLANKS)
                            .defaultBlockState();
                } else {
                    state = (y == floor - 3 ? Blocks.STRIPPED_DARK_OAK_LOG : Blocks.DARK_OAK_LOG)
                            .defaultBlockState().setValue(RotatedPillarBlock.AXIS, run);
                }
            } else {
                // Fold the grey deck edge over a dark steel knee. A single
                // recessed strip catches the light below the shipyard's hull.
                state = (y == toe ? Blocks.DEEPSLATE_TILES
                        : y == floor - 4 ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.POLISHED_DEEPSLATE)
                        .defaultBlockState();
            }
            world.setBlock(p, state, 18);
        }
    }

    static void pier(WorldGenLevel world, String site, int x, int z, int y, boolean truss, Block material) {
        if (site.equals("ring")) return;
        boolean up = site.equals("rain");
        int from = up ? y + (truss ? 8 : 7) : y - 2;
        tie(world, new BlockPos.MutableBlockPos(), site, x, z, from, up ? 1 : -1, material, true);
    }

    private static boolean bearing(BlockState s) {
        return s.blocksMotion() && !s.is(BlockTags.LEAVES) && !s.is(Blocks.POWDER_SNOW) && !s.hasBlockEntity();
    }

    private static boolean tie(WorldGenLevel world, BlockPos.MutableBlockPos p, String site, int x, int z,
                               int start, int dy, Block stem, boolean main) {
        int end = start;
        int min = site.equals("well") ? 151 : world.getMinBuildHeight() + 2;
        int max = site.equals("rain") ? 127 : world.getMaxBuildHeight() - 2;
        int depth = site.equals("tide") ? 168 : 128;
        for (int distance = 0; distance <= depth; distance++, end += dy) {
            if (end < min || end > max) return false;
            var s = world.getBlockState(p.set(x, end, z));
            if (s.hasBlockEntity()) return false;
            if (!bearing(s)) continue;
            boolean tide = site.equals("tide");
            int water = tide ? world.getSeaLevel() : 0;
            for (int j = 0; j < distance; j++) {
                int py = start + j * dy;
                boolean collar = j < 2 || distance - j <= 2 || j % 12 == 5;
                // Independent ribs remain continuous even if the centre pile lands on
                // higher terrain than its neighbours. Chains make the ceiling ties read
                // as suspension rather than square pillars hanging off the roof.
                var shaft = main ? stem : switch (site) {
                    case "rain", "well" -> Blocks.CHAIN;
                    case "dock" -> Blocks.POLISHED_BASALT;
                    case "tide" -> Blocks.STRIPPED_DARK_OAK_LOG;
                    case "wax" -> Blocks.ORANGE_TERRACOTTA;
                    default -> stem;
                };
                var material = !collar ? shaft : switch (site) {
                    case "tide" -> Blocks.STONE_BRICKS;
                    case "wax" -> Blocks.MUD_BRICKS;
                    case "rain" -> Blocks.DEEPSLATE_TILES;
                    default -> Blocks.POLISHED_DEEPSLATE;
                };
                if (tide && py < water && (collar || py >= water - 2)) {
                    int age = (int)Mth.getSeed(x,py,z) & 3;
                    material = age == 0 ? Blocks.CRACKED_STONE_BRICKS :
                            age == 1 ? Blocks.STONE_BRICKS : Blocks.MOSSY_STONE_BRICKS;
                }
                world.setBlock(p.setY(py), material.defaultBlockState(), 18);
            }
            return true;
        }
        return false;
    }

    // Wind-blown snow around the feet of the tall gantries, not around the whole
    // footprint. Stop at the first surface and never cross a crevasse or machinery.
    private static void drift(WorldGenLevel world, BlockPos.MutableBlockPos p,
                              int x, int z, int first, int layers) {
        int low = Math.max(world.getMinBuildHeight() + 2, first - 44);
        for (int y = first - 1; y >= low; y--) {
            var s = world.getBlockState(p.set(x,y,z));
            if (s.isAir() || s.is(Blocks.SNOW)) continue;
            if (first - y < 6 || s.hasBlockEntity() || !s.getFluidState().isEmpty()) return;
            if (!s.is(BlockTags.ICE) && !s.is(Blocks.SNOW_BLOCK)
                    && !s.is(Blocks.POWDER_SNOW) && !BuiltInRegistries.BLOCK.getKey(s.getBlock())
                    .getNamespace().equals("ad_astra")) return;
            for (int j = 1; j <= layers; j++) {
                Block b = j == layers ? Blocks.SNOW_BLOCK : Blocks.PACKED_ICE;
                world.setBlock(p.setY(y + j), b.defaultBlockState(), 18);
            }
            return;
        }
    }

    private static void apron(WorldGenLevel world, BlockPos.MutableBlockPos p, int x, int z, int first, int depth) {
        for (int i = 1; i <= depth + 1; i++) {
            BlockState s = world.getBlockState(p.set(x, first - i, z));
            if (s.hasBlockEntity()) return;
            if (!bearing(s)) continue;
            for (int k = i - 1; k >= 1; k--)
                world.setBlock(p.setY(first - k), (k == 1 ? Blocks.SNOW_BLOCK : Blocks.PACKED_ICE).defaultBlockState(), 18);
            return;
        }
    }
}
