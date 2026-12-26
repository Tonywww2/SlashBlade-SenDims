package com.tonywww.slashblade_sendims.worldgen.mega.airport;

import static com.tonywww.slashblade_sendims.worldgen.mega.airport.PortBlock.*;

/** Wangshu's intermodal canopy. Both lines of bearings are outside the Jigsaw envelope. */
final class MoonAtrium {
    private static final int TIP = 144, NORTH = -130, SOUTH = 35;
    private static final int EYE_Z = -60, RX = 39, RZ = 34;
    private static final int BAYS = 6, PIER = 134;

    private MoonAtrium() {}

    static void build(PortTile t) {
        if (!t.near(-TIP, NORTH, TIP, SOUTH)) return;
        // Even the underside of the arches stays above the rooms. The aperture is a
        // through hole in every layer, so placement never needs to clear the old hub.
        if (t.near(-TIP, NORTH, -57, SOUTH)) canopy(t, -TIP, -57);
        if (t.near(-56, NORTH, 56, SOUTH)) canopy(t, -56, 56);
        if (t.near(57, NORTH, TIP, SOUTH)) canopy(t, 57, TIP);
        if (t.near(-142, -109, -123, 12)) arcade(t, -1);
        if (t.near(123, -109, 142, 12)) arcade(t, 1);
    }

    // A shallow convex leading edge and two swept tails. The trailing edge retreats
    // over the axis of the tower walk and has horizontal tangents at the two lobes.
    private static int nose(int u) {
        return NORTH + (int) Math.round(24.0 * u * u / (132 * 132));
    }

    private static int tail(int u) {
        double q = (double) (u * u) / (95 * 95);
        return 1 + (int) Math.round(34 * q * (2 - q));
    }

    private static int station(int n, int s, int i) {
        return n + 7 + ((s - n - 14) * i + BAYS / 2) / BAYS;
    }

    private static int station(int u, int i) {
        return station(nose(u), tail(u), i);
    }

    private static double camber(int u) {
        int tip = Math.max(0, u - 118);
        return 65.5 - 20.0 * u * u / (130 * 130) + 11.0 * tip * tip / (26 * 26);
    }

    private static int skin(double camber, int v) {
        return (int) (camber - v * v / 1350.0);
    }

    private static int depth(int u) {
        return 10 - (int) Math.round(4.0 * u * u / (130 * 130));
    }

    private static void canopy(PortTile t, int left, int right) {
        for (int x = Math.max(t.x0, left); x <= Math.min(t.x1, right); x++) {
            int u = Math.abs(x);
            int n = nose(u), s = tail(u);
            if (s < t.z0 || n > t.z1) continue;
            int prev = Math.max(0, u - 1);
            int oldN = nose(prev), oldS = tail(prev);
            double crown = camber(u);
            double oldCrown = camber(prev);
            double low = Math.min(oldCrown, camber(u + 1));
            int tip = Math.max(0, u - 120);
            int drop = depth(u);
            for (int z = Math.max(t.z0, n); z <= Math.min(t.z1, s); z++) {
                int v = z - EYE_Z;
                double r = 0;
                if (u <= 56 && Math.abs(v) <= 50) {
                    double b = (double) v * RX / RZ;
                    r = Math.sqrt(u * u + b * b);
                    if (r < RX) continue;
                }
                int edge = Math.min(z - n, s - z);
                if (tip > 0) {
                    double a = (z + 50) * 0.27;
                    double cap = 24.25 - Math.sqrt(tip * tip + a * a);
                    if (cap < 0) continue;
                    edge = Math.min(edge, (int) (cap * 1.55));
                }
                int h = skin(crown, v);
                // Close only the riser of a step. Both neighbours are analytical,
                // including at a chunk edge. Most of the skin is one block deep.
                int base = Math.min(skin(low, v), skin(crown, Math.abs(v) + 1));
                int tie = Math.max(36, h - drop);
                int i = Math.max(0, Math.min(BAYS, (int) Math.round(
                        (z - n - 7) * (double) BAYS / (s - n - 14))));
                int axis = station(n, s, i);
                int dz = z - axis;
                int last = station(oldN, oldS, i);
                boolean web = z >= Math.min(axis, last) && z <= Math.max(axis, last);
                boolean rib = web || Math.abs(dz) <= 1;
                boolean purlin = (u & 15) == 0;
                boolean rim = r >= RX && r < RX + 3;
                if (!rim && edge >= 2) {
                    if (purlin) t.box(x, h - 3, z, x, h - 1, z, ZPIPE);
                    if (rib) truss(t, x, z, u, h, tie, i, web, purlin, skin(oldCrown, v));
                    if (web && edge <= 3) t.box(x, tie, z, x, h - 2, z, STEEL);
                }
                if (r >= RX && r < RX + 16) {
                    if (oculus(t, x, z, v, r, h, tie, base)) continue;
                }
                if (edge < 5) {
                    fascia(t, x, z, edge, h, base, u);
                } else {
                    panel(t, x, z, u, h, base, dz, i, rib, purlin);
                }
            }
        }
    }

    private static int diagonal(int u, int h, int tie) {
        int run = Math.abs((u & 15) - 8);
        return tie + 1 + (run * (h - tie - 3) + 4) / 8;
    }

    // Warren trusses with a continuous lower chord. Carry each web across the
    // change of station as well as the change of height on the swept portions.
    private static void truss(PortTile t, int x, int z, int u, int h, int tie,
                              int i, boolean web, boolean node, int oldH) {
        t.set(x, h - 1, z, WHITE);
        t.set(x, h - 2, z, web ? STEEL : METAL);
        if (!web) return;
        int prev = Math.max(0, u - 1);
        int oldTie = Math.max(36, oldH - depth(prev));
        t.box(x, Math.min(tie, oldTie + 1), z, x, Math.max(tie + 1, oldTie), z, XPIPE);
        t.set(x, tie, z, WHITE);
        int y = diagonal(u, h, tie);
        int oldY = diagonal(prev, oldH, oldTie);
        int bottom = Math.max(tie + 1, Math.min(y - 1, oldY));
        int top = Math.min(h - 2, Math.max(y, oldY - 1));
        t.box(x, bottom, z, x, top, z, LIGHT);
        if (node) {
            t.box(x, tie + 1, z, x, h - 2, z, PIPE);
            t.set(x, tie + 1, z, STEEL);
            if (((u / 16 + i) & 1) == 0 && tie > 36) {
                t.set(x, tie - 1, z, worn(t.seed, x, i) < 45 ? GRATE : LAMP);
            }
        } else if ((u & 15) == 8) {
            t.set(x, tie + 1, z, METAL);
        }
    }

    private static void fascia(PortTile t, int x, int z, int edge, int h, int base, int u) {
        if (edge < 2) {
            t.set(x, h, z, WHITE);
            t.set(x, h - 1, z, edge == 0 ? WHITE : METAL);
            t.set(x, h - 2, z, edge == 0 ? CYAN : STEEL);
            t.set(x, h - 3, z, edge == 0 && u % 24 == 8 ? BLUE_LAMP : TOP);
        } else {
            t.box(x, base, z, x, h, z, edge == 2 ? SMOOTH : edge == 3 ? SKY : AZURE);
        }
    }

    // The high north brow is visible from the tower. Its depth and the width of the
    // second crescent both diminish towards the south. The slot between them exposes
    // the truss heads, joined to the inner compression ring by 32 radial frames.
    private static boolean oculus(PortTile t, int x, int z, int v, double r,
                                  int h, int tie, int base) {
        double b = (double) v * RX / RZ;
        double phase = 0.5 - b / (2 * r);
        double d = r - RX;
        double width = 8 + 7 * phase;
        if (d >= width) return false;
        double turn = Math.atan2(x, -b) * (16 / Math.PI);
        int joint = (int) Math.round(turn);
        boolean spoke = Math.abs(turn - joint) < 0.13;
        boolean live = worn(t.seed, joint, EYE_Z) > 42;
        if (d < 3) {
            int crest = h + 1 + (int) Math.round(5 * phase);
            t.set(x, tie, z, d < 1.5 ? WHITE : METAL);
            t.set(x, tie + 1, z, STEEL);
            if (spoke) {
                t.box(x, tie + 2, z, x, crest, z, d < 1.5 ? LIGHT : STEEL);
                if ((joint & 1) == 0 && live) t.set(x, tie, z, BLUE_LAMP);
            } else if (d < 1.5) {
                t.box(x, h - 2, z, x, crest - 1, z, live ? AZURE : TINT);
            }
            t.set(x, h - 3, z, WHITE);
            t.set(x, h - 2, z, d < 1.5 ? CYAN : STEEL);
            t.set(x, h, z, d < 1.5 ? SKY : METAL);
            t.set(x, crest - 1, z, d < 1.5 ? WHITE : LIGHT);
            t.set(x, crest, z, WHITE);
            if (spoke && (joint & 3) == 0) t.set(x, crest + 1, z, SLAB);
        } else if (d < 6) {
            if (spoke) {
                t.box(x, h - 2, z, x, h, z, METAL);
                t.set(x, h, z, WHITE);
            } else if ((joint & 3) != 1) {
                t.box(x, base, z, x, h, z, d < 4.5 ? AQUA : AZURE);
            }
        } else {
            double outer = width - d;
            PortBlock p = outer < 1.4 ? STEEL : outer < 2.8 ? SKY : WHITE;
            t.box(x, base - 1, z, x, h, z, p);
            if (d < 7.6) {
                t.set(x, h + 1, z, spoke ? METAL : WHITE);
                t.set(x, h - 2, z, CYAN);
            } else if (spoke && outer > 3) {
                t.set(x, h + 1, z, SLAB);
            }
        }
        return true;
    }

    private static void panel(PortTile t, int x, int z, int u, int h, int base,
                              int dz, int i, boolean rib, boolean purlin) {
        if (rib) {
            t.set(x, h, z, dz == 0 ? METAL : WHITE);
            if (dz == 0 && (u & 15) < 14) t.set(x, h + 1, z, SLAB);
            return;
        }
        if (purlin) {
            t.set(x, h, z, SMOOTH);
            return;
        }
        int bay = Math.floorDiv(x, 8);
        int wear = worn(t.seed, bay, i);
        // Torn aluminium peels away in sheets between the intact structural lines.
        int scar = scar(x, z);
        if (scar < 130) {
            int chip = worn(t.seed, x, z);
            if (scar + chip / 9 < 93) return;
            t.box(x, base, z, x, h, z, chip < 26 ? RUST : chip < 126 ? GRATE : LIGHT);
            return;
        }
        PortBlock p;
        if (dz >= 2 && dz <= 6) {
            // Recessed ribbons of glazing with open strips and a secondary glazing bar.
            if (dz == 2) p = CYAN;
            else if (dz == 6) p = SKY;
            else if ((u & 7) == 0) p = METAL;
            else if (dz == 4 || wear < 36) return;
            else p = dz == 3 ? AZURE : FROST;
        } else if (dz == -2) {
            p = (i & 1) == 0 ? SKY : ICE;
        } else if (dz == -3 || dz == -4) {
            p = (u & 7) == 0 ? WHITE : dz == -3 ? AQUA : AZURE;
        } else if (wear < 22) {
            p = wear < 6 ? TILE : LIGHT;
        } else {
            p = (i & 1) == 0 && dz < -5 ? SMOOTH : WHITE;
        }
        t.box(x, base, z, x, h, z, p);
    }

    // Three parallel glancing strikes. Distances are in the roof plane.
    private static int scar(int x, int z) {
        if (x >= -102 && x <= -64) return gouge(x + 83, z + 80, 1);
        if (x >= 41 && x <= 71) return gouge(x - 56, z + 39, 2);
        if (x >= 96 && x <= 120) return gouge(x - 108, z - 11, 3);
        return 200;
    }

    private static int gouge(int dx, int dz, int scale) {
        int v = 3 * dz - dx;
        return scale * (dx * dx / 2 + v * v / 4);
    }

    // The arcade is entirely outboard of the two public walks. A single column
    // carries a stair landing or deck, a low sunshade and two main arch bearings.
    private static void arcade(PortTile t, int side) {
        for (int i = 0; i <= BAYS; i++) {
            int z = station(132, i);
            int inner = station(124, i), outer = station(138, i);
            int first = Math.min(z - 4, Math.min(inner, outer) - 1);
            int last = Math.max(z + 4, Math.max(inner, outer) + 1);
            if (t.near(side * 123, first, side * 139, last)) {
                pier(t, side, z, i);
                fork(t, side, z, 124, inner);
                fork(t, side, z, 138, outer);
            }
        }
        if (t.near(side * 123, -108, side * 141, 8)) sunshade(t, side);
        if (t.near(side * 124, -90, side * 130, -10)) gallery(t, side);
        if (t.near(side * 124, -105, side * 130, -91)) stair(t, side, -105, 1);
        if (t.near(side * 124, -9, side * 130, 5)) stair(t, side, 5, -1);
        if (t.near(side * 130, -83, side * 142, -67)) lookout(t, side, -75);
        if (t.near(side * 130, -33, side * 142, -17)) lookout(t, side, -25);
    }

    private static void pier(PortTile t, int side, int z, int i) {
        int x = side * PIER;
        t.pad(x - 4, z - 2, x + 4, z + 2, TILE);
        t.pad(x - 2, z - 4, x + 2, z + 4, TILE);
        t.box(x - 3, 1, z - 2, x + 3, 1, z + 2, STEEL);
        t.box(x - 2, 1, z - 3, x + 2, 1, z + 3, STEEL);
        t.box(x - 2, 2, z - 2, x + 2, 3, z + 2, METAL);
        t.box(x - 1, 4, z - 1, x + 1, 21, z + 1, WHITE);
        for (int dir = -1; dir <= 1; dir += 2) {
            int a = x + 2 * dir;
            t.box(a, 4, z - 1, a, 15, z + 1, LIGHT);
            t.box(a, 4, z, a, 17, z, PIPE);
            t.box(x, 4, z + 2 * dir, x, 18, z + 2 * dir, STEEL);
            t.set(x, 5, z + 2 * dir, i % 3 == 1 ? GRATE : BLUE_LAMP);
        }
        t.box(x - 2, 16, z - 1, x + 2, 17, z + 1, STEEL);
        t.box(x - 2, 18, z - 2, x + 2, 19, z + 2, METAL);

        // The two outermost brackets sit under the six-metre half landings.
        boolean end = i == 0 || i == BAYS;
        int y = end ? 5 : 11;
        int c = z + (i == 0 ? 1 : i == BAYS ? -1 : 0);
        t.box(side * 124, y, c - 1, x, y, c + 1, XPIPE);
        for (int d = 0; d <= 8; d++) {
            int foot = side * (132 - d);
            int h = y - 1 - (8 - d) * (end ? 2 : 6) / 8;
            t.box(foot, h, c, foot, h + 1, c, METAL);
            // Stay four blocks clear of the full width of the upper walk.
            int knee = 16 + d * 4 / 8;
            t.box(foot, knee, z, foot, knee + 1, z, WHITE);
        }
    }

    // Interpolate in all three axes. In the last bay the two heads are more
    // than twenty metres apart in Z because they follow the sweep of the roof.
    private static void fork(PortTile t, int side, int z, int u, int endZ) {
        int top = skin(camber(u), endZ - EYE_Z) - depth(u);
        int rise = top - 20;
        for (int k = 0; k <= rise; k++) {
            int a = PIER + (int) Math.round((double) (u - PIER) * k / rise);
            int b = z + (int) Math.round((double) (endZ - z) * k / rise);
            int x = side * a;
            int y = 20 + k;
            t.box(x - 1, y, b, x + 1, y, b, STEEL);
            t.box(x, y, b - 1, x, y, b + 1, WHITE);
            t.set(x + side, y, b, u < PIER ? LIGHT : METAL);
        }
        int x = u * side;
        t.box(x - 1, top - 1, endZ - 1, x + 1, top, endZ + 1, METAL);
        t.box(x - 1, top + 1, endZ, x + 1, top + 1, endZ, STEEL);
        t.set(x, top - 1, endZ - 1, CYAN);
        t.set(x, top - 1, endZ + 1, CYAN);
    }

    private static void sunshade(PortTile t, int side) {
        int lo = Math.max(123, side > 0 ? t.x0 : -t.x1);
        int hi = Math.min(141, side > 0 ? t.x1 : -t.x0);
        for (int u = lo; u <= hi; u++) {
            int x = side * u;
            int d = u - PIER;
            int h = 19 + (d * d + 18) / 36;
            int reach = 58 - d * d / 24;
            for (int z = Math.max(t.z0, -50 - reach); z <= Math.min(t.z1, -50 + reach); z++) {
                int gap = reach - Math.abs(z + 50);
                int bay = Math.floorMod(z + 50, 16);
                boolean lip = u == 123 || u == 141 || gap < 2;
                boolean frame = bay == 0 || bay == 1;
                boolean glass = (u >= 126 && u <= 128) || u == 138 || u == 139;
                if (lip) {
                    t.set(x, h, z, WHITE);
                    t.set(x, h - 1, z, bay == 0 ? BLUE_LAMP : CYAN);
                } else if (frame) {
                    t.box(x, h - 1, z, x, h, z, bay == 0 ? XPIPE : WHITE);
                } else if (glass) {
                    if (bay < 11 || u != 127) t.set(x, h, z, u < PIER ? AZURE : TINT);
                } else {
                    t.set(x, h, z, u == 132 || u == 136 ? STEEL : SMOOTH);
                    if (u == 124 || u == 136) t.set(x, h - 1, z, ZPIPE);
                }
            }
        }
    }

    private static void gallery(PortTile t, int side) {
        for (int z = Math.max(t.z0, -90); z <= Math.min(t.z1, -10); z++) {
            boolean post = (z + 50) % 8 == 0;
            boolean exit = Math.abs(z + 75) < 5 || Math.abs(z + 25) < 5;
            t.box(side * 124, 12, z, side * 130, 12, z, post ? LIGHT : SMOOTH);
            t.set(side * 126, 12, z, post ? BLUE_LAMP : CYAN);
            t.set(side * 129, 12, z, METAL);
            t.set(side * 124, 11, z, ZPIPE);
            t.set(side * 130, 11, z, ZPIPE);
            rail(t, side * 124, 12, z, post);
            if (!exit) rail(t, side * 130, 12, z, post);
        }
    }

    private static void rail(PortTile t, int x, int h, int z, boolean post) {
        t.set(x, h + 1, z, post ? STEEL : AZURE);
        if (post) t.set(x, h + 2, z, SLAB);
    }

    // Five clear lanes. Two runs of six, separated by a three-metre level landing.
    // The high side of the last tread meets the top of the adjoining deck at y=13.
    private static void stair(PortTile t, int side, int start, int dir) {
        int a = Math.max(0, dir > 0 ? t.z0 - start : start - t.z1);
        int b = Math.min(14, dir > 0 ? t.z1 - start : start - t.z0);
        for (int j = a; j <= b; j++) {
            int z = start + dir * j;
            boolean landing = j >= 6 && j <= 8;
            int h = landing ? 6 : j < 6 ? j + 1 : j - 2;
            PortBlock surface = landing ? SMOOTH : dir > 0 ? UP_S : UP_N;
            t.box(side * 124, h - 1, z, side * 130, h - 1, z, METAL);
            t.box(side * 125, h, z, side * 129, h, z, surface);
            for (int u = 124; u <= 130; u += 6) {
                t.set(side * u, h, z, j == 7 ? BLUE_LAMP : WHITE);
                rail(t, side * u, h, z, j == 0 || j == 7 || j == 14);
            }
        }
    }

    // Shallow balconies between adjacent trees. Keep the inner edge open to
    // the gallery, and turn the seats towards the distant passenger terminals.
    private static void lookout(PortTile t, int side, int z) {
        t.box(side * 130, 12, z - 5, side * 142, 12, z + 5, LIGHT);
        t.box(side * 131, 12, z - 4, side * 141, 12, z + 4, SMOOTH);
        t.box(side * 142, 11, z - 5, side * 142, 11, z + 5, STEEL);
        t.box(side * 134, 11, z - 5, side * 134, 11, z + 5, ZPIPE);
        for (int dir = -1; dir <= 1; dir += 2) {
            int edge = z + 5 * dir;
            for (int k = 0; k <= 5; k++) {
                int foot = side * (136 + k);
                int b = edge + dir * ((6 - k) / 2);
                t.box(foot, 5 + k, b, foot, 6 + k, b - dir, METAL);
            }
            t.box(side * 130, 11, edge, side * 142, 11, edge, XPIPE);
            t.box(side * 130, 13, edge, side * 142, 13, edge, AZURE);
            rail(t, side * 136, 12, edge, true);
            t.set(side * 141, 12, edge - dir, BLUE_LAMP);
            t.box(side * 133, 13, z + dir * 2, side * 133, 13, z + dir * 4, STEEL);
            t.box(side * 134, 13, z + dir * 2, side * 134, 13, z + dir * 4, SLAB);
        }
        for (int c = Math.max(t.z0, z - 5); c <= Math.min(t.z1, z + 5); c++) {
            rail(t, side * 142, 12, c, (c - z) % 5 == 0);
        }
    }

    private static int worn(long seed, int x, int z) {
        long h = seed ^ x * 0x9E3779B97F4A7C15L ^ z * 0xD1B54A32D192ED03L;
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        return (int) (h ^ (h >>> 31)) & 255;
    }
}
