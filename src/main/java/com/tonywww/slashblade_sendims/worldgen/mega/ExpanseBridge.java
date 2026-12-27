package com.tonywww.slashblade_sendims.worldgen.mega;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.ArrayList;
import java.util.List;

/** A public walk between the original porch and the north-facing district gate.
 * The first and last landings are level. Grades are continuous across chunk borders. */
final class ExpanseBridge {
    private static final int TURN = 148;
    private ExpanseBridge() {}

    static List<Span> connect(BlockPos base, MegaRoom entry, BlockPos hub) {
        var d = entry.facing();
        int dx = entry.center().getX() - base.getX(), dz = entry.center().getZ() - base.getZ();
        int side = dx * d.getStepZ() - dz * d.getStepX();
        int first = dx * d.getStepX() + dz * d.getStepZ() + 19;
        int y = entry.center().getY(), target = hub.getY();
        if (Math.abs(side) < 9 || first >= TURN - 10 || Math.abs(target - y) > TURN - first - 10)
            throw new IllegalStateException("Infeasible district approach: " + entry.site());
        var spans = new ArrayList<Span>();
        var path = new Path(base, d, side, first, y, target);
        // Never give a cliff-sized bounding box to the entry protection system.
        for (int z = first; z < TURN - 4; z += 8)
            spans.add(new Span(path, side - 4, z, side + 4, Math.min(z + 7, TURN - 5), 0));
        spans.add(new Span(path, Math.min(0, side) - 4, TURN - 4, Math.max(0, side) + 4, TURN + 4, 1));
        spans.add(new Span(path, -4, TURN + 5, 4, 164, 2));
        spans.add(new Span(path, -4, 165, 4, 171, 3));
        return spans;
    }

    // The walk is shared, but the load-bearing frame, window reveals and the
    // roof silhouette belong to the site. All parts are full, rotation-free blocks.
    private enum Arcade {
        MINE(Blocks.DEEPSLATE_BRICKS, Blocks.POLISHED_DEEPSLATE, Blocks.ORANGE_TERRACOTTA,
                Blocks.CYAN_STAINED_GLASS, Blocks.OCHRE_FROGLIGHT, Blocks.POLISHED_ANDESITE,
                Blocks.ORANGE_TERRACOTTA, Blocks.POLISHED_BASALT),
        TEMPLE(Blocks.DARK_OAK_LOG, Blocks.DEEPSLATE_TILES, Blocks.CYAN_TERRACOTTA,
                Blocks.WHITE_STAINED_GLASS, Blocks.SEA_LANTERN, Blocks.STONE_BRICKS,
                Blocks.RED_TERRACOTTA, Blocks.DARK_OAK_PLANKS),
        CLINIC(Blocks.POLISHED_BASALT, Blocks.LIGHT_GRAY_CONCRETE, Blocks.YELLOW_TERRACOTTA,
                Blocks.CYAN_STAINED_GLASS, Blocks.SEA_LANTERN, Blocks.POLISHED_DEEPSLATE,
                Blocks.CYAN_CONCRETE, Blocks.SMOOTH_STONE),
        HIVE(Blocks.BROWN_TERRACOTTA, Blocks.SMOOTH_SANDSTONE, Blocks.ORANGE_TERRACOTTA,
                Blocks.YELLOW_STAINED_GLASS, Blocks.SHROOMLIGHT, Blocks.MUD_BRICKS,
                Blocks.YELLOW_TERRACOTTA, Blocks.CUT_SANDSTONE),
        STATION(Blocks.POLISHED_DEEPSLATE, Blocks.WHITE_CONCRETE, Blocks.CYAN_TERRACOTTA,
                Blocks.LIGHT_BLUE_STAINED_GLASS, Blocks.SEA_LANTERN, Blocks.SMOOTH_STONE,
                Blocks.YELLOW_CONCRETE, Blocks.LIGHT_GRAY_CONCRETE),
        SHIPYARD(Blocks.DEEPSLATE_TILES, Blocks.LIGHT_GRAY_CONCRETE, Blocks.RED_TERRACOTTA,
                Blocks.LIGHT_BLUE_STAINED_GLASS, Blocks.PEARLESCENT_FROGLIGHT, Blocks.SMOOTH_STONE,
                Blocks.CYAN_TERRACOTTA, Blocks.WHITE_CONCRETE);

        final Block frame, skin, accent, glass, light, pavement, band, sill;

        Arcade(Block frame, Block skin, Block accent, Block glass, Block light, Block pavement,
               Block band, Block sill) {
            this.frame = frame;
            this.skin = skin;
            this.accent = accent;
            this.glass = glass;
            this.light = light;
            this.pavement = pavement;
            this.band = band;
            this.sill = sill;
        }

        static Arcade of(String site) {
            return switch (site) {
                case "well" -> MINE;
                case "tide" -> TEMPLE;
                case "rain" -> CLINIC;
                case "wax" -> HIVE;
                case "ring" -> STATION;
                case "dock" -> SHIPYARD;
                default -> throw new IllegalArgumentException("Unknown district approach " + site);
            };
        }

        // n is distance to the closest transverse frame in an eight-block bay.
        Block window(int y, int n) {
            if (n == 0) return y == 4 ? light : frame;
            return switch (this) {
                case MINE -> y == 1 ? skin : y == n + 1 ? frame : y == 5 ? accent : glass;
                case TEMPLE -> y == 1 || y == 5 || n == 2 ? frame : y == 4 && n == 1 ? accent : glass;
                case CLINIC -> y == 1 || y == 5 ? skin : y == 2 && n < 3 ? accent : glass;
                case HIVE -> y == 1 || y == 5 ? accent : Math.abs(y - 3) + Math.abs(n - 2) <= 1 ? glass : skin;
                case STATION -> y == 1 || y == 5 ? skin : n == 4 ? frame : glass;
                case SHIPYARD -> y == 1 ? frame : y == 2 ? accent : y == 5 || n == 4 ? skin : glass;
            };
        }

        // The first roof course is continuous, including over the two elbow
        // landings. Above it, null leaves rock, tree canopy and snow untouched.
        Block roof(int w, int y, int n) {
            if (y == 6) {
                if (n == 0) return w == 0 ? light : frame;
                if (w == 4) return frame;
                if (this == TEMPLE) return w == 3 ? accent : skin;
                if (this == HIVE) return w + Math.abs(n - 2) <= 2 ? glass : skin;
                return w <= 1 ? glass : skin;
            }
            if (w == 4) return y == 7 && n == 0 ? frame : null;
            return switch (this) {
                // Twin hoist rails and a high tie over each pair of lamp posts.
                case MINE -> y == 7 && (w == 2 || n == 0) ? frame
                        : y == 8 && w == 2 ? accent : null;
                // Sloping eaves rise to a dark ridge, lifted over each bent.
                case TEMPLE -> y + w <= 9 ? (w == 0 && y == 9 ? accent : skin)
                        : n == 0 && y + w == 10 ? skin : null;
                // Two feeding ducts above the inspection glazing.
                case CLINIC -> y == 7 && w >= 2 ? (n == 1 ? accent : frame)
                        : y == 8 && w == 2 ? skin : null;
                // Honeycomb lenses taper into narrow waists on the transverse seams.
                case HIVE -> y == 7 && w + Math.abs(n - 2) <= 4 ? (w == 3 ? accent : glass)
                        : y == 8 && w + Math.abs(n - 2) <= 2 ? skin : null;
                // Pale pressure collars and the pair of dark external longerons.
                case STATION -> y == 7 && (w == 3 || n <= 1) ? (n == 0 ? skin : frame)
                        : y == 8 && n == 0 && w <= 2 ? skin : null;
                // Glazed deckhouse with a raised, striped centreline.
                case SHIPYARD -> y == 7 && w <= 2 ? (w == 2 ? skin : glass)
                        : y == 8 && w <= 1 ? (w == 0 ? accent : skin) : null;
            };
        }
    }

    record Path(BlockPos origin, Direction facing, int side, int first, int startY, int endY) {
        int floor(int z) {
            if (z < first + 5) return startY;
            if (z >= TURN - 5) return endY;
            return startY + Math.round((float)(z - first - 5) * (endY - startY) / (TURN - first - 10));
        }
        BlockPos point(int x, int y, int z) {
            return origin.offset(x * facing.getStepZ() + z * facing.getStepX(), 0,
                    z * facing.getStepZ() - x * facing.getStepX()).atY(y);
        }
    }

    // A single section is used for placement, later snow/wax repair and protection.
    // Width follows the bent centreline; radius is reserved for corner detailing.
    private record Bay(int floor, int width, int along, int rib, int bend, int radius,
                       boolean wall, boolean open, boolean bearing, boolean threshold) {
        Block material(Arcade a, int y) {
            if (y < 0) return a.frame;
            if (y == 0) {
                if (width == 0 && (along & 3) == 0) return a.light;
                if (width == 2) return threshold ? a.band : a.accent;
                return a.pavement;
            }
            if (open) return y <= 6 ? Blocks.AIR : null;
            if (y <= 5) {
                if (!wall) return Blocks.AIR;
                if (bend == 1) {
                    // One wide, low observation window on each outer face of the first turn.
                    if (rib == 0 || y == 1) return a.frame;
                    return y == 5 ? a.skin : a.glass;
                }
                if (bend == 2 || threshold) {
                    if (rib == 0) return y == 4 ? a.light : a.frame;
                    if (y == 1) return a.sill;
                    if (y == 5) return a.band;
                    if (y == 4 && rib == 1) return a.sill;
                    return a.glass;
                }
                return a.window(y, rib);
            }
            if (y == 6) {
                if (threshold && (rib == 0 || width == 3)) return width == 2 ? a.band : a.sill;
                if (bend == 1 && radius <= 2) return radius == 2 ? a.frame : a.glass;
                if (bend == 2 && radius == 3) return width == 2 ? a.light : a.band;
            }
            return a.roof(width, y, rib);
        }
    }

    record Span(Path path, int x0, int z0, int x1, int z1, int section) {
        BlockPos mid() { return path.point((x0 + x1) / 2, path.floor((z0 + z1) / 2), (z0 + z1) / 2); }
        BoundingBox bounds() {
            int a = path.floor(z0), b = path.floor(z1);
            return BoundingBox.fromCorners(path.point(x0, Math.min(a,b) - 1, z0),
                    path.point(x1, Math.max(a,b) + 9, z1));
        }

        // The index retains the small integer path, never a level or a chunk. This also
        // lets a loaded porch recover its true section long after the plot cache expires.
        int[] save() {
            return new int[]{path.side, path.first, path.startY, path.endY, x0, z0, x1, z1, section};
        }

        static Span read(int[] a, long start, Direction facing) {
            if (a.length != 9) throw new IllegalArgumentException("Invalid causeway section");
            var p = new Path(BlockPos.of(start), facing.getOpposite(), a[0], a[1], a[2], a[3]);
            return new Span(p, a[4], a[5], a[6], a[7], a[8]);
        }

        private Bay bay(int wx, int wz) {
            var d = path.facing;
            int rx = wx - path.origin.getX(), rz = wz - path.origin.getZ();
            int x = rx * d.getStepZ() - rz * d.getStepX();
            int z = rx * d.getStepX() + rz * d.getStepZ();
            int width = Math.abs(x - (section == 0 ? path.side : 0));
            int along = z - TURN;
            int bend = 0, radius = 0, cornerRib = 0;
            if (section == 1) {
                along = (path.side - x) * Integer.signum(path.side);
                width = Math.abs(z - TURN);
                if (Math.abs(x - path.side) <= 4 || Math.abs(x) <= 4) {
                    bend = Math.abs(x) <= 4 ? 2 : 1;
                    // Signed distances along the two arms, measured from the elbow.
                    int u = bend == 1 ? along : Math.abs(path.side) - along;
                    int v = bend == 1 ? TURN - z : z - TURN;
                    width = Math.abs(Math.min(u, v));
                    radius = Math.max(Math.abs(u), Math.abs(v));
                    cornerRib = width == 4 ? 4 - Math.min(Math.abs(u), Math.abs(v)) : radius;
                    along = bend == 1 ? u - v : Math.abs(path.side) + v - u;
                }
            } else if (section >= 2) along += Math.abs(path.side);
            int phase = along & 7;
            int rib = Math.min(phase, 8 - phase);
            if (bend != 0) rib = cornerRib;
            if (section == 3) rib = Math.min(z - z0, z1 - z);
            if (section == 0 && z == path.first + 5) rib = 0;
            boolean open = section == 0 && z < path.first + 5;
            boolean bearing = width == 4 && !open && (bend != 0 ? rib == 0 : (along & 15) == 0);
            return new Bay(path.floor(z), width, along, rib, bend, radius,
                    width == 4, open, bearing, section == 3);
        }

        boolean contains(String site, BlockPos pos) {
            var b = bay(pos.getX(), pos.getZ());
            int y = pos.getY() - b.floor;
            if (y < -1 || y > 9) return false;
            if (y <= 6) return true;
            return b.material(Arcade.of(site), y) != null;
        }

        void draw(WorldGenLevel world, MegaRoom room, BoundingBox clip) {
            draw(world, room, clip, null);
        }

        // A later neighbour can drive wax veins and ice spikes through an already finished
        // span. Repair the authored cross-section only, never the bearings or bare hillsides.
        void draw(WorldGenLevel world, MegaRoom room, BoundingBox clip, LevelChunk repair) {
            var box = room.box();
            var arcade = Arcade.of(room.site());
            var p = new BlockPos.MutableBlockPos();
            for (int wx = Math.max(box.minX(), clip.minX()); wx <= Math.min(box.maxX(), clip.maxX()); wx++)
                for (int wz = Math.max(box.minZ(), clip.minZ()); wz <= Math.min(box.maxZ(), clip.maxZ()); wz++) {
                    var bay = bay(wx, wz);
                    int y = bay.floor;
                    for (int j = -1; j <= 9; j++) {
                        Block block = bay.material(arcade, j);
                        if (block == null) break;
                        p.set(wx, y + j, wz);
                        var old = repair == null ? world.getBlockState(p) : repair.getBlockState(p);
                        if (old.is(block) || old.isAir() && block == Blocks.AIR) continue;
                        if (repair != null) {
                            if (!MegaClearance.intrudes(old, room.site())
                                    && !(bay.width <= 2 && j >= 1 && j <= 5 && old.is(Blocks.SPAWNER))) continue;
                        } else if (old.is(Blocks.BEDROCK) || MegaPiece.keepEntity(world, room, old)) continue;
                        if (repair == null) world.setBlock(p, block.defaultBlockState(), 18);
                        else MegaClearance.replace(repair, world.getLevel(), p, block.defaultBlockState());
                    }
                    if (repair == null && bay.bearing)
                        ExpanseTerrain.pier(world, room.site(), wx, wz, y, bay.rib == 0, arcade.frame);
                }
        }
    }
}
