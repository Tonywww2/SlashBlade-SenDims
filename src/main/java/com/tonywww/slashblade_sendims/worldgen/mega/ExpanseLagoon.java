package com.tonywww.slashblade_sendims.worldgen.mega;

import com.tonywww.slashblade_sendims.worldgen.WorldTreeField;
import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static com.tonywww.slashblade_sendims.worldgen.mega.ExpansePlan.Cell;

/** Keep the temple's eight courts, but wind the galleries around the existing trees.
 * The only input to the fit is the generator's analytic tree field. No world reads.
 * The 23 x 23 work grid includes a one-cell sentinel border. */
final class ExpanseLagoon {
    private static final int WIDTH = 23, MID = WIDTH * WIDTH / 2, GATE = MID + 4 * WIDTH;
    private static final int[] STEP = {-WIDTH, 1, WIDTH, -1};
    private final boolean[] forbidden = new boolean[WIDTH * WIDTH];
    private final Cell[] placed = new Cell[forbidden.length];
    private final int[] masks = new int[forbidden.length];
    private final int[] parent = new int[forbidden.length];
    private final int[] queue = new int[forbidden.length];
    private final int[] guides = new int[forbidden.length];
    private final int[] terraces = new int[9];
    private final int[] vault = new int[9];
    private static final int COMPLETE = 8 * 10 + 8;
    private int score;

    private static int index(Cell c) { return MID + c.x() + c.z() * WIDTH; }
    private static int x(int i) { return i % WIDTH - WIDTH / 2; }
    private static int z(int i) { return i / WIDTH - WIDTH / 2; }
    private static double sq(double n) { return n * n; }
    private static double gap(double p, int a, int b) {
        return Math.max(0, Math.max(Math.min(a, b) - p, p - Math.max(a, b)));
    }

    static List<Cell> fit(WorldTreeField field, BlockPos base, MegaRoom entry, List<List<Cell>> layouts,
                          int first, int radius) {
        var fit = new ExpanseLagoon();
        int dx = entry.facing().getStepX(), dz = entry.facing().getStepZ();
        int ax = entry.center().getX() - base.getX(), az = entry.center().getZ() - base.getZ();
        int side = ax * dz - az * dx;
        int start = ax * dx + az * dz + 19;
        for (int i = 0; i < fit.forbidden.length; i++) {
            int x = Math.abs(x(i)), z = Math.abs(z(i));
            fit.forbidden[i] = Math.max(x, z) < 4 || Math.max(x, z) > 10
                    || sq(48 * x + 20) + sq(48 * z + 20) > sq(radius);
        }
        for (var t : field.nearby(base.getX(), base.getZ())) {
            double rx = t.x - base.getX(), rz = t.z - base.getZ();
            double x = rx * dz - rz * dx, z = rx * dx + rz * dz;
            double r = t.radius * 1.55 + 6;
            if (Math.abs(x) > radius + r || Math.abs(z) > radius + r) continue;
            // Include the dogleg of the covered entrance. A hollow trunk is still a trunk.
            if (sq(x-side) + sq(gap(z, start, 148)) < sq(r+6)
                    || sq(gap(x, side, 0)) + sq(z-148) < sq(r+6)
                    || sq(x) + sq(gap(z, 148, 172)) < sq(r+6)) return List.of();
            // The 24-block half-pitch covers both walls and half a ramp.
            // Check the narrow fringe exactly where a fluted buttress may
            // project beyond the circular estimate near the waterline.
            int x0 = Math.max(-10, (int)Math.ceil((x-r-32)/48));
            int x1 = Math.min(10, (int)Math.floor((x+r+32)/48));
            int z0 = Math.max(-10, (int)Math.ceil((z-r-32)/48));
            int z1 = Math.min(10, (int)Math.floor((z+r+32)/48));
            for (int u = x0; u <= x1; u++) for (int v = z0; v <= z1; v++) {
                int cell = MID + u + WIDTH*v;
                if (fit.forbidden[cell]) continue;
                double gap = sq(Math.max(0, Math.abs(x-48*u)-24)) + sq(Math.max(0, Math.abs(z-48*v)-24));
                if (gap < sq(r) || gap <= sq(r+8) && rootFlare(t, field.seaLevel,
                        base.getX() + 48*(u*dz + v*dx), base.getZ() + 48*(v*dz - u*dx)))
                    fit.forbidden[cell] = true;
            }
        }
        if (fit.forbidden[GATE]) return List.of();
        int[] costs = new int[layouts.size()];
        for (int k = 0; k < costs.length; k++) {
            var shape = layouts.get((first+k) % costs.length);
            for (var room : shape) if (fit.forbidden[index(room)]) costs[k] += room.mode() == 8 ? 3 : 1;
            if (costs[k] == 0) return shape;
        }
        // Try the least disrupted draws first. Keep every single district room and its loot.
        List<Cell> reserve = List.of();
        int bestScore = 0;
        for (int attempt = 0; attempt < Math.min(10, costs.length); attempt++) {
            int best = 0;
            for (int k = 1; k < costs.length; k++) if (costs[k] < costs[best]) best = k;
            if (costs[best] > 38) break;
            var result = fit.move(layouts.get((first+best) % costs.length), bestScore);
            if (!result.isEmpty()) {
                if (fit.score == COMPLETE) return result;
                reserve = result;
                bestScore = fit.score;
            }
            costs[best] = Integer.MAX_VALUE;
        }
        return reserve;
    }

    private static boolean rootFlare(WorldTreeField.Tree t, int sea, int x, int z) {
        double dx = Math.min(20, Math.max(-20, Math.round(t.x-x)));
        double dz = Math.min(20, Math.max(-20, Math.round(t.z-z)));
        for (int y = sea+3; y <= sea+23; y += 3) {
            if (t.trunkContains(x+dx, y, z+dz)) return true;
            if (Math.abs(dx) == 20 && t.trunkContains(x+dx, y, z+dz-Math.copySign(5, dz))) return true;
            if (Math.abs(dz) == 20 && t.trunkContains(x+dx-Math.copySign(5, dx), y, z+dz)) return true;
        }
        return false;
    }

    private int root(int i) {
        while (parent[i] != i) {
            parent[i] = parent[parent[i]];
            i = parent[i];
        }
        return i;
    }

    private void join(int i, int d) {
        int j = i + STEP[d];
        masks[i] |= 1 << d;
        masks[j] |= 1 << (d ^ 2);
        parent[root(j)] = root(i);
    }

    // Leave the paired forecourt pools, northern mirror court, lotus bay
    // and ferry approach open even when a trunk displaces the next building.
    private static boolean water(int u, int v) {
        return Math.abs(u) == 1 && (v == 5 || v == 6)
                || Math.abs(u) <= 2 && (v == -5 || v == -6)
                || (u == -4 || u == -5) && v >= 5
                || u == 6 && v >= 6;
    }

    private static boolean touches(Cell a, Cell b) {
        return b != null && Math.abs(a.height() - b.height()) <= 6;
    }

    // Grow the intact part of each court, not whichever building happens to be
    // closest across a canal. A terminal chapel can never carry through traffic.
    private boolean moveOne(Cell c) {
        int best = -1, cost = Integer.MAX_VALUE;
        for (int vz = Math.max(-10, c.z()-6); vz <= Math.min(10, c.z()+6); vz++) {
            for (int ux = Math.max(-10, c.x()-6); ux <= Math.min(10, c.x()+6); ux++) {
                int i = MID + ux + vz * WIDTH;
                if (forbidden[i] || placed[i] != null) continue;
                int adjacent = 0, links = 0, walk = 0;
                for (int step : STEP) {
                    var b = placed[i + step];
                    if (!touches(c, b) || b.mode() == 8) continue;
                    if (b.zone() == c.zone()) adjacent++;
                    if (b.mode() < 3) walk++;
                    links++;
                }
                if (adjacent == 0) continue;
                int score = (int)(sq(ux-c.x()) + sq(vz-c.z())) * 4;
                if (water(ux, vz)) score += 115;
                if (c.mode() == 8) score += i == index(c) ? -24 : 5 * (links-1);
                else score -= Math.min(2, links)*6 + (c.mode() < 3 ? Math.min(2, walk)*10 : 0);
                if (score < cost) { cost = score; best = i; }
            }
        }
        if (best < 0) return false;
        placed[best] = best == index(c) ? c : new Cell(x(best), z(best), c.height(), c.zone(), c.mode(), c.pool(), 0, 0);
        return true;
    }

    private boolean settle(List<Cell> original) {
        Arrays.fill(placed, null);
        for (var c : original) {
            int i = index(c);
            if (!forbidden[i] && c.mode() != 8) {
                placed[i] = c;
                parent[i] = i;
            }
        }
        // A trunk can sever a whole wing. Retain its largest connected terrace,
        // then refit detached platforms with the same floor heights and rooms.
        for (int i = 0; i < placed.length; i++) {
            var a = placed[i];
            if (a == null) continue;
            for (int d = 1; d <= 2; d++) {
                int j = i + STEP[d];
                if (touches(a, placed[j]) && placed[j].zone() == a.zone()) parent[root(j)] = root(i);
            }
        }
        Arrays.fill(terraces, -1);
        Arrays.fill(masks, 0); // Temporary component weights until the door pass.
        for (var c : original) {
            int i = index(c), z = c.zone();
            if (placed[i] == null) continue;
            int g = root(i);
            masks[g] += i == GATE ? 1000 : c.mode() < 3 ? 3 : 2;
            if (terraces[z] < 0 || masks[g] > masks[terraces[z]]) terraces[z] = g;
        }
        var displaced = new ArrayList<Cell>();
        for (var c : original) {
            int i = index(c);
            if (placed[i] == null || root(i) != terraces[c.zone()]) {
                placed[i] = null;
                displaced.add(c);
            }
        }
        displaced.sort(java.util.Comparator.comparingInt(Cell::mode));
        while (!displaced.isEmpty()) if (!displaced.removeIf(this::moveOne)) return false;
        return true;
    }

    private static boolean original(Cell a, Cell b, int d) {
        return (a.ports() & 1 << d) != 0 && (b.ports() & 1 << (d ^ 2)) != 0;
    }

    // Courts 1..8 run around the shore. Preserve every surviving ferry, then
    // restore a lost crossing even if the other seven already form a way round.
    private int connectCourts(int count) {
        int crossings = 0, promenades = 0;
        for (int pass = 0; pass < 6; pass++) {
            for (int n = 0; n < count; n++) {
                int i = queue[n];
                Cell a = placed[i];
                if (a.mode() == 8) continue;
                for (int d = 1; d <= 2; d++) {
                    int j = i + STEP[d];
                    Cell b = placed[j];
                    if (!touches(a, b) || b.mode() == 8) continue;
                    boolean walk = a.mode() < 3 && b.mode() < 3;
                    if (a.zone() == b.zone()) {
                        if (pass == (walk ? 0 : 1) && (original(a, b, d) || root(i) != root(j))) join(i, d);
                        continue;
                    }
                    if (pass < 2) continue;
                    int diff = Math.abs(a.zone() - b.zone());
                    int gate = diff == 7 ? 1 : diff == 1 ? 1 << Math.min(a.zone(), b.zone()) : 0;
                    boolean keep = original(a, b, d);
                    if (pass == 2 && keep
                            || pass == 3 && walk && gate != 0 && (promenades & gate) == 0
                            || pass == 4 && gate != 0 && (crossings & gate) == 0
                            || pass == 5 && root(i) != root(j)) {
                        join(i, d);
                        crossings |= gate;
                        if (walk) promenades |= gate;
                    }
                }
            }
        }
        return Integer.bitCount(crossings);
    }

    private void restoreSpurs(int count) {
        for (int n = 0; n < count; n++) {
            int i = queue[n];
            Cell a = placed[i];
            boolean terminal = a.mode() == 8;
            if (!terminal && (Integer.bitCount(masks[i]) != 1 || Integer.bitCount(a.ports()) == 1)) continue;
            // Each chapel has exactly one door. If it was lost, favour the
            // guard post. Rejoin cut galleries locally to keep their way back.
            int best = -1, score = -1;
            for (int d = 0; d < 4; d++) {
                if ((masks[i] & 1 << d) != 0) continue;
                int j = i + STEP[d];
                Cell b = placed[j];
                if (!touches(a, b) || b.zone() != a.zone() || b.mode() == 8) continue;
                int weight = terminal ? (original(a, b, d) ? 20 : b.mode())
                        : 8 - Integer.bitCount(masks[j]) + (b.mode() < 3 ? 2 : 0);
                if (weight > score) { score = weight; best = d; }
            }
            if (best >= 0) join(i, best);
        }
    }

    private List<Cell> move(List<Cell> original, int bestScore) {
        if (!settle(original)) return List.of();
        Arrays.fill(masks, 0);
        int count = 0;
        for (int i = 0; i < placed.length; i++) {
            if (placed[i] == null) continue;
            parent[i] = i;
            queue[count++] = i;
        }
        int crossings = connectCourts(count);
        restoreSpurs(count);
        int reach = 0;
        for (int n = 0; n < count; n++) {
            int i = queue[n];
            Cell c = placed[i];
            if (root(i) != root(GATE)) return List.of();
            if (c.mode() == 8) vault[c.zone()] = i;
            reach = Math.max(reach, (int)(sq(48*Math.abs(x(i))+20)+sq(48*Math.abs(z(i))+20)));
        }
        if (reach < 496*496) return List.of();
        score = 10 * walkableCourts() + crossings;
        if (score <= bestScore) return List.of();
        markRoutes();
        var result = new ArrayList<Cell>(original.size());
        for (int i = 0; i < placed.length; i++) {
            var c = placed[i];
            if (c != null) result.add(new Cell(c.x(), c.z(), c.height(), c.zone(), c.mode(), c.pool(), masks[i], guides[i]));
        }
        return List.copyOf(result);
    }

    // Prefer an intact processional walk to every court. Keep a playable
    // detour if the trunks leave no continuous chain of unguarded halls.
    private int walkableCourts() {
        int safeZones = 0, n = 1;
        Arrays.fill(guides, 0);
        queue[0] = GATE;
        guides[GATE] = -1;
        for (int p = 0; p < n; p++) {
            int i = queue[p];
            safeZones |= 1 << placed[i].zone();
            for (int d = 0; d < 4; d++) if ((masks[i] & 1 << d) != 0) {
                int j = i + STEP[d];
                if (guides[j] != 0 || placed[j].mode() >= 3) continue;
                guides[j] = -1;
                queue[n++] = j;
            }
        }
        return Integer.bitCount(safeZones);
    }

    private void markRoutes() {
        Arrays.fill(guides, 0);
        for (int zone = 1; zone <= 8; zone++) {
            int head = 0, tail = 0;
            queue[tail++] = vault[zone];
            while (head < tail) {
                int i = queue[head++];
                for (int d = 0; d < 4; d++) {
                    if ((masks[i] & 1 << d) == 0) continue;
                    int j = i + STEP[d];
                    if (j == vault[zone] || placed[j].zone() != zone || guides[j] != 0) continue;
                    queue[tail++] = j;
                    guides[j] = 1 << (d ^ 2);
                }
            }
        }
    }
}
