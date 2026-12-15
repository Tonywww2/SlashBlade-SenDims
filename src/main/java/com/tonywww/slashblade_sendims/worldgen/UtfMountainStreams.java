package com.tonywww.slashblade_sendims.worldgen;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.pandaismyname1.ultraterraforged.world.worldgen.GeneratorContext;
import com.pandaismyname1.ultraterraforged.world.worldgen.cell.Cell;
import com.pandaismyname1.ultraterraforged.world.worldgen.terrain.TerrainType;
import com.pandaismyname1.ultraterraforged.world.worldgen.tile.Tile;

import com.pandaismyname1.ultraterraforged.concurrent.ThreadPools;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Semaphore;
import java.util.Arrays;
import java.util.PriorityQueue;

/** Small tributaries of the existing UTF drainage network. No chunk access or saved river state. */
public final class UtfMountainStreams {
    private static final int STEP = 24;
    private static final int BUDGET = 288;
    private static final int REACH = 12;
    private static final int PAGE = 8;
    // A spring may feed this tile from BUDGET blocks away. Competing outlets for that
    // spring may be another BUDGET away. Both searches must see the same graph at seams.
    private static final int MARGIN = 2 * BUDGET + STEP * 2 + REACH;

    private final GeneratorContext context;
    private final int sea;
    private final long seed;
    private final LoadingCache<Long, Site[]> pages;

    private record Site(int x, int z, int level, boolean outlet, boolean spring) {}
    private record Visit(int index, int cost) implements Comparable<Visit> {
        @Override public int compareTo(Visit other) {
            int c = Integer.compare(cost, other.cost);
            return c == 0 ? Integer.compare(index, other.index) : c;
        }
    }

    public UtfMountainStreams(GeneratorContext context) {
        this.context = context;
        this.sea = context.levels.waterY;
        this.seed = context.seed.root();
        // Never retain a UTF Cell, a tile, or a reference to another generator context.
        pages = CacheBuilder.newBuilder().maximumSize(256).build(new CacheLoader<>() {
            @Override public Site[] load(Long key) {
                return samplePage((int) (key >> 32), key.intValue());
            }
        });
    }

    private static long mix(long x) {
        x = (x ^ (x >>> 30)) * 0xbf58476d1ce4e5b9L;
        x = (x ^ (x >>> 27)) * 0x94d049bb133111ebL;
        return x ^ (x >>> 31);
    }

    private Site[] samplePage(int px, int pz) {
        Cell cell = new Cell();
        Site[] page = new Site[PAGE * PAGE];
        for (int i = 0; i < page.length; i++) {
            int gx = px * PAGE + i % PAGE;
            int gz = pz * PAGE + i / PAGE;
            long h = mix(seed ^ gx * 0x632be59bd9b4e019L ^ gz * 0x9e3779b97f4a7c15L);
            int x = gx * STEP + 8 + (int) (h & 7);
            int z = gz * STEP + 8 + (int) ((h >>> 3) & 7);
            // compute() includes UTF landforms but, unlike applyAsGenerated(), never requests tiles.
            context.lookup.compute(cell.reset(), x, z);
            int ground = context.levels.scale(cell.height);
            boolean outlet = ground <= sea && (cell.terrain.isRiver() || cell.terrain.isLake()
                    || cell.terrain.isShallowOcean() || cell.terrain.isDeepOcean() || ground < sea - 1);
            int level = outlet ? sea : Math.max(sea, ground - 2);
            float rain = Math.max(0.10f, Math.min(1.0f, cell.regionMoisture));
            boolean spring = level >= sea + 5 && ((h >>> 8) & 1023) < 72 * rain;
            if (!outlet && (cell.terrain.isVolcano() || ground < sea || ground > sea + 100)) continue;
            // Avoid starting over a sharp break in the surface near a cliff or cave mouth.
            if (spring) {
                for (int j = 0; j < 4; j++) {
                    int dx = j == 0 ? 5 : j == 1 ? -5 : 0;
                    int dz = j == 2 ? 5 : j == 3 ? -5 : 0;
                    context.lookup.compute(cell.reset(), x + dx, z + dz);
                    int delta = context.levels.scale(cell.height) - level;
                    if (delta < -1 || delta > 8 || cell.terrain.isVolcano()) {
                        spring = false;
                        break;
                    }
                }
            }
            page[i] = new Site(x, z, level, outlet, spring);
        }
        return page;
    }

    // Plans contain only sampled positions and channel geometry. The generator combines their
    // futures with its own batches before filtering. No worker waits for a queued task.
    public interface Source {
        UtfMountainStreams sendims$planner();
    }

    public interface Pending {
        CompletableFuture<Bed> sendims$plan();
        void sendims$plan(CompletableFuture<Bed> plan);
    }

    private final Semaphore slots = new Semaphore(Runtime.getRuntime().availableProcessors() > 4 ? 2 : 0);

    private boolean enabled() {
        return context.cache != null && !context.preset.rivers().raisedWater;
    }

    public void prepare(Tile tile) {
        if (!enabled() || !slots.tryAcquire()) return;
        int border = tile.getBlockSize().border();
        int x = tile.getBlockX() - border, z = tile.getBlockZ() - border;
        int size = tile.getBlockSize().total();
        CompletableFuture<Bed> task;
        try {
            task = CompletableFuture.supplyAsync(() -> plan(x, z, size), ThreadPools.WORLD_GEN);
        } catch (RuntimeException | Error e) {
            slots.release();
            throw e;
        }
        ((Pending) tile).sendims$plan(task.whenComplete((bed, failure) -> slots.release()));
    }

    private Site[] sites(int x0, int z0, int side) {
        int gx = Math.floorDiv(x0 - MARGIN, STEP);
        int gz = Math.floorDiv(z0 - MARGIN, STEP);
        Site[] nodes = new Site[side * side];
        // Resolve each overlapping page once, including partially covered negative pages.
        for (int z = 0; z < side;) {
            int pz = Math.floorDiv(gz + z, PAGE);
            int row = Math.floorMod(gz + z, PAGE);
            int rows = Math.min(PAGE - row, side - z);
            for (int x = 0; x < side;) {
                int px = Math.floorDiv(gx + x, PAGE);
                int offset = Math.floorMod(gx + x, PAGE);
                int count = Math.min(PAGE - offset, side - x);
                Site[] page = pages.getUnchecked(((long) px << 32) | (pz & 0xffffffffL));
                for (int j = 0; j < rows; j++) {
                    System.arraycopy(page, (row + j) * PAGE + offset, nodes, (z + j) * side + x, count);
                }
                x += count;
            }
            z += rows;
        }
        return nodes;
    }

    public void carve(Tile tile) {
        Pending pending = (Pending) tile;
        CompletableFuture<Bed> task = pending.sendims$plan();
        Bed bed;
        if (task != null) {
            pending.sendims$plan(null);
            // A completed null result means this tile has no channel.
            if (!task.isDone()) throw new IllegalStateException("Terrain filters ran before stream planning");
            bed = task.getNow(null);
        } else {
            if (!enabled()) return;
            int border = tile.getBlockSize().border();
            bed = plan(tile.getBlockX() - border, tile.getBlockZ() - border, tile.getBlockSize().total());
        }
        if (bed != null) bed.apply(tile.getBacking());
    }

    private Bed plan(int x0, int z0, int size) {
        int side = (size + MARGIN * 2) / STEP + 2;
        Site[] nodes = sites(x0, z0, side);
        boolean source = false, outlet = false;
        for (Site node : nodes) {
            if (node == null || !near(node, x0, z0, size, BUDGET + STEP * 2 + REACH)) continue;
            source |= node.spring;
            outlet |= node.outlet;
        }
        if (!source || !outlet) return null;

        int[] cost = new int[nodes.length];
        int[] down = new int[nodes.length];
        int[] order = new int[nodes.length];
        Arrays.fill(cost, BUDGET + 1);
        PriorityQueue<Visit> queue = new PriorityQueue<>();
        for (int i = 0; i < nodes.length; i++) {
            Site s = nodes[i];
            if (s == null || !s.outlet) continue;
            cost[i] = 0;
            if (touchesLand(nodes, side, i)) queue.add(new Visit(i, 0));
        }

        // Reverse drainage from existing water. Each stream descends in cost and never rises
        // in water level. Flat saddles can drain, but there is no artificial terminal pond.
        int count = 0;
        while (!queue.isEmpty()) {
            Visit visit = queue.remove();
            int i = visit.index;
            if (visit.cost != cost[i]) continue;
            Site a = nodes[i];
            if (!a.outlet) order[count++] = i;
            for (int dz = -1; dz <= 1; dz++) {
                for (int dx = -1; dx <= 1; dx++) {
                    int j = neighbor(side, i, dx, dz);
                    if (j < 0 || cost[j] <= visit.cost) continue;
                    Site b = nodes[j];
                    if (b == null) continue;
                    int rise = b.level - a.level;
                    if (rise < 0 || rise > 9) continue;
                    int length = (int) Math.ceil(Math.hypot(b.x - a.x, b.z - a.z));
                    int next = cost[i] + length + rise * rise / 4;
                    if (next >= cost[j]) continue;
                    cost[j] = next;
                    down[j] = i;
                    queue.add(new Visit(j, next));
                }
            }
        }

        int[] flow = new int[nodes.length];
        int[] incoming = new int[nodes.length];
        Bed bed = null;
        for (int k = count - 1; k >= 0; k--) {
            int i = order[k];
            Site a = nodes[i];
            if (a.spring && cost[i] >= 90) flow[i]++;
            if (flow[i] == 0) continue;
            int parent = down[i];
            flow[parent] += flow[i];
            if (incoming[parent] == 0 || flow[incoming[parent] - 1] < flow[i]) incoming[parent] = i + 1;
            if (!near(a, x0, z0, size, STEP * 2 + REACH)) continue;
            if (bed == null) bed = new Bed(x0, z0, size);
            Site prev = incoming[i] == 0 ? a : nodes[incoming[i] - 1];
            Site b = nodes[parent];
            Site next = b.outlet ? b : nodes[down[parent]];
            bed.trace(prev, a, b, next, flow[i]);
        }
        return bed;
    }

    private static boolean near(Site s, int x, int z, int size, int pad) {
        return s.x >= x - pad && s.x < x + size + pad && s.z >= z - pad && s.z < z + size + pad;
    }

    private static int neighbor(int side, int i, int dx, int dz) {
        int x = i % side + dx;
        int j = i + dz * side + dx;
        return x < 0 || x >= side || j < 0 || j >= side * side ? -1 : j;
    }

    private static boolean touchesLand(Site[] nodes, int side, int i) {
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                int j = neighbor(side, i, dx, dz);
                if (j >= 0 && nodes[j] != null && !nodes[j].outlet) return true;
            }
        }
        return false;
    }

    public final class Bed {
        private final int x0, z0, size;
        private final float[] floor;
        private final short[] water;
        private final short[] rim;

        Bed(int x0, int z0, int size) {
            this.x0 = x0;
            this.z0 = z0;
            this.size = size;
            floor = new float[size * size];
            water = new short[size * size];
            rim = new short[size * size];
            Arrays.fill(floor, Float.POSITIVE_INFINITY);
        }

        void trace(Site prev, Site a, Site b, Site next, int flow) {
            double dx = b.x - a.x, dz = b.z - a.z;
            double length = Math.hypot(dx, dz);
            double nx = -dz / length, nz = dx / length;
            double width = 2.5 + Math.min(1.6, (flow - 1) * .6);
            double lastX = a.x, lastZ = a.z;
            Cell probe = new Cell();
            // Smooth the bends using the dominant tributary and the downstream tangent.
            // Side searches are weakest at the ends so shared junctions stay fixed.
            for (int i = 1; i <= 6; i++) {
                double t = i / 6.0;
                double u = 1 - t;
                double start = u * u * t * .5;
                double end = -t * t * u * .5;
                double blend = t * t * (3 - 2 * t);
                double x = a.x + dx * blend + (b.x - prev.x) * start + (next.x - a.x) * end;
                double z = a.z + dz * blend + (b.z - prev.z) * start + (next.z - a.z) * end;
                double offset = 0;
                if (i < 6) {
                    double best = Double.POSITIVE_INFINITY;
                    for (int side = -1; side <= 1; side++) {
                        double d = side * (10 * t * u);
                        context.lookup.compute(probe.reset(), (int) Math.round(x + nx * d), (int) Math.round(z + nz * d));
                        double ground = probe.height * context.levels.worldHeight;
                        double target = a.level * u + b.level * t + 1;
                        // Prefer low ground, but steer clear of a sudden drop beside the channel.
                        double score = Math.abs(ground - target) + d * d * .065;
                        if (score < best) {
                            best = score;
                            offset = d;
                        }
                    }
                }
                x += nx * offset;
                z += nz * offset;
                double radius = prev == a ? width * (.60 + t * .40) : width;
                segment(lastX - x0, lastZ - z0, x - x0, z - z0, a.level, b.level, i - 1, radius);
                lastX = x;
                lastZ = z;
            }
        }

        private void segment(double x, double z, double ex, double ez, int high, int low,
                             int part, double radius) {
            int minX = Math.max(0, (int) Math.floor(Math.min(x, ex)) - REACH);
            int minZ = Math.max(0, (int) Math.floor(Math.min(z, ez)) - REACH);
            int maxX = Math.min(size - 1, (int) Math.ceil(Math.max(x, ex)) + REACH);
            int maxZ = Math.min(size - 1, (int) Math.ceil(Math.max(z, ez)) + REACH);
            double dx = ex - x, dz = ez - z;
            double inv = 1.0 / (dx * dx + dz * dz);
            for (int rz = minZ; rz <= maxZ; rz++) {
                for (int rx = minX; rx <= maxX; rx++) {
                    double t = Math.max(0, Math.min(1, ((rx - x) * dx + (rz - z) * dz) * inv));
                    double ox = rx - x - t * dx, oz = rz - z - t * dz;
                    double r2 = ox * ox + oz * oz;
                    if (r2 > REACH * REACH) continue;
                    double dist = Math.sqrt(r2) - radius;
                    double surface = high + (low - high) * (part + t) / 6.0;
                    int level = (int) Math.round(surface);
                    int index = rz * size + rx;
                    if (dist <= 0) {
                        // Shared endpoints use the highest water surface irrespective of traversal order.
                        if (water[index] < level) {
                            water[index] = (short) level;
                            floor[index] = Float.POSITIVE_INFINITY;
                        }
                        if (water[index] == level) {
                            float bed = (float) (level - 1.45 + dist * .64);
                            floor[index] = Math.min(floor[index], bed);
                        }
                    } else if (water[index] == 0) {
                        if (dist < 2.25 && level > sea) rim[index] = (short) Math.max(rim[index], level);
                        float bank = (float) (surface + .75 + dist * (.48 + dist * .13));
                        floor[index] = Math.min(floor[index], bank);
                    }
                }
            }
        }

        void apply(Cell[] cells) {
            float unit = context.levels.unit;
            for (int i = 0; i < floor.length; i++) {
                if (!Float.isFinite(floor[i])) continue;
                Cell cell = cells[i];
                if (cell.height <= context.levels.water || cell.terrain.isVolcano() || cell.waterLevel > 0) continue;
                if (water[i] > 0) {
                    cell.height = floor[i] * unit;
                    cell.waterLevel = (water[i] + .01f) * unit;
                    cell.riverDistance = 0;
                    cell.riverBank = 0;
                    cell.terrain = TerrainType.RIVER;
                } else {
                    cell.height = Math.max(rim[i] * unit, Math.min(cell.height, floor[i] * unit));
                }
            }
        }
    }
}
