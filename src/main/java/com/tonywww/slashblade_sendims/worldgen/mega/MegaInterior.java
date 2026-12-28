package com.tonywww.slashblade_sendims.worldgen.mega;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.JigsawBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;

import java.util.*;

import static java.util.EnumSet.of;

/**
 * Turn selected links in an already validated central puzzle into interior bays.
 * The two rooms keep their sockets, slots and fittings. The link owns all seven
 * intervening rows, including its wider facade. No part writes into a neighbour.
 */
final class MegaInterior {
    private MegaInterior() {}

    private static final int WALL = 11, HALF_LINK = 3, RISE = 16;
    private static final Direction[] NESW = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
    private static final Rotation[] TURNS = Rotation.values();

    // A multi-purpose room can serve either group. All rooms sharing a building
    // must still have one purpose in common after every merge.
    private enum Work {
        SORTING, HAULAGE, WINDING, CARE, QUARANTINE, RESEARCH, COLD, HOT, OVERHAUL,
        GARDEN, RITUAL, JOINERY, POLLEN, HONEY, BROOD, CARGO, SHIPYARD, SALVAGE
    }

    private static String family(MegaRoom r) {
        int split = r.kind().lastIndexOf('_');
        return split < 0 ? r.kind() : r.kind().substring(0, split);
    }

    private static EnumSet<Work> work(MegaRoom room) {
        // A gate can use a hall template. Its role takes precedence over its name.
        switch (room.role()) {
            case "stair" -> { return EnumSet.allOf(Work.class); }
            case "hall", "fight", "side", "switch", "alternate", "sample" -> {}
            default -> { return EnumSet.noneOf(Work.class); }
        }
        return switch (family(room)) {
            case "crystal_beds", "dry_samples" -> of(Work.SORTING);
            case "ore_screen", "rubble_chute" -> of(Work.SORTING, Work.HAULAGE);
            case "blind_spur", "broken_rail" -> of(Work.HAULAGE);
            case "miners_refuge", "catch_net" -> of(Work.HAULAGE, Work.WINDING);
            case "crane_stage", "counterweight", "brake_drum", "lifting_beam" -> of(Work.WINDING);

            case "ward_mezzanine", "evacuation_rail" -> of(Work.CARE);
            case "isolation_ward", "rinse_booths", "partition_gate" -> of(Work.CARE, Work.QUARANTINE);
            case "return_valve", "cross_airlock", "ruptured_gallery" -> of(Work.QUARANTINE);
            case "effluent_sump", "sampling_bell" -> of(Work.QUARANTINE, Work.RESEARCH);
            case "instrument_store", "observation_well" -> of(Work.CARE, Work.RESEARCH);
            case "seed_house" -> of(Work.RESEARCH);

            case "ice_vault", "cold_bleed", "catch_bridge" -> of(Work.COLD);
            case "hot_truss", "hot_bleed" -> of(Work.HOT);
            case "sling_store", "turbine_belly", "turbine_crown" -> of(Work.HOT, Work.OVERHAUL);
            case "axis_elbow", "watch_bay" -> of(Work.COLD, Work.HOT, Work.OVERHAUL);
            case "soul_recovery", "pattern_loft" -> of(Work.OVERHAUL);

            case "leaf_court", "release_pool", "pollen_garden" -> of(Work.GARDEN);
            case "tree_walk", "moon_pass" -> of(Work.GARDEN, Work.RITUAL);
            case "sutra_archive", "bell_walk", "paper_lodge" -> of(Work.RITUAL);
            case "lamp_loft", "screen_court" -> of(Work.RITUAL, Work.JOINERY);
            case "stilt_pavilion" -> of(Work.GARDEN, Work.JOINERY);
            case "joinery_hall", "mortise_bay" -> of(Work.JOINERY);

            case "root_court", "pollination_gallery" -> of(Work.POLLEN);
            case "pollen_sieve", "high_comb_bridge" -> of(Work.POLLEN, Work.HONEY);
            case "sun_curing", "nectar_wash" -> of(Work.HONEY);
            case "spent_vein", "wax_cradle" -> of(Work.HONEY, Work.BROOD);
            case "forked_nursery", "cage_loft", "throne_undercroft" -> of(Work.BROOD);

            case "frozen_station", "listed_cargo" -> of(Work.CARGO);
            case "sample_train", "cold_trap" -> of(Work.CARGO, Work.SALVAGE);
            case "inner_fracture", "outer_fracture", "sample_recovery" -> of(Work.SALVAGE);
            case "lifeboat_davits", "bilge_walk", "frozen_works" -> of(Work.SALVAGE, Work.SHIPYARD);
            case "crew_mess", "high_gangway" -> of(Work.CARGO, Work.SHIPYARD);
            case "spine_skylight", "sail_loft", "rib_hold", "three_keels" -> of(Work.SHIPYARD);
            default -> EnumSet.noneOf(Work.class);
        };
    }

    private record Mouth(int slot, int bit) {}
    private record Edge(int link, Mouth a, Mouth b, int priority) {}

    private static final class Wing {
        final EnumSet<Work> common;
        boolean stairs;
        int size = 1;

        Wing(EnumSet<Work> work, boolean stairs) {
            this.common = work;
            this.stairs = stairs;
        }

        boolean merge(Wing other, Wing[] owners) {
            if (other == this) return true; // The closing edge of a real loop.
            if (size + other.size > 5 || stairs && other.stairs || Collections.disjoint(common, other.common))
                return false;
            common.retainAll(other.common);
            stairs |= other.stairs;
            size += other.size;
            for (int i = 0; i < owners.length; i++) if (owners[i] == other) owners[i] = this;
            return true;
        }
    }

    private static boolean central(String site) {
        return switch (site) {
            case "well", "rain", "ring", "tide", "wax", "dock" -> true;
            default -> false;
        };
    }

    private static boolean straight(MegaRoom room) {
        return room.role().equals("link") && (room.kind().equals("link_0") || room.kind().equals("link_1"));
    }

    private static boolean joint(Map<BlockPos, StructureBlockInfo> joints, BlockPos pos, Direction direction) {
        var actual = joints.get(pos);
        return actual != null && JigsawBlock.getFrontFacing(actual.state()) == direction;
    }

    /** Slots in the assembled list are stable, including both landings of a single stair piece. */
    static List<MegaLayout.Part> join(List<MegaLayout.Part> parts, Map<BlockPos, StructureBlockInfo> joints) {
        if (parts.isEmpty() || !central(parts.get(0).room().site())) return parts;
        Map<BlockPos, Mouth> mouths = new HashMap<>();
        Wing[] owners = new Wing[parts.size()];
        for (int slot = 0; slot < parts.size(); slot++) {
            MegaRoom r = parts.get(slot).room();
            if (r.slot() != slot || r.district() || r.union() != 0) return parts;
            boolean stair = r.role().equals("stair");
            if (r.box().getXSpan() != 23 || r.box().getZSpan() != 23
                    || r.box().getYSpan() != (stair ? 30 : 14)) continue;
            var duty = work(r);
            if (duty.isEmpty()) continue;
            owners[slot] = new Wing(duty, stair);
            for (int mask = r.ports(); mask != 0; mask &= mask - 1) {
                int bit = Integer.numberOfTrailingZeros(mask);
                Direction d = NESW[bit & 3];
                BlockPos p = r.center().relative(d, WALL).above(1 + (bit >> 2) * RISE);
                if (joint(joints, p, d)) mouths.put(p, new Mouth(slot, 1 << bit));
            }
        }

        List<Edge> edges = new ArrayList<>();
        boolean[] hasPeer = new boolean[parts.size()];
        for (var part : parts) {
            MegaRoom r = part.room();
            if (!straight(r) || MegaBlocks.localMask(r.ports(), part.rotation()) != 5) continue;
            Direction d = r.facing();
            BlockPos start = r.local(0, 1, -HALF_LINK), end = r.local(0, 1, HALF_LINK);
            if (!joint(joints, start, d.getOpposite()) || !joint(joints, end, d)) continue;
            Mouth a = mouths.get(start.relative(d.getOpposite())), b = mouths.get(end.relative(d));
            if (a == null || b == null) continue;
            Wing left = owners[a.slot], right = owners[b.slot];
            if (left.stairs && right.stairs || Collections.disjoint(left.common, right.common)) continue;
            if (!left.stairs && !right.stairs) hasPeer[a.slot] = hasPeer[b.slot] = true;
            edges.add(new Edge(r.slot(), a, b, left.common.size() + right.common.size()));
        }
        if (edges.isEmpty()) return parts;
        // Narrower specialities get first pick of multifunctional neighbours.
        // Reserve a tower for a room with no compatible peers before letting
        // a larger wing absorb it. Equal scores keep the original socket order.
        edges.sort(Comparator.comparing((Edge e) -> owners[e.a.slot].stairs && hasPeer[e.b.slot]
                        || owners[e.b.slot].stairs && hasPeer[e.a.slot])
                .thenComparingInt(Edge::priority));
        List<MegaLayout.Part> result = new ArrayList<>(parts);
        int[] faces = new int[parts.size()];
        for (var edge : edges) {
            int a = edge.a.slot, b = edge.b.slot;
            MegaLayout.Part bridge = parts.get(edge.link);
            int radius = Math.min(halfWidth(parts.get(a).room()), halfWidth(parts.get(b).room()));
            var room = bridge.room();
            int cap = ceiling(room.site());
            var origin = room.local(-radius, -1, -HALF_LINK);
            var box = BoundingBox.fromCorners(origin, room.local(radius, cap, HALF_LINK));
            if (occupied(result, edge.link, box) || !owners[a].merge(owners[b], owners)) continue;

            faces[a] |= edge.a.bit;
            faces[b] |= edge.b.bit;
            var bay = new MegaRoom(room.site(), room.role(), room.kind(), room.boss(), room.id(), room.slot(),
                    room.center(), room.entry(), box, room.facing(), room.ports(), room.trail()).joined(room.ports());
            result.set(edge.link, new MegaLayout.Part(bay, bridge.template(), origin, bridge.rotation(), bridge.supply()));
        }
        for (int i = 0; i < faces.length; i++) {
            if (faces[i] == 0) continue;
            var p = parts.get(i);
            result.set(i, new MegaLayout.Part(p.room().joined(faces[i]), p.template(), p.origin(), p.rotation(), p.supply()));
        }
        return result;
    }

    private static boolean occupied(List<MegaLayout.Part> parts, int link, BoundingBox box) {
        for (int i = 0; i < parts.size(); i++)
            if (i != link && box.intersects(parts.get(i).room().box())) return true;
        return false;
    }

    // The link is contained in the convex hull of its actual two neighbours,
    // including Y. The outside corners of cut mine vaults and orbital hulls stay open.
    private static int halfWidth(MegaRoom r) {
        if (r.role().equals("stair")) return WALL;
        return switch (r.site()) {
            case "ring" -> 9;
            case "well" -> switch (family(r)) {
                case "miners_refuge", "blind_spur", "rubble_chute" -> 7;
                case "crystal_beds", "dry_samples" -> 9;
                default -> 8;
            };
            default -> WALL;
        };
    }

    // Full contact with the eaves. Never use the legacy 11-high envelope:
    // MegaProtection.roofY trims those thin bridges above their old skylights.
    private static int ceiling(String site) {
        return switch (site) {
            case "tide" -> 8;
            case "ring" -> 11;
            case "rain" -> 12;
            default -> 10;
        };
    }

    // Keys depend on the original compiled template, never a structure start,
    // player or world position. Limit the number of independent stair masks.
    private record Shape(MegaBlocks source, String site, int faces, int radius, int opening) {}
    private static final Cache<Shape, MegaBlocks> SHAPES = CacheBuilder.newBuilder().maximumSize(192).build();
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    /** Used by both MegaPiece and MegaClearance before their size and rotation checks. */
    static MegaBlocks adapt(MegaRoom room, MegaBlocks source) {
        if (room.union() == 0 || room.district() || !central(room.site())) return source;
        int turn = room.facing().get2DDataValue();
        int faces = MegaBlocks.localMask(room.union() & room.ports(), TURNS[turn]);
        if (faces == 0) return source;
        if (straight(room)) {
            if (faces != 5 || source.width != 9 || source.height != 11 || source.depth != 7) return source;
            int width = (turn & 1) == 0 ? room.box().getXSpan() : room.box().getZSpan();
            if (width < 15 || width > 23 || width % 2 == 0) return source;
            return SHAPES.asMap().computeIfAbsent(new Shape(source, room.site(), faces, width / 2, 5),
                    MegaInterior::bay);
        }
        if (source.width != 23 || source.depth != 23 || source.height != 14 && source.height != 30)
            return source;
        // The catch bridge's climbable ladder is backed by the fifth column.
        // Two hospital rooms have a stair or a bench at that same reveal.
        int opening = switch (family(room)) {
            case "catch_bridge", "ward_mezzanine", "seed_house" -> 4;
            default -> 5;
        };
        return SHAPES.asMap().computeIfAbsent(new Shape(source, room.site(), faces, 0, opening),
                MegaInterior::open);
    }

    private record Trim(BlockState post, BlockState band, BlockState lamp) {}

    private static Trim trim(String site) {
        var post = switch (site) {
            case "well" -> Blocks.DEEPSLATE_TILES;
            case "rain" -> Blocks.SMOOTH_STONE;
            case "ring" -> Blocks.LIGHT_GRAY_CONCRETE;
            case "wax" -> Blocks.MUD_BRICKS;
            case "tide" -> Blocks.DARK_OAK_PLANKS;
            default -> Blocks.POLISHED_DEEPSLATE;
        };
        var band = switch (site) {
            case "well" -> Blocks.CALCITE;
            case "rain", "wax" -> Blocks.YELLOW_TERRACOTTA;
            case "ring" -> Blocks.LIGHT_BLUE_CONCRETE;
            case "tide" -> Blocks.DARK_PRISMARINE;
            default -> Blocks.RED_TERRACOTTA;
        };
        var lamp = switch (site) {
            case "tide", "rain", "wax" -> Blocks.OCHRE_FROGLIGHT;
            default -> Blocks.SEA_LANTERN;
        };
        return new Trim(post.defaultBlockState(), band.defaultBlockState(), lamp.defaultBlockState());
    }

    private static MegaBlocks open(Shape shape) {
        MegaBlocks original = shape.source;
        BlockState[] cells = new BlockState[original.cells.length];
        for (int i = 0; i < cells.length; i++) {
            int key = original.cells[i];
            if (key != MegaBlocks.KEEP) cells[i] = original.palette[0][key];
        }
        Trim trim = trim(shape.site);
        for (int mask = shape.faces; mask != 0; mask &= mask - 1) {
            int bit = Integer.numberOfTrailingZeros(mask);
            var d = NESW[bit & 3];
            int dx = d.getStepX(), dz = d.getStepZ();
            int floor = 1 + (bit >> 2) * RISE;
            if (floor + 7 >= original.height) continue;
            // Clear the wall and the old door surround, never the floor or the
            // furnished row at depth 9. Flights and landing rails end at depth 8.
            int jamb = shape.opening + 1;
            for (int x = -jamb; x <= jamb; x++) {
                int col = original.index(WALL + WALL * dx + x * dz, WALL + WALL * dz - x * dx) + floor;
                if (Math.abs(x) == jamb) {
                    for (int y = 1; y <= 6; y++) cells[col + y] = y == 2 ? trim.band : trim.post;
                } else {
                    int inner = col - (dx + dz * original.width) * original.height;
                    Arrays.fill(cells, col + 1, col + 7, AIR);
                    Arrays.fill(cells, inner + 1, inner + 7, AIR);
                }
                cells[col + 7] = Math.abs(x) == jamb - 2 ? trim.lamp : trim.post;
            }
        }
        // The original portal masks still own all unjoined, gated and closed faces.
        return MegaBlocks.reshape(original, cells);
    }

    // Recover the structural materials from the drawn link, including the modded
    // plating or Menril wood. These positions are common to both links.py variants.
    private static BlockState material(MegaBlocks model, int x, int y, int z, BlockState fallback) {
        int key = model.cells[model.index(x, z) + y];
        return key > 0 ? model.palette[0][key] : fallback;
    }

    private static MegaBlocks bay(Shape shape) {
        MegaBlocks link = shape.source;
        Trim trim = trim(shape.site);
        BlockState base = material(link, 0, 0, 0, trim.post);
        BlockState deck = material(link, 4, 1, 2, base);
        BlockState beam = material(link, 0, 1, 0, trim.post);
        BlockState line = material(link, 1, 1, 0, trim.band);
        BlockState glass = material(link, 0, 3, 1, Blocks.GLASS.defaultBlockState());
        boolean braced = link.cells[link.index(1, 3) + 2] > 0;
        int r = shape.radius, top = ceiling(shape.site);
        int width = 2 * r + 1, height = top + 2;
        BlockState[] cells = new BlockState[width * height * 7];
        Arrays.fill(cells, AIR);
        for (int z = -HALF_LINK; z <= HALF_LINK; z++) for (int x = -r; x <= r; x++) {
            int u = Math.abs(x), v = Math.abs(z);
            boolean end = v == HALF_LINK, outside = u == r;
            boolean rib = end || (braced ? z == 0 : v == 2);
            int floor = ((z + HALF_LINK) * width + x + r) * height + 1;
            cells[floor - 1] = rib || u == 6 ? beam : base;
            // Preserve both material seams on the original walking axis.
            cells[floor] = u <= 3 ? material(link, x + 4, 1, z + 3, deck)
                    : outside || u == 6 ? beam : u == r - 1 ? line : deck;
            cells[floor + top] = outside || rib || u == 6 ? beam
                    : u <= 2 ? glass : shape.site.equals("tide") ? trim.band : base;
            if (outside || end) {
                // Close every exposed end beside the opening, including the
                // upper step against a lower roof and the clipped hull corners.
                for (int y = end && u <= 5 ? 7 : 1; y < top; y++) {
                    boolean post = outside && rib || end && u == 6;
                    boolean window = !post && y >= 2 && y <= 6;
                    cells[floor + y] = window ? glass : y == 7 ? trim.post : y == 1 ? beam : base;
                    if (post && y == 4) cells[floor + y] = trim.lamp;
                    if (post && y == 2) cells[floor + y] = trim.band;
                }
                continue;
            }
            if (rib) {
                int spring = Math.max(7, top - 1 - Math.max(0, u - 4) / 2);
                Arrays.fill(cells, floor + spring, floor + top, beam);
                if (u == 4) cells[floor + spring] = trim.lamp;
            }
            if (u == 6) cells[floor + top - 1] = line;
            if (u <= 5) continue;

            // Furnish only the recesses outside the eleven-wide, six-high lane.
            switch (shape.site) {
                case "well" -> {
                    if (u == r - 1) {
                        cells[floor + 1] = beam;
                        if (z == 0) {
                            cells[floor + 2] = trim.lamp;
                            cells[floor + 3] = glass;
                        }
                    }
                }
                case "rain" -> {
                    if (u == r - 1 && v <= 1) cells[floor + 1] = trim.post;
                    if (u == 7 || u == 9) cells[floor + 9] = z == 0 ? trim.lamp : trim.post;
                    if (u == 8 && v == 2) Arrays.fill(cells, floor + 8, floor + top, beam);
                }
                case "ring" -> {
                    if (u == r - 1 && v == 2) Arrays.fill(cells, floor + 1, floor + top, beam);
                    if (u == 7 && v <= 1) cells[floor + 1] = v == 0 ? trim.lamp : glass;
                    if (u == 7) cells[floor + 8] = x < 0 ? trim.band : Blocks.ORANGE_CONCRETE.defaultBlockState();
                }
                case "tide" -> {
                    if (u == 9 && v == 2) Arrays.fill(cells, floor + 1, floor + 8, base);
                    if (u == 9 && v < 2) cells[floor + 1] = deck;
                    if (u == 7 && z == 0) cells[floor + 7] = trim.lamp;
                }
                case "wax" -> {
                    int d = v + Math.max(0, u - 8);
                    if (d <= 2) cells[floor + 1] = d == 2 ? line : d == 1 ? glass : trim.lamp;
                    if (u >= 8) cells[floor + 8 - (u - 8) / 2] = u == 8 ? trim.band : beam;
                }
                case "dock" -> {
                    if (v == 2 && u == r - 1) Arrays.fill(cells, floor + 1, floor + top, beam);
                    if (u >= 8 && v == 2) cells[floor + 7] = u == 8 ? trim.lamp : base;
                    if (u == 9 && v <= 1) cells[floor + 1] = line;
                }
            }
        }
        return MegaBlocks.fromStates(width, height, 7, cells);
    }
}
