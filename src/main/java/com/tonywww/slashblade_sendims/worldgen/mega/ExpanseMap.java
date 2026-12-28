package com.tonywww.slashblade_sendims.worldgen.mega;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure.GenerationContext;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;

import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

/** Immutable per-plot geometry. Tile lookup uses a small spatial grid, not a walk over all rooms. */
final class ExpanseMap {
    private static final Direction[] NESW = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
    private final Long2ObjectOpenHashMap<List<Tile>> grid = new Long2ObjectOpenHashMap<>();
    private final List<BoundingBox> bounds = new ArrayList<>();
    private final String site;
    private final long id;
    private final BlockPos door;
    private final ExpanseServiceSpan service;

    private record Tile(MegaRoom room, ResourceLocation template, BlockPos origin, Rotation rotation,
                        AtomicBoolean published) {}

    // Defer room binding until all neighbouring shell choices are known.
    // These short-lived draws never enter the per-level cache.
    private record Draw(int slot, BlockPos center, Rotation turn, int links, int markers, int joined) {}

    private ExpanseMap(MegaRoom entry, BlockPos door, BlockPos base, int centralRadius,
                       ExpanseServiceSpan service) {
        site = entry.site();
        id = entry.id();
        this.door = door;
        this.service = service;
        if (service != null) bounds.add(service.bounds());
        bounds.add(BoundingBox.fromCorners(base.offset(-centralRadius, 0, -centralRadius),
                base.offset(centralRadius, 0, centralRadius)));
    }

    private void index(Tile tile) {
        var box = tile.room.box();
        bounds.add(box);
        for (int x = box.minX() >> 4; x <= box.maxX() >> 4; x++)
            for (int z = box.minZ() >> 4; z <= box.maxZ() >> 4; z++)
                grid.computeIfAbsent(ChunkPos.asLong(x, z), k -> new ArrayList<>(2)).add(tile);
    }

    boolean intersects(ChunkPos p, int margin) {
        int r = margin * 16;
        int x = p.getMinBlockX(), z = p.getMinBlockZ();
        for (var box : bounds) if (box.intersects(x - r, z - r, x + 15 + r, z + 15 + r)) return true;
        return false;
    }

    void decorate(WorldGenLevel world, ChunkAccess chunk) {
        var pos = chunk.getPos();
        if (service != null) service.draw(world, pos);
        var tiles = grid.get(pos.toLong());
        if (tiles == null) return;
        BoundingBox clip = new BoundingBox(pos.getMinBlockX(), world.getMinBuildHeight(), pos.getMinBlockZ(),
                pos.getMaxBlockX(), world.getMaxBuildHeight() - 1, pos.getMaxBlockZ());
        for (var tile : tiles) {
            if (tile.room.approach() != null) tile.room.approach().draw(world, tile.room, clip);
            else {
                var part = new MegaLayout.Part(tile.room, tile.template, tile.origin, tile.rotation, false);
                var piece = new MegaPiece(world.getLevel().getStructureManager(), part, 0);
                if (!piece.paint(world, clip)) continue;
            }
            if (tile.published.compareAndSet(false, true)) MegaIndex.publish(world.getLevel(), tile.room);
        }
    }

    static ExpanseMap create(GenerationContext context, MegaStructure mega, BlockPos base, MegaRoom entry,
                             List<StructurePiece> core) {
        var plan = mega.plan();
        var cells = plan.choose(context, base, entry, mega.radius());
        var rotation = ExpansePlan.turn(entry.facing());
        var level = base.above(ExpanseTerrain.deck(context, base, plan, entry.site(), cells, rotation));
        var hub = level.relative(entry.facing(), 192);

        var rng = RandomSource.create(context.seed() ^ base.asLong() ^ 0x92EB1211D8B94CA7L);
        var picker = new Picker(context.registryAccess().registryOrThrow(Registries.TEMPLATE_POOL), entry.site(), rng);
        var neighbors = new Long2ObjectOpenHashMap<ExpansePlan.Cell>();
        for (var cell : cells) neighbors.put(ChunkPos.asLong(cell.x(), cell.z()), cell);
        // A single closed service bay on the freight or thermal side. Skip a
        // relocated/missing bay rather than projecting through another building.
        ExpanseServiceSpan service = null;
        var bay = switch (entry.site()) {
            case "well" -> neighbors.get(ChunkPos.asLong(-4, 0));
            case "ring" -> neighbors.containsKey(ChunkPos.asLong(0, -4)) ? null : neighbors.get(ChunkPos.asLong(0, -5));
            default -> null;
        };
        if (bay != null) service = ExpanseServiceSpan.between(base, entry, bay.position(level, rotation), core);
        var map = new ExpanseMap(entry, hub.relative(entry.facing(), -25).above(), base, plan.centralRadius(), service);
        int slot = 1024;
        var draws = new Draw[cells.size()];
        var shells = new ResourceLocation[cells.size()];
        for (int n = 0; n < cells.size(); n++) {
            var cell = cells.get(n);
            BlockPos center = cell.position(level, rotation);
            var group = plan.pools().get(cell.pool());
            shells[n] = picker.choose(group);
            var turn = cell.mode() == 0 || plan.aligned().contains(cell.pool())
                    ? rotation : Rotation.values()[rng.nextInt(4)];
            if (entry.site().equals("well")) turn = freightTurn(group, cell.ports(), rotation, turn);
            int ports = cell.ports() | (cell.mode() == 0 ? 1 : 0);
            int changes = 0, joined = 0;
            for (int i = 0; i < 4; i++) {
                if ((cell.ports() & 1 << i) == 0) continue;
                Direction d = NESW[i];
                var next = neighbors.get(ChunkPos.asLong(cell.x() + d.getStepX(), cell.z() + d.getStepZ()));
                if (next == null || (next.ports() & 1 << (i ^ 2)) == 0) throw new IllegalStateException("Unpaired door " + cell);
                if (cell.zone() != next.zone()) changes |= 1 << i;
                // Decide from the fitted graph, after rerouting around trees. No new door
                // through an unopened wall, across districts, or onto a different deck.
                boolean share = cell.zone() == next.zone() && cell.height() == next.height();
                if (share) joined |= 1 << i;
                if (i == 0 || i == 3) continue;
                int delta = next.height() - cell.height();
                int rise = Math.abs(delta);
                var dir = rotation.rotate(d);
                var mid = center.relative(dir, 24).above(Math.min(0, delta));
                var face = delta < 0 ? dir.getOpposite() : dir;
                int axial = face.getAxis() == Direction.Axis.X ? 10 : 5;
                // Keep the bag stream independent of the join, including the room picks downstream.
                ResourceLocation ramp = picker.choose("ramp_" + rise);
                map.add(slot++, "passage", share ? ExpanseHalls.bay(entry.site(), cell.zone()) : ramp,
                        mid, ExpansePlan.turn(face), share ? ExpanseHalls.PIVOT : ExpanseTemplates.LINK_PIVOT,
                        share ? ExpanseHalls.CORNER : ExpanseTemplates.linkCorner(rise), axial, cell.zone(), 0);
            }
            // Compass bits are in world coordinates. Zone and wayfinding bits are serialized
            // in Trail, never in a second saved-data file or a ticking block entity.
            int links = rotate(ports, rotation) | rotate(changes, rotation) << 4;
            int markers = cell.zone() | rotate(cell.guide(), rotation) << 4;
            draws[n] = new Draw(slot++, center, turn, links, markers, rotate(joined, rotation));
        }
        ExpanseNeighbors.separate(cells, shells, plan.pools().size());
        for (int n = 0; n < draws.length; n++) {
            Draw d = draws[n];
            map.add(d.slot, ExpansePlan.ROLES[cells.get(n).mode()], shells[n], d.center, d.turn,
                    new BlockPos(20, 3, 20), new BlockPos(40, 23, 40), d.links, d.markers, d.joined);
        }
        for (var span : ExpanseBridge.connect(base, entry, hub)) {
            var room = new MegaRoom(entry.site(), "porch", "causeway", "", entry.id(), slot++,
                    span.mid(), map.door, span.bounds(), entry.facing().getOpposite(), 15, 0, span);
            map.index(new Tile(room, null, null, null, new AtomicBoolean()));
        }
        return map;
    }

    // The two loading stops have one stub facing local south. The sole elbow
    // links north and east. Keep the same shuffle stream and reverse straight
    // equipment freely, but never spin an embedded track across the main run.
    private static Rotation freightTurn(String group, int ports, Rotation plan, Rotation sampled) {
        return switch (group) {
            case "hoist_s" -> plan.getRotated(Rotation.CLOCKWISE_90);
            case "rail_s", "jaw_s" -> plan;
            case "rail_h", "rail_c", "rail_d", "rail_x", "rail_r", "jaw_c" -> {
                boolean lateral = (ports & 5) != 5 && (ports & 10) == 10;
                Rotation axis = lateral ? plan.getRotated(Rotation.CLOCKWISE_90) : plan;
                yield (sampled.ordinal() & 2) == 0 ? axis : axis.getRotated(Rotation.CLOCKWISE_180);
            }
            default -> sampled;
        };
    }

    private static int rotate(int mask, Rotation rot) {
        int n = rot.ordinal();
        return ((mask << n) | (mask >>> (4 - n))) & 15;
    }

    private void add(int slot, String role, ResourceLocation key, BlockPos center, Rotation rotation,
                     BlockPos pivot, BlockPos size, int ports, int trail, int joined) {
        var origin = center.subtract(pivot.rotate(rotation));
        var bounds = BoundingBox.fromCorners(origin, origin.offset(size.rotate(rotation)));
        var kind = key.getPath().substring(("mega/" + site + "/").length());
        var room = new MegaRoom(site, role, kind, "", id, slot, center, door,
                bounds, rotation.rotate(Direction.SOUTH), ports, trail);
        index(new Tile(joined == 0 ? room : room.joined(joined), key, origin, rotation, new AtomicBoolean()));
    }

    /** Shuffle each real Jigsaw pool as a bag. Never immediately repeat a choice if an
     * alternative exists, including when a new bag starts. No template NBT is read yet. */
    private static final class Picker {
        private final Registry<StructureTemplatePool> registry;
        private final String prefix;
        private final RandomSource random;
        private final Map<String, ArrayDeque<ResourceLocation>> bags = new HashMap<>();
        private final Map<String, ResourceLocation> last = new HashMap<>();

        Picker(Registry<StructureTemplatePool> registry, String site, RandomSource random) {
            this.registry = registry;
            prefix = "mega/" + site + "/district/";
            this.random = random;
        }

        ResourceLocation choose(String name) {
            var bag = bags.computeIfAbsent(name, k -> new ArrayDeque<>());
            if (bag.isEmpty()) {
                var id = new ResourceLocation("sdbf", prefix + name);
                var pool = registry.get(id);
                if (pool != null) for (var entry : pool.getShuffledTemplates(random)) {
                    if (entry instanceof SinglePoolElement single) single.template.left().ifPresent(bag::add);
                }
                if (bag.isEmpty()) throw new IllegalArgumentException("Empty district pool " + id);
                if (bag.size() > 1 && bag.getFirst().equals(last.get(name))) bag.addLast(bag.removeFirst());
            }
            var result = bag.removeFirst();
            last.put(name, result);
            return result;
        }
    }
}
