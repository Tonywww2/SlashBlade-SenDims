package com.tonywww.slashblade_sendims.compat.confluence;

import net.minecraft.core.RegistryAccess;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.DensityFunctions.BeardifierOrMarker;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;

/**
 * Local density contribution for the Deep One dungeon. Work in noise space before aquifers,
 * surface rules and decorations. Never write blocks to an already decorated chunk.
 */
public final class DeepRealmDungeonWalls implements BeardifierOrMarker {
    private static final ResourceLocation ROCK = ResourceLocation.fromNamespaceAndPath("sdbf", "dungeon_rock");
    // Confluence 1.2.16 makes a 207-wide hall. Grid pieces share the shaft's maxY,
    // so neither their tops nor the BURY-inflated structure box describe the roof.
    private static final int WALL = 103;
    private final BeardifierOrMarker vanilla;
    private final Column[] columns = new Column[256];

    public static boolean isDungeon(RegistryAccess access, StructureStart start) {
        return DeepRealmDungeon.STRUCTURE.location().equals(
                access.registryOrThrow(Registries.STRUCTURE).getKey(start.getStructure()));
    }

    public static BoundingBox referenceBox(BoundingBox box) {
        // BURY already adds 12. Keep the existing reference envelope, not the mob spawning bounds.
        return new BoundingBox(box.minX() - 20, box.minY(), box.minZ() - 20,
                box.maxX() + 20, box.maxY(), box.maxZ() + 20);
    }

    public static BeardifierOrMarker wrap(NoiseBasedChunkGenerator generator, ChunkAccess chunk,
                                          StructureManager structures, RandomState random, BeardifierOrMarker original) {
        if (!DeepRealmDungeon.isDeepRealm1(generator) || chunk.getAllReferences().isEmpty()) return original;
        var type = structures.registryAccess().registryOrThrow(Registries.STRUCTURE).get(DeepRealmDungeon.STRUCTURE);
        if (type == null || chunk.getReferencesForStructure(type).isEmpty()) return original;
        for (var start : structures.startsForStructure(SectionPos.bottomOf(chunk), type)) {
            Layout layout = ((Cache) (Object) start).sendims$dungeonLayout(generator, random);
            if (layout != null) return new DeepRealmDungeonWalls(original, chunk, layout);
        }
        return original;
    }

    public interface Cache {
        Layout sendims$dungeonLayout(NoiseBasedChunkGenerator generator, RandomState random);
    }

    public record Layout(int x, int z, int roof, BoundingBox gate, ImprovedNoise noise, Exit first, Exit second) {}
    public record Exit(double x, double z, int length, int rise, int score) {}

    /** Derive the same profile from the saved pieces on reload. The layout retains no chunk or level. */
    public static Layout layout(StructureStart start, NoiseBasedChunkGenerator generator, RandomState random) {
        BoundingBox gate = null;
        int roof = 0;
        for (var piece : start.getPieces()) {
            BoundingBox box = piece.getBoundingBox();
            int width = box.getXSpan(), depth = box.getZSpan();
            if (box.getYSpan() == 27 && Math.max(width, depth) == 37 && Math.min(width, depth) == 30) gate = box;
            if (width == 193 && depth == 193 && box.getYSpan() == 37) roof = box.minY() + 41 + 51;
        }
        if (gate == null || roof == 0) return null;
        int x = start.getChunkPos().getMiddleBlockX(), z = start.getChunkPos().getMiddleBlockZ();
        int floor = gate.minY() + 3;
        var noise = new ImprovedNoise(random.getOrCreateRandomFactory(ROCK).at(x, 0, z));
        Exit[] exits = new Exit[16];
        Exit best = null, other = null;
        for (int i = 0; i < exits.length; i++) {
            double angle = i * Math.PI * 2 / exits.length;
            Exit exit = findExit(generator, random, x, z, floor, angle, gate.getXSpan() > gate.getZSpan());
            exits[i] = exit;
            if (exit != null && (best == null || exit.score > best.score)) best = exit;
        }
        if (best != null) {
            for (Exit exit : exits) {
                if (exit != null && exit.x * best.x + exit.z * best.z < -0.35
                        && (other == null || exit.score > other.score)) other = exit;
            }
        }
        return new Layout(x, z, roof, gate, noise, best, other);
    }

    // Prefer nearby walkable ledges on the open ends of the gate. In a large void
    // a rock shelf ending in open air is preferable to a tunnel ending in stone.
    private static Exit findExit(NoiseBasedChunkGenerator generator, RandomState random, int x, int z,
                                 int floor, double angle, boolean alongX) {
        double ux = Math.cos(angle), uz = Math.sin(angle);
        int alignment = (int) (14 * Math.abs(alongX ? ux : uz));
        Exit best = null;
        for (int length : new int[]{44, 68, 92}) {
            var column = DeepRealmDungeon.sample(generator, random, x, z, angle, length);
            int reach = (length - 27) / 3;
            int clear = 0;
            for (int y = floor + reach + 11; y >= Math.max(112, floor - reach); y--) {
                clear = column.getBlock(y).isAir() ? clear + 1 : 0;
                if (clear < 5 || y > floor + reach) continue;
                var below = column.getBlock(y - 1);
                int score = alignment + Math.min(clear, 12) * 2 - Math.abs(y - floor) * 2 - length / 3;
                if (!below.isAir() && below.getFluidState().isEmpty()) score += 40;
                if (best == null || score > best.score) best = new Exit(ux, uz, length, y - floor, score);
            }
            if (best != null && best.score > 30) break;
        }
        return best;
    }

    private DeepRealmDungeonWalls(BeardifierOrMarker vanilla, ChunkAccess chunk, Layout layout) {
        this.vanilla = vanilla;
        var pos = chunk.getPos();
        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                columns[z * 16 + x] = new Column(layout, pos.getBlockX(x), pos.getBlockZ(z));
            }
        }
    }

    @Override
    public double compute(FunctionContext pos) {
        double base = vanilla.compute(pos);
        int y = pos.blockY();
        if (y < 4 || y > 215) return base;
        return columns[(pos.blockZ() & 15) * 16 + (pos.blockX() & 15)].adjust(base, y);
    }

    @Override public double minValue() { return Math.min(vanilla.minValue(), -1.5); }
    @Override public double maxValue() { return vanilla.maxValue() + 2.5; }

    private static double smooth(double t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** Horizontal shape and noise samples are shared by every block in a column. */
    private static final class Column {
        private final double edge, foot, waist, shoulder, cover, core;
        private double floor, ceiling, opening;

        Column(Layout p, int x, int z) {
            double dx = x - p.x, dz = z - p.z;
            double r = Math.sqrt(dx * dx + dz * dz);
            var noise = p.noise;
            double broad = noise.noise(x / 44.0, 0, z / 44.0);
            double detail = noise.noise(x / 13.0, 0, z / 13.0);
            double ox = Math.max(0, Math.abs(dx) - WALL), oz = Math.max(0, Math.abs(dz) - WALL);
            // Signed distance: the narrowing outer face must not clip the hill beneath the
            // gate. Clamping interior distance to zero creates sheer drops next to the plinth.
            edge = Math.sqrt(ox * ox + oz * oz) + Math.min(0, Math.max(Math.abs(dx), Math.abs(dz)) - WALL);
            // A flared foot, recessed middle and broken shoulders. End strictly within
            // the vanilla +/-8 chunk reference radius, even at positive chunk edges.
            foot = Mth.clamp(23 + 14 * broad + 5 * detail, 12, 30);
            waist = Mth.clamp(14 + 16 * noise.noise(x / 29.0, 17, z / 29.0) + 6 * detail, 7, 26);
            shoulder = Mth.clamp(12 + 12 * noise.noise(x / 35.0, 37, z / 35.0) + 5 * detail, 7, 25);
            core = p.roof + 6;
            double height = p.gate.minY() + 2.5;
            double hills = broad * 16 + detail * 5;
            double slope = smooth((r - 24 + broad * 9) / 68);
            double ridge = p.roof + Math.max(9, 15 + hills) - Math.max(edge, 0) * 0.6;
            cover = Mth.lerp(slope, height, ridge) + hills * (1 - slope) * smooth((r - 24) / 22);
            floor = cover;

            // Follow the rotated, off-centre template. Give the whole plinth solid footing
            // and open an irregular vault above it instead of carving a rectangular pocket.
            double sx = Math.max(0, Math.max(p.gate.minX() - x, x - p.gate.maxX()));
            double sz = Math.max(0, Math.max(p.gate.minZ() - z, z - p.gate.maxZ()));
            double gap = Math.sqrt(sx * sx + sz * sz);
            double reach = 15 + broad * 6 + detail * 3;
            opening = smooth((reach - gap) / 8);
            floor = Mth.lerp(smooth(gap / 14), height, cover);
            ceiling = height + 32 + broad * 6 + detail * 3 - gap * 1.35;
            if (gap < 3) ceiling = Math.max(ceiling, height + 28);
            if (p.first != null) approach(p.first, dx, dz, height, broad, detail);
            if (p.second != null) approach(p.second, dx, dz, height, broad, detail);
        }

        private void approach(Exit exit, double dx, double dz, double height, double broad, double detail) {
            double along = dx * exit.x + dz * exit.z;
            if (along < 0 || along > exit.length + 9) return;
            double progress = smooth((along - 25) / (exit.length - 25));
            double bend = 12 * broad * progress * (1 - progress);
            double across = Math.abs(dx * exit.z - dz * exit.x - bend);
            double width = 9 + broad * 3 + detail * 2;
            double weight = smooth((width - across) / 5) * smooth((exit.length + 9 - along) / 7);
            if (weight <= 0) return;
            double path = height + exit.rise * progress;
            floor = Mth.lerp(weight, floor, path);
            double arch = path + 10 + detail * 3 - across * across * 0.085;
            ceiling = Math.max(ceiling, Mth.lerp(weight, floor, arch));
            opening = Math.max(opening, weight);
        }

        double adjust(double base, int y) {
            if (edge >= 30 || y > Math.max(Math.max(cover, core), Math.max(floor, ceiling + 6))) return base;
            double reach = y < 54 ? Mth.lerp(smooth((y - 8) / 46.0), foot, waist)
                    : Mth.lerp(smooth((y - 54) / 42.0), waist, shoulder);
            double side = reach - edge - Math.max(0, y - core + 9) * 0.30;
            double surface = Mth.lerp(opening, cover, floor);
            double rock = Math.max(0, Math.min(side, surface - y) * 0.13);
            // Cover the actual hall even where natural cave density is very negative.
            double shell = Math.min(6 - edge, core - y);
            double filled = base + Mth.clamp(Math.max(rock, shell), 0, 2.5);
            if (opening == 0) return filled;
            // The terrain below the plinth also wraps the shaft. Attenuate above the
            // arch to merge with the cave ceiling, including the original BURY contribution.
            double cleared = y < floor ? 2.5 : -1.5;
            return Mth.lerp(opening * smooth((ceiling + 6 - y) / 6), filled, cleared);
        }
    }
}
