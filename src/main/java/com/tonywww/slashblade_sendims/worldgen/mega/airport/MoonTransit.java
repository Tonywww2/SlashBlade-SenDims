package com.tonywww.slashblade_sendims.worldgen.mega.airport;

import static com.tonywww.slashblade_sendims.worldgen.mega.airport.PortBlock.*;

/** Independent T1-S1 and T2-S2 shuttles. Distances across either line use u = |x|. */
final class MoonTransit {
    private static final int NORTH = -600, SOUTH = 1190;
    private static final int HALL = 80, STOP = 64;
    private static final int PORTAL_N = NORTH + HALL, PORTAL_S = SOUTH - HALL;
    private static final int MIDDLE = (NORTH + SOUTH) / 2, PITCH = 240;
    private static final int FIRST_BAY = MIDDLE - 3 * PITCH, LAST_BAY = MIDDLE + 3 * PITCH;
    private static final int TRACK = 470;
    private final PortTile t;
    private final int side;
    private final PortBlock stripe, lens, beacon;

    static void build(PortTile t) {
        if (t.near(-496, NORTH - HALL, -442, SOUTH + HALL)) new MoonTransit(t, -1).line();
        if (t.near(442, NORTH - HALL, 496, SOUTH + HALL)) new MoonTransit(t, 1).line();
    }

    private MoonTransit(PortTile t, int side) {
        this.t = t;
        this.side = side;
        stripe = side > 0 ? CYAN : BLUE;
        lens = side > 0 ? AQUA : GOLD;
        beacon = side > 0 ? BLUE_LAMP : AMBER;
    }

    private boolean near(int a, int n, int b, int s) {
        return t.near(side * a, n, side * b, s);
    }

    private void box(int a, int y, int n, int b, int top, int s, PortBlock block) {
        t.box(side * a, y, n, side * b, top, s, block);
    }

    private void set(int x, int y, int z, PortBlock block) {
        t.set(side * x, y, z, block);
    }

    private static int first(int origin, int pitch, int lo) {
        return lo + Math.floorMod(origin - lo, pitch);
    }

    private int wear(int u, int z) {
        long h = t.seed ^ (side * u * 0x9E3779B97F4A7C15L) ^ (z * 0xD1B54A32D192ED03L);
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        return (int) (h ^ (h >>> 27)) & 255;
    }

    private void line() {
        if (near(442, NORTH - HALL, 496, NORTH + HALL)) station(NORTH, -1);
        if (near(442, SOUTH - HALL, 496, SOUTH + HALL)) station(SOUTH, 1);
        // Include the two end walls of the halls in the bore, then cut the side doors.
        if (near(462, PORTAL_N, 478, PORTAL_S)) tunnel();
        if (near(445, FIRST_BAY - 18, 495, LAST_BAY + 18)) {
            for (int z = first(FIRST_BAY, PITCH, Math.max(FIRST_BAY, t.z0 - 18));
                 z <= Math.min(LAST_BAY, t.z1 + 18); z += PITCH) {
                int i = (z - FIRST_BAY) / PITCH;
                int d = (i % 2 == 0) ? -1 : 1;
                bay(z, d, i % 3);
                if (z == MIDDLE) bay(z, -d, 1);
            }
        }
        if (near(468, NORTH - STOP, 472, SOUTH + STOP)) railway();
    }

    // The rail runs level through both platforms. Only the middle block is rail, the
    // dark shoulders are flush with the platforms for stepping off anywhere on foot.
    private void railway() {
        int a = NORTH - STOP, b = SOUTH + STOP;
        box(468, -12, a, 472, -12, b, DARK);
        for (int z = first(a, 2, Math.max(a, t.z0)); z <= Math.min(b, t.z1); z += 2) {
            box(469, -12, z, 471, -12, z, TILE);
        }
        box(TRACK, -11, a, TRACK, -11, b, RAIL_N);
    }

    // Closed dry lining. The only cuts in it are into another lined volume or the stairs.
    private void chamber(int a, int n, int b, int s, int roof) {
        box(a, -13, n, b, -13, s, ROCK);
        box(a, -12, n, b, -12, s, TILE);
        box(a, roof, n, b, roof, s, SLATE);
        box(a, -11, n, a, roof - 1, s, LIGHT);
        box(b, -11, n, b, roof - 1, s, LIGHT);
        box(a + 1, -11, n, b - 1, roof - 1, n, METAL);
        box(a + 1, -11, s, b - 1, roof - 1, s, METAL);
        box(a + 1, -11, n + 1, b - 1, roof - 1, s - 1, AIR);
    }

    // Section through the running tunnel. Both 464..466 and 474..476 remain walkable
    // through every rib, refuge and station. Nothing depends on the surface pad.
    private void tunnel() {
        int n = PORTAL_N, s = PORTAL_S;
        box(462, -13, n, 478, -12, s, SLATE);
        box(462, -4, n, 478, -4, s, ROCK);
        box(463, -11, n, 477, -5, s, AIR);
        for (int d = -1; d <= 1; d += 2) {
            int w = TRACK + 8 * d;
            box(w, -11, n, w, -5, s, BRICK);
            box(w, -9, n, w, -9, s, stripe);
            box(w - d, -11, n, w - d, -11, s, STEEL);
            box(w - d, -10, n, w - d, -10, s, ZPIPE);
            box(w - d, -6, n, w - d, -5, s, TILE);
            box(w - 2 * d, -5, n, w - 2 * d, -5, s, GRATE);
            box(w - 3 * d, -5, n, w - 3 * d, -5, s, ZPIPE);
            box(w - 2 * d, -12, n, w - 4 * d, -12, s, ROCK);
            box(w - 5 * d, -12, n, w - 5 * d, -12, s, LIGHT);
        }
        // A 12 m casting rhythm, with expansion joints, recessed strips and local outages.
        for (int z = first(n, 12, Math.max(n, t.z0 - 7)); z <= Math.min(s, t.z1); z += 12) {
            boolean joint = (z - n) % 60 == 0;
            box(466, -5, z, 474, -5, z, joint ? METAL : TILE);
            for (int d = -1; d <= 1; d += 2) {
                int u = TRACK + 7 * d;
                int patina = wear(u, z);
                box(u, -11, z, u, -5, z, joint ? STEEL : SLATE);
                box(u - d, -6, z, u - 2 * d, -5, z, joint ? STEEL : ROCK);
                set(u - 3 * d, -5, z, GRATE);
                set(u, -9, z, joint ? YELLOW : LIGHT);
                if (joint) {
                    box(u - 3 * d, -12, z, u - d, -12, z, GRATE);
                    box(u, -9, z + 1, u, -8, z + 2, patina < 64 ? RUST : METAL);
                    set(u, -8, z + 1, AMBER);
                }
                if (z + 7 > s) continue;
                int lamp = u - 3 * d;
                box(lamp, -5, z + 5, lamp, -5, z + 7, patina < 44 ? GRAY : FROST);
                if (patina >= 44) set(lamp, -5, z + 6, d > 0 ? LAMP : BLUE_LAMP);
                if (patina < 44) {
                    box(u, -9, z + 4, u, -8, z + 6, GRATE);
                    box(u, -7, z + 4, u, -6, z + 4, PIPE);
                    set(u, -10, z + 5, RUST);
                }
            }
        }
        // Paired pressure frames identify the midpoint and the two approaches in the dark.
        if (near(463, PORTAL_N + 11, 477, PORTAL_N + 37)) {
            collar(PORTAL_N + 12, WHITE);
            collar(PORTAL_N + 36, WHITE);
        }
        if (near(463, MIDDLE - 17, 477, MIDDLE + 17)) {
            collar(MIDDLE - 16, RUST);
            collar(MIDDLE + 16, RUST);
        }
        if (near(463, PORTAL_S - 37, 477, PORTAL_S - 11)) {
            collar(PORTAL_S - 36, ICE);
            collar(PORTAL_S - 12, ICE);
        }
    }

    private void collar(int z, PortBlock skin) {
        if (!near(463, z - 1, 477, z + 1)) return;
        box(463, -5, z - 1, 477, -5, z + 1, STEEL);
        box(465, -6, z, 475, -6, z, skin);
        box(468, -6, z, 472, -6, z, FROST);
        set(470, -6, z, skin == RUST ? AMBER : beacon);
        for (int d = -1; d <= 1; d += 2) {
            int x = TRACK + 7 * d;
            box(x, -11, z - 1, x, -6, z + 1, STEEL);
            box(x, -10, z, x, -6, z, skin);
            box(x - d, -7, z - 1, x - d, -6, z + 1, METAL);
            box(x - 2 * d, -7, z, x - d, -7, z, skin);
            set(x, -9, z, lens);
            box(x - d, -12, z, x - 3 * d, -12, z, GRATE);
        }
    }

    // Two-door service bypass. The centre pair of bays faces across the line at z=295.
    private void bay(int z, int d, int kind) {
        int w = TRACK + 8 * d, back = w + d * 17;
        if (!near(w - d, z - 18, back, z + 18)) return;
        chamber(Math.min(w, back), z - 18, Math.max(w, back), z + 18, -4);
        box(w, -9, z - 6, w, -7, z + 6, TINT);
        box(w, -10, z - 6, w, -10, z + 6, STEEL);
        box(w + d * 3, -12, z - 12, w + d * 3, -12, z + 12, stripe);
        box(w + d * 7, -5, z - 17, w + d * 7, -5, z + 17, ZPIPE);
        for (int s = -1; s <= 1; s += 2) {
            int door = z + s * 12;
            if (near(w - d, door - 3, back, door + 3)) {
                box(w, -11, door - 3, w, -6, door + 3, STEEL);
                box(w - d, -11, door - 2, w, -7, door + 2, AIR);
                box(w - d, -12, door - 2, w + 4 * d, -12, door + 2, GRATE);
                box(w + d, -12, door, back - d, -12, door, stripe);
                box(w, -6, door - 1, w, -6, door + 1, YELLOW);
                set(w, -6, door, AMBER);
                box(w + d, -5, door, back - d, -5, door, STEEL);
                box(w + d * 9, -5, door, w + d * 11, -5, door, FROST);
                set(w + d * 10, -5, door, LAMP);
            }
            int p = z + s * 7;
            box(back - d, -11, p, back - 2 * d, -5, p, STEEL);
            box(w + 2 * d, -5, p, back - d, -5, p, XPIPE);
            set(w + 3 * d, -5, p, BLUE_LAMP);
        }
        if (!near(w + 6 * d, z - 9, back, z + 9)) return;
        if (kind == 0) {
            // A dismantled ventilation bank with two surviving radial impellers.
            for (int p = z - 4; p <= z + 4; p += 8) {
                if (!near(back - 4 * d, p - 3, back, p + 3)) continue;
                box(back, -11, p - 3, back - d, -5, p + 3, DARK);
                for (int k = -3; k <= 3; k++) {
                    int r = Math.abs(k) == 3 ? 1 : Math.abs(k) == 2 ? 2 : 3;
                    box(back - d, -8 - r, p + k, back - d, -8 + r, p + k, GRATE);
                }
                for (int s = -1; s <= 1; s += 2) {
                    box(back - 2 * d, -8 + s, p, back - 2 * d, -8 + 2 * s, p + s, METAL);
                    box(back - 2 * d, -8, p + s, back - 2 * d, -8 - s, p + 2 * s, LIGHT);
                }
                set(back - 2 * d, -8, p, STEEL);
                set(back - 3 * d, -8, p, p > z ? RUST : YELLOW);
            }
            box(w + 7 * d, -11, z - 4, w + 8 * d, -11, z + 4, GRATE);
            box(w + 7 * d, -10, z - 3, w + 7 * d, -10, z + 1, ZPIPE);
        } else if (kind == 1) {
            // Banks of insulated risers with one jacket peeled down to its flanges.
            box(back - d, -11, z - 8, w + 9 * d, -11, z + 8, SLATE);
            for (int p = z - 6; p <= z + 6; p += 4) {
                box(back - d, -10, p - 1, back - 4 * d, -6, p + 1, p == z + 2 ? RUST : METAL);
                box(back - 5 * d, -10, p - 1, back - 5 * d, -6, p + 1, GRATE);
                box(back - 6 * d, -10, p, back - 6 * d, -5, p, PIPE);
                set(back - 6 * d, -9, p, stripe);
                set(back - 6 * d, -6, p, p == z + 2 ? BLACK : AMBER);
            }
            box(w + 8 * d, -12, z - 8, w + 8 * d, -12, z + 8, YELLOW);
        } else {
            // Crew recess, open at both ends, looking back out through the ribbon window.
            box(w + 6 * d, -11, z - 6, w + 6 * d, -6, z + 6, AZURE);
            box(w + 6 * d, -11, z - 6, w + 6 * d, -11, z + 6, METAL);
            box(back - d, -10, z - 8, back - d, -7, z + 8, ICE);
            box(back - 2 * d, -11, z - 8, back - 2 * d, -11, z + 8, WOOD);
            box(back - 3 * d, -11, z - 7, back - 3 * d, -11, z + 7, SLAB);
            box(w + 9 * d, -11, z - 3, w + 9 * d, -11, z + 3, TOP);
            set(w + 9 * d, -10, z + 2, NIGHT);
            set(w + 10 * d, -5, z, LAMP);
        }
    }

    private void station(int c, int end) {
        int n = c - HALL, s = c + HALL;
        chamber(442, n, 496, s, -1);
        box(443, -11, n + 1, 443, -10, s - 1, SLATE);
        box(495, -11, n + 1, 495, -10, s - 1, SLATE);
        box(443, -9, n + 1, 443, -9, s - 1, stripe);
        box(495, -9, n + 1, 495, -9, s - 1, stripe);
        box(443, -3, n + 1, 443, -2, s - 1, WHITE);
        box(495, -3, n + 1, 495, -2, s - 1, WHITE);
        box(461, -3, n + 1, 461, -2, s - 1, STEEL);
        box(486, -3, n + 1, 486, -2, s - 1, STEEL);
        box(470, -2, n + 1, 470, -2, s - 1, ICE);
        box(451, -12, n + 1, 451, -12, s - 1, LIGHT);
        box(488, -12, n + 1, 488, -12, s - 1, LIGHT);
        for (int d = -1; d <= 1; d += 2) {
            int edge = TRACK + 3 * d;
            box(edge, -12, n + 1, edge, -12, s - 1, YELLOW);
            box(edge + d, -12, n + 1, edge + 3 * d, -12, s - 1, SMOOTH);
            box(edge + 3 * d, -12, n + 1, edge + 3 * d, -12, s - 1, stripe);
            box(edge, -7, c - 58, edge, -7, c + 58, WHITE);
            if (near(444, c + d * 59, 494, c + d * 79)) headwall(c, d, d == end);
        }
        for (int z = first(c - 72, 16, Math.max(c - 72, t.z0 - 5));
             z <= Math.min(c + 72, t.z1 + 5); z += 16) {
            if (near(443, z - 1, 495, z + 1)) frame(z, z == c + 8 || z == c + 24);
            if (Math.abs(z - c) <= 56 && near(467, z - 5, 473, z + 5)) screen(z);
        }
        for (int z = first(c - 48, 16, Math.max(c - 48, t.z0 - 6));
             z <= Math.min(c + 48, t.z1 + 6); z += 16) {
            if (near(443, z - 6, 444, z + 6) && z != c + 16) phases(z, (z - c) / 16, end);
            if ((z < c || z == c + 48) && near(478, z - 6, 495, z + 6)) waiting(z, end);
        }
        if (near(452, c - 58, 460, c + 58)) siding(c, end);
        if (near(443, c - 4, 495, c + 30)) concourse(c);
        if (near(477, c, 483, c + 25)) entrance(c);
        // A flush path turns from the lower landing to the next open screen.
        // On the far platform the other flight lands opposite a train door.
        if (near(473, c + 24, 476, c + 34)) {
            box(473, -12, c + 32, 476, -12, c + 32, stripe);
            set(476, -12, c + 24, beacon);
            set(476, -12, c + 32, beacon);
            set(473, -12, c + 30, AMBER);
            set(473, -12, c + 34, AMBER);
        }
        if (near(449, c + 4, 452, c + 6)) {
            box(449, -12, c + 5, 452, -12, c + 5, stripe);
            set(452, -12, c + 4, beacon);
            set(452, -12, c + 6, beacon);
        }
    }

    // Paired forked columns, stepped haunches and the suspended lights over each walk.
    // Only the two frames alongside the stair well break their transverse members.
    private void frame(int z, boolean well) {
        box(443, -2, z, well ? 476 : 495, -2, z, METAL);
        if (well) box(484, -2, z, 495, -2, z, METAL);
        for (int x = 461; x <= 486; x += 25) {
            box(x - 1, -11, z - 1, x + 1, -11, z + 1, STEEL);
            box(x, -10, z, x, -3, z, METAL);
            box(x, -9, z - 1, x, -8, z - 1, stripe);
            box(x, -9, z + 1, x, -8, z + 1, stripe);
            for (int d = -1; d <= 1; d += 2) {
                box(x + d, -5, z, x + d, -4, z, WHITE);
                box(x + d, -4, z, x + 2 * d, -3, z, WHITE);
                if (!(well && x == 486 && d < 0)) {
                    box(x + 3 * d, -3, z, x + 5 * d, -3, z, WHITE);
                }
            }
            set(x, -8, z, wear(x, z) < 42 ? GRAY : beacon);
        }
        for (int x = 443; x <= 495; x += 52) {
            box(x, -11, z, x, -2, z, STEEL);
            box(x, -8, z, x, -5, z, METAL);
        }
        for (int x = 449; x <= 491; x += 14) {
            if (well && x >= 477) continue;
            box(x, -3, z, x, -2, z, BAR);
            box(x - 1, -4, z, x + 1, -4, z, FROST);
            set(x, -4, z, wear(x, z) < 48 ? GRATE : LAMP);
        }
        box(468, -3, z, 472, -3, z, LIGHT);
        set(470, -3, z, lens);
    }

    // Stalled platform screens leave five metres open every sixteen metres.
    private void screen(int z) {
        for (int u = 467; u <= 473; u += 6) {
            box(u, -11, z - 5, u, -11, z + 5, STEEL);
            box(u, -10, z - 5, u, -8, z + 5, AZURE);
            box(u, -11, z, u, -6, z, METAL);
            box(u, -5, z, u, -3, z, BAR);
            set(u, -8, z, stripe);
            for (int k = -5; k <= 5; k += 10) {
                box(u, -10, z + k, u, -8, z + k, WHITE);
                set(u, -7, z + k, wear(u, z + k) < 54 ? GRAY : BLUE_LAMP);
            }
            if (wear(u, z) < 68) {
                box(u, -10, z + 2, u, -9, z + 3, AIR);
                set(u, -11, z + 2, RUST);
                set(u, -8, z + 3, BAR);
            }
        }
    }

    private void headwall(int c, int d, boolean terminus) {
        int p = c + 79 * d;
        box(444, -11, p, 494, -3, p, SLATE);
        box(450, -11, p, 462, -4, p, STEEL);
        box(452, -11, p, 460, -6, p, GRATE);
        box(452, -6, p, 460, -6, p, YELLOW);
        box(480, -9, p, 493, -5, p, GRATE);
        box(480, -10, p, 493, -10, p, ICE);
        box(480, -4, p, 493, -4, p, XPIPE);
        for (int x = 481; x <= 493; x += 4) {
            box(x, -11, p - d, x, -4, p - d, PIPE);
            set(x, -7, p - d, wear(x, p) < 72 ? RUST : METAL);
        }
        if (terminus) {
            int stop = c + (STOP + 1) * d;
            box(468, -11, stop, 472, -10, stop + d, STEEL);
            box(468, -10, stop, 472, -10, stop, RED);
            box(469, -11, stop + 2 * d, 471, -11, stop + 4 * d, SLATE);
            set(468, -9, stop, AMBER);
            set(472, -9, stop, AMBER);
            if (near(463, p, 477, p - 2 * d)) blastDoor(p, d);
        } else {
            box(462, -11, p, 478, -4, p, STEEL);
            box(463, -11, p, 477, -5, p, AIR);
            box(468, -5, p, 472, -5, p, WHITE);
            set(TRACK, -5, p, beacon);
        }
        for (int x = 462; x <= 478; x += 16) {
            box(x, -11, p - 2 * d, x, -4, p, METAL);
            box(x, -10, p - 2 * d, x, -9, p - 2 * d, YELLOW);
            set(x, -8, p - 2 * d, AMBER);
        }
        int q = c + 60 * d;
        box(452, -12, q, 487, -12, q + 2 * d, SMOOTH);
        box(452, -12, q + d, 487, -12, q + d, stripe);
        box(453, -11, q + 5 * d, 459, -11, q + 7 * d, STEEL);
        box(454, -10, q + 6 * d, 458, -10, q + 6 * d, RUST);
        box(456, -9, q + 6 * d, 456, -5, q + 6 * d, PIPE);
        box(453, -5, q + 6 * d, 459, -5, q + 6 * d, XPIPE);
        box(453, -4, q + 6 * d, 453, -2, q + 6 * d, BAR);
        box(459, -4, q + 6 * d, 459, -2, q + 6 * d, BAR);
    }

    // A folded two-leaf shutter at the terminals, an older round airlock at the satellites.
    // Both are solid reliefs beyond the buffers. No false passage through the lining.
    private void blastDoor(int p, int d) {
        int face = p - d, rim = p - 2 * d;
        box(463, -11, p, 477, -2, p, DARK);
        if (d < 0) {
            box(464, -11, face, 476, -3, face, METAL);
            box(465, -9, face, 475, -8, face, TINT);
            box(470, -11, face, 470, -3, face, STEEL);
            box(463, -3, rim, 477, -2, face, WHITE);
            box(467, -3, rim, 473, -3, rim, stripe);
            for (int s = -1; s <= 1; s += 2) {
                int edge = TRACK + 6 * s;
                box(edge, -11, rim, edge, -4, rim, WHITE);
                box(edge - s, -11, rim, edge - 2 * s, -10, rim, SLATE);
                box(edge - s, -8, rim, edge - s, -5, rim, STEEL);
                box(edge - 2 * s, -6, rim, edge - 2 * s, -4, rim, STEEL);
                box(edge - 3 * s, -5, rim, edge - 3 * s, -4, rim, STEEL);
                set(edge, -7, rim, BLUE_LAMP);
                set(470 + s, -9, face, lens);
            }
        } else {
            box(466, -9, face, 474, -5, face, ICE);
            box(468, -11, face, 472, -3, face, ICE);
            box(467, -10, face, 473, -4, face, METAL);
            box(468, -9, face, 472, -5, face, TINT);
            box(469, -8, face, 471, -6, face, lens);
            for (int s = -1; s <= 1; s += 2) {
                int edge = TRACK + 4 * s, y = -7 + 4 * s;
                box(edge, -9, rim, edge, -5, rim, WHITE);
                box(468, y, rim, 472, y, rim, WHITE);
                set(edge, -7, rim, beacon);
                set(470, y, rim, METAL);
                set(edge - s, -10, rim, ICE);
                set(edge - s, -4, rim, ICE);
                box(edge + s, -7, face, edge + 3 * s, -7, face, XPIPE);
            }
        }
    }

    // Recessed enamel moons wax and wane along the old station wall.
    private void phases(int z, int phase, int end) {
        for (int p = Math.max(t.z0, z - 6); p <= Math.min(t.z1, z + 6); p++) {
            int dx = p - z;
            for (int y = -10; y <= -3; y++) {
                int dy = 2 * y + 13;
                int r = 4 * dx * dx + dy * dy;
                int shadow = 2 * dx - end * (7 - Math.abs(phase) * 2) * (phase < 0 ? -1 : 1);
                PortBlock face = r > 60 ? DARK : shadow * shadow + dy * dy < 49 ? ICE : PALE;
                if (r <= 60 && r > 44 && face == PALE) face = lens;
                set(443, y, p, face);
            }
        }
        box(444, -11, z - 5, 444, -11, z + 5, STEEL);
        box(444, -11, z - 2, 444, -11, z + 2, FROST);
        set(444, -11, z, beacon);
    }

    private void waiting(int z, int end) {
        // The shuttered outer booths and pairs of back-to-back seats flank a clear aisle.
        box(489, -11, z - 6, 495, -11, z - 6, STEEL);
        box(489, -10, z - 6, 495, -7, z - 6, TINT);
        box(489, -11, z + 6, 495, -7, z + 6, METAL);
        box(489, -6, z - 6, 495, -6, z + 6, LIGHT);
        box(488, -6, z - 6, 488, -6, z + 6, stripe);
        set(492, -6, z, LAMP);
        box(489, -11, z - 5, 489, -11, z + 1, WHITE);
        box(489, -10, z - 5, 489, -10, z + 1, TOP);
        box(489, -9, z - 5, 489, -7, z - 4, AZURE);
        box(489, -7, z - 3, 489, -7, z + 1, GRATE);
        set(489, -9, z, NIGHT);
        box(494, -11, z - 4, 494, -8, z + 4, end < 0 ? WOOD : STEEL);
        box(494, -9, z - 3, 494, -9, z + 3, GRATE);
        for (int k = -4; k <= 4; k += 8) {
            int row = z + k;
            int damage = wear(482, row);
            box(479, -11, row, 484, -11, row, k > 0 ? UP_N : UP_S);
            box(479, -11, row - Integer.signum(k), 484, -11, row - Integer.signum(k), k > 0 ? UP_S : UP_N);
            set(482, -11, row, STEEL);
            if (damage < 80) {
                set(480, -11, row, AIR);
                set(481, -11, row, SLAB);
                set(480, -11, row + Integer.signum(k), k > 0 ? UP_S : UP_N);
            }
        }
        box(478, -12, z, 488, -12, z, LIGHT);
        box(484, -5, z, 484, -2, z, BAR);
        box(480, -5, z, 480, -2, z, BAR);
        box(480, -6, z, 484, -6, z, FROST);
        set(482, -6, z, beacon);
    }

    // The buildings omit exactly 477..483 by c..c+25 at grade. Keep the first six
    // rows level across the pier, then descend south. The deeper part of the well
    // gets a load-bearing skylight flush with the floor, with four clear blocks below.
    private void entrance(int c) {
        box(477, 0, c, 483, 0, c + 5, TILE);
        box(477, 0, c + 4, 483, 0, c + 4, stripe);
        box(477, 0, c + 5, 483, 0, c + 5, GRATE);
        box(477, -1, c + 6, 483, -1, c + 25, AIR);
        box(478, 0, c + 7, 482, 0, c + 10, AIR);
        box(478, 0, c + 11, 482, 0, c + 24, AZURE);
        box(477, 0, c + 25, 483, 0, c + 25, METAL);
        for (int p = c + 11; p <= c + 23; p += 6) {
            box(478, 0, p, 482, 0, p, FROST);
        }
        for (int u = 477; u <= 483; u += 6) {
            box(u, -1, c + 6, u, 0, c + 25, STEEL);
            box(u, 0, c + 5, u, 0, c + 24, WHITE);
            box(u, 1, c + 6, u, 1, c + 11, AZURE);
            set(u, 0, c + 5, beacon);
            set(u, 0, c + 11, BLUE_LAMP);
            set(u, 0, c + 23, beacon);
        }
        box(478, 1, c + 11, 482, 1, c + 11, FROST);
        box(477, -6, c + 12, 483, -6, c + 15, SMOOTH);
        box(477, -6, c + 12, 483, -6, c + 12, GRATE);
        box(477, -6, c + 15, 483, -6, c + 15, GRATE);
        box(478, -5, c + 16, 482, -5, c + 16, AIR);
        box(477, -12, c + 22, 483, -12, c + 25, SMOOTH);
        box(477, -12, c + 22, 483, -12, c + 22, GRATE);
        box(477, -12, c + 24, 483, -12, c + 24, stripe);
        flight(480, 2, c + 6, 0, 1);
        flight(480, 2, c + 16, -6, 1);
    }

    // Six risers. z and y denote the high tread, d points downhill. Each stair's
    // upper half meets the next higher tread or the flat landing at the same height.
    private void flight(int x, int radius, int z, int y, int d) {
        int a = x - radius - 1, b = x + radius + 1;
        if (!near(a, z, b, z + 5 * d)) return;
        for (int i = 0; i < 6; i++) {
            int p = z + i * d, h = y - i;
            if (h > -11) box(a, -11, p, b, h - 1, p, STEEL);
            box(a + 1, h, p, b - 1, h, p, d > 0 ? UP_N : UP_S);
            for (int u = a; u <= b; u += b - a) {
                if (y == 0 && h < -1) box(u, h + 1, p, u, -1, p, AZURE);
                set(u, h, p, i == 0 || i == 5 ? beacon : stripe);
                if (h < 0) set(u, h + 1, p, i == 0 || i == 5 ? METAL : FROST);
                if (h > -9) set(u, h - 2, p, METAL);
            }
        }
    }

    // Mid-landing at -6. A glazed bridge crosses both tracks, descending again behind
    // the parked train. The far end widens into a dispatch gallery facing the bridge.
    private void concourse(int c) {
        if (near(443, c + 11, 495, c + 16)) {
            box(443, -6, c + 11, 495, -6, c + 16, SMOOTH);
            box(443, -6, c + 13, 495, -6, c + 13, stripe);
            // Lift the longitudinal beams into the roof above the crossing.
            box(444, -3, c + 12, 491, -2, c + 15, AIR);
            box(461, -1, c + 12, 461, -1, c + 15, STEEL);
            box(486, -1, c + 12, 486, -1, c + 15, STEEL);
            for (int z = c + 11; z <= c + 16; z += 5) {
                box(443, -6, z, 485, -6, z, STEEL);
                box(443, -5, z, 485, -5, z, AZURE);
                box(468, -6, z, 472, -6, z, WHITE);
                set(470, -6, z, BLUE_LAMP);
                for (int u = 451; u <= 475; u += 12) {
                    box(u, -5, z, u, -2, z, BAR);
                    set(u, -5, z, METAL);
                    set(u, -2, z, LAMP);
                }
            }
            for (int u = 451; u <= 475; u += 12) {
                box(u, -1, c + 12, u, -1, c + 15, FROST);
            }
        }
        if (near(445, c + 4, 449, c + 11)) {
            box(446, -5, c + 11, 448, -5, c + 11, AIR);
            flight(447, 1, c + 11, -6, -1);
            box(445, -12, c + 5, 449, -12, c + 5, GRATE);
        }
        if (!near(486, c - 4, 495, c + 30)) return;
        box(486, -6, c - 4, 495, -6, c + 30, LIGHT);
        box(486, -6, c - 4, 486, -6, c + 30, STEEL);
        box(486, -5, c - 4, 486, -5, c + 11, AZURE);
        box(486, -5, c + 16, 486, -5, c + 30, AZURE);
        box(489, -6, c - 4, 489, -6, c + 30, stripe);
        box(486, -6, c + 13, 494, -6, c + 13, stripe);
        box(495, -5, c - 4, 495, -2, c + 30, ICE);
        box(495, -4, c + 10, 495, -3, c + 17, lens);
        for (int s = -1; s <= 1; s += 2) {
            int edge = c + 13 + 17 * s;
            box(486, -5, edge, 495, -5, edge, AZURE);
            box(487, -5, edge - 2 * s, 487, -5, edge - 6 * s, METAL);
            box(487, -4, edge - 3 * s, 487, -4, edge - 5 * s, NIGHT);
            set(487, -4, edge - 4 * s, lens);
            box(493, -5, edge - 2 * s, 494, -5, edge - 7 * s, WOOD);
            box(494, -4, edge - 2 * s, 494, -4, edge - 7 * s, GRATE);
            box(491, -5, edge - 8 * s, 495, -2, edge - 8 * s, TINT);
            box(491, -5, edge - 8 * s, 491, -2, edge - 8 * s, WHITE);
            box(489, -2, edge - 3 * s, 489, -2, edge - 6 * s, FROST);
            set(489, -2, edge - 4 * s, LAMP);
            set(489, -6, edge - 4 * s, beacon);
            box(490, -11, edge, 490, -7, edge, STEEL);
            box(489, -7, edge, 491, -7, edge, METAL);
            set(490, -9, edge, beacon);
        }
        box(492, -5, c + 11, 492, -5, c + 16, WHITE);
        box(492, -4, c + 11, 492, -4, c + 16, TOP);
        set(492, -3, c + 12, NIGHT);
        set(492, -3, c + 15, TINT);
        set(490, -1, c + 13, LAMP);
    }

    // The retired five-car sets stand on their own concrete guideways. Their open
    // vestibules and flexible gangways form a second route between the two platforms.
    private void siding(int c, int end) {
        box(454, -12, c - 58, 458, -12, c + 58, BLACK);
        for (int d = -1; d <= 1; d += 2) {
            int u = 456 + d;
            box(u, -12, c - 58, u, -12, c + 58, METAL);
            box(456 + 4 * d, -12, c - 58, 456 + 4 * d, -12, c + 58, PALE);
            box(454, -11, c + 57 * d, 458, -11, c + 58 * d, STEEL);
            box(455, -10, c + 58 * d, 457, -10, c + 58 * d, YELLOW);
            set(456, -10, c + 58 * d, AMBER);
        }
        for (int z = first(c - 42, 21, Math.max(c - 42, t.z0 - 11));
             z <= Math.min(c + 42, t.z1 + 11); z += 21) {
            if (!near(453, z - 11, 459, z + 11)) continue;
            int nose = z == c - 42 ? -1 : z == c + 42 ? 1 : 0;
            car(z, nose, z == c + 21 * end * side);
        }
    }

    private void car(int z, int nose, boolean failed) {
        int n = z - 9, s = z + 9;
        box(454, -11, n, 458, -11, s, STEEL);
        box(455, -11, n, 457, -11, s, SMOOTH);
        box(454, -7, n, 458, -7, s, WHITE);
        box(456, -7, n + 1, 456, -7, s - 1, FROST);
        box(455, -6, z - 2, 457, -6, z + 2, failed ? STEEL : LIGHT);
        box(456, -6, z - 1, 456, -6, z + 1, GRATE);
        for (int d = -1; d <= 1; d += 2) {
            int wall = 456 + 2 * d, seat = 456 + d;
            PortBlock inward = side * d > 0 ? UP_W : UP_E;
            PortBlock outward = side * d > 0 ? UP_E : UP_W;
            box(wall, -11, n, wall, -11, s, stripe);
            box(wall, -10, n, wall, -10, s, WHITE);
            box(wall, -9, n, wall, -8, s, side > 0 ? TINT : AZURE);
            box(wall, -9, z, wall, -8, z, METAL);
            box(seat, -10, z - 2, seat, -10, z + 2, outward);
            set(seat, -10, z, STEEL);
            for (int k = -1; k <= 1; k += 2) {
                int p = z + 5 * k;
                // Retracted leaves, threshold, door seals, bogie fairings and grab poles.
                box(wall, -10, p - 2, wall, -8, p + 2, LIGHT);
                box(wall, -10, p - 1, wall, -8, p + 1, AIR);
                box(wall, -11, p - 1, wall, -11, p + 1, GRATE);
                box(wall + d, -11, p - 1, wall + d, -11, p + 1, inward);
                box(wall, -7, p - 1, wall, -7, p + 1, stripe);
                set(wall, -7, p, failed ? GRAY : lens);
                box(wall, -11, z + 7 * k, wall, -11, z + 8 * k, BLACK);
                set(wall, -11, z + 8 * k, GRATE);
                box(seat, -10, z + 3 * k, seat, -8, z + 3 * k, BAR);
                set(wall, -9, z + 7 * k, NIGHT);
                set(wall, -8, z + 9 * k, WHITE);
            }
            set(456, -7, z + 5 * d, failed || wear(456, z + d) < 48 ? GRAY : LAMP);
            if (nose == d) {
                cab(z, d);
            } else {
                int joint = z + 10 * d;
                box(455, -11, joint, 457, -11, joint, GRATE);
                box(455, -7, joint, 457, -7, joint, STEEL);
                for (int x = 455; x <= 457; x += 2) {
                    box(x, -10, joint, x, -8, joint, DARK);
                    set(x, -9, joint, TINT);
                }
            }
        }
        if (failed) {
            // One side has shed its window and roof fairing. Leave the centre aisle intact.
            box(458, -9, z - 2, 458, -8, z + 1, AIR);
            box(458, -10, z - 1, 458, -10, z + 2, RUST);
            box(458, -7, z - 2, 458, -7, z + 2, ZPIPE);
            box(457, -7, z - 1, 457, -6, z + 1, AIR);
            box(457, -10, z - 2, 457, -10, z + 1, GRATE);
            set(458, -8, z, BAR);
            set(459, -11, z + 1, SLAB);
            set(458, -11, z - 2, AMBER);
        }
    }

    private void cab(int z, int d) {
        int p = z + 9 * d;
        box(455, -10, p, 457, -10, p, STEEL);
        set(456, -10, p, NIGHT);
        set(455, -10, p - d, d > 0 ? UP_N : UP_S);
        box(455, -11, p + d, 457, -10, p + d, WHITE);
        box(455, -9, p + d, 457, -8, p + d, NIGHT);
        box(455, -7, p + d, 457, -7, p + d, METAL);
        box(455, -11, p + 2 * d, 457, -11, p + 2 * d, STEEL);
        box(455, -10, p + 2 * d, 457, -10, p + 2 * d, WHITE);
        set(456, -11, p + 2 * d, ZPIPE);
        set(456, -10, p + 2 * d, stripe);
        for (int x = 455; x <= 457; x += 2) {
            set(x, -10, p + 2 * d, d < 0 ? BLUE_LAMP : RED);
            set(x, -8, p + d, TINT);
        }
    }
}
