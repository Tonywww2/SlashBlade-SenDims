package com.tonywww.slashblade_sendims.worldgen.mega.airport;

import static com.tonywww.slashblade_sendims.worldgen.mega.airport.PortBlock.*;

/**
 * Landside of Wangshu. Local u is distance from the railway, Z is airport Z.
 * The three road decks are independent of the pedestrian decks until the kerb.
 * The inner return roads run *under* the two arrivals bridges and the departure hall.
 */
final class MoonInterchange {
    private static final int NORTH = -1368, SOUTH = -132;
    private static final int TURN = -218;
    private final PortTile t;
    private final int side, lo, hi;
    private final PortBlock line;

    static void build(PortTile t) {
        if (!t.near(-215, NORTH, 215, SOUTH)) return;
        if (t.near(-215, NORTH, -1, SOUTH)) new MoonInterchange(t, -1).place();
        if (t.near(0, NORTH, 215, SOUTH)) new MoonInterchange(t, 1).place();
    }

    private MoonInterchange(PortTile tile, int side) {
        this.t = tile;
        this.side = side;
        lo = Math.max(side > 0 ? 0 : 1, side > 0 ? t.x0 : -t.x1);
        hi = Math.min(215, side > 0 ? t.x1 : -t.x0);
        line = side > 0 ? CYAN : BLUE;
    }

    private boolean near(int a, int n, int b, int s) {
        return t.near(side * a, n, side * b, s);
    }

    private void box(int a, int y, int n, int b, int h, int s, PortBlock block) {
        t.box(side * a, y, n, side * b, h, s, block);
    }

    private void set(int u, int y, int z, PortBlock block) {
        t.set(side * u, y, z, block);
    }

    private void floor(int a, int n, int b, int s, PortBlock block) {
        t.pad(side * a, n, side * b, s, block);
    }

    private static int first(int start, int step, int low) {
        return low <= start ? start : low + Math.floorMod(start - low, step);
    }

    private int patina(int u, int z) {
        long v = t.seed ^ (side * u * 0x9e3779b97f4a7c15L) ^ (z * 0x632be59bd9b4e019L);
        v = (v ^ (v >>> 30)) * 0xbf58476d1ce4e5b9L;
        v = (v ^ (v >>> 27)) * 0x94d049bb133111ebL;
        return (int) (v ^ (v >>> 31)) & 255;
    }

    private void place() {
        if (near(22, NORTH, 199, -142)) roads();
        if (near(0, NORTH, 21, -865)) approachRail();
        if (near(18, -1342, 211, -1258)) coachCourt();
        if (near(0, -870, 61, -398)) station();
        if (near(0, -399, 86, SOUTH)) shuttle();
        if (near(176, -800, 215, -400)) kerb();
        if (near(78, -794, 170, -706)) garage(-750);
        if (near(78, -494, 170, -406)) garage(-450);
        if (near(85, -687, 176, -513)) hotel();
        for (int z = -696; z <= -504; z += 96) {
            if (near(54, z - 10, 176, z + 10)) crossing(z);
        }
        if (near(0, -1357, 20, -616)) express();
    }

    // Tangent at both ends. The same stationing is used for the stripes and the bearings.
    private static int bend(int a, int b, int z, int n, int s) {
        if (z <= n) return a;
        if (z >= s) return b;
        double f = (double) (z - n) / (s - n);
        return a + (int) Math.round((b - a) * f * f * (3 - 2 * f));
    }

    private static int northLane(int level, int z) {
        int split = 78 + 32 * level;
        return z < -1104 ? bend(30, split, z, -1264, -1104)
                         : bend(split, 190, z, -1104, -824);
    }

    private static int elevation(int level, int z) {
        if (level == 0) return 0;
        if (z < -800) return Math.min(6 * level, Math.max(0, (z + 1152) / 12));
        if (z > -400) return Math.min(6 * level, Math.max(0, (TURN - z + 5) / 11));
        return 6 * level;
    }

    private void roads() {
        if (near(70, -1104, 86, -370)) {
            for (int z = Math.max(t.z0, -1104); z <= Math.min(-370, t.z1); ++z) {
                roadRow(78, 0, z, false, false);
                if (Math.floorMod(z, 36) == 0 && (z < -864 || z > -396)) roadLamp(71, z, 1);
            }
        }
        if (near(22, NORTH, 198, -801)) {
            for (int z = Math.max(t.z0, NORTH); z <= Math.min(-801, t.z1); ++z) {
                for (int i = 0; i <= 2; i++) {
                    if (i > 0 && z <= -1264) continue;
                    int u = northLane(i, z);
                    if (hi < u - 8 || lo > u + 8) continue;
                    int y = elevation(i, z);
                    roadRow(u, y, z, y > 0, i == 2);
                    if ((i == 2 || z <= -1264) && z % 36 == 0 && z > NORTH) roadLamp(u + 7, z, -1);
                }
            }
        }
        if (near(46, -399, 198, TURN - 1)) {
            for (int z = Math.max(-399, t.z0); z <= Math.min(TURN - 1, t.z1); ++z) {
                for (int i = 0; i <= 2; i++) {
                    int u = bend(190, 142 + i * 24, z, -400, -320);
                    int y = elevation(i, z);
                    if (lo <= u + 8 && hi >= u - 8) roadRow(u, y, z, y > 0, i == 2);
                    if (z > -370) {
                        int back = bend(78, 102 - i * 24, z, -370, TURN);
                        if (hi >= back - 7 && lo <= back + 7) roadRow(back, 0, z, false, false);
                    }
                }
                if (z % 36 == 0) roadLamp(197, z, -1);
            }
        }
        if (near(46, TURN, 198, -142)) {
            // Three concentric returns meet the straight tangents exactly on the same Z.
            for (int z = Math.max(t.z0, TURN); z <= Math.min(t.z1, -142); ++z) {
                for (int u = Math.max(lo, 46); u <= Math.min(198, hi); ++u) {
                    int x = u - 122, d = z - TURN;
                    int r = (int) Math.round(Math.sqrt(x * x + d * d));
                    int stripe = Math.floorMod(r - 8, 24) - 12;
                    if (r < 12 || r > 76 || Math.abs(stripe) > 8) continue;
                    PortBlock surface = GRAY;
                    if (Math.abs(stripe) == 8) surface = TILE;
                    else if (Math.abs(stripe) == 6) surface = WHITE;
                    else if (stripe == 0) surface = YELLOW;
                    else if (Math.abs(stripe) == 3 && (int) (Math.atan2(d, x) * r) % 9 < 4) surface = LIGHT;
                    set(u, 0, z, surface);
                    if (Math.abs(stripe) == 8) set(u, 1, z, SLAB);
                }
            }
        }
    }

    private void roadRow(int u, int y, int z, boolean barrier, boolean top) {
        box(u - 7, y, z, u + 7, y, z, GRAY);
        set(u, y, z, YELLOW);
        for (int d = -1; d <= 1; d += 2) {
            set(u + d * 6, y, z, WHITE);
            if (Math.floorMod(z, 9) < 4) set(u + d * 3, y, z, LIGHT);
            if (!barrier) continue;
            int edge = u + d * 7;
            set(edge, y, z, METAL);
            set(edge, y + 1, z, z % 16 == 0 ? AMBER : LIGHT);
            set(edge - d, y - 1, z, STEEL);
        }
        if (!barrier) return;
        // Only the outboard pier runs down to grade. Lower slip roads fan out on the inside.
        if (y <= 3) box(u - 7, 0, z, u + 7, y - 1, z, ROCK);
        else if (z % 18 == 0) {
            box(u + 7, 0, z, u + 7, y - 1, z, STEEL);
            box(u + 6, 0, z, u + 8, 1, z, SLATE);
            box(u - 6, y - 1, z, u + 7, y - 1, z, top ? WHITE : LIGHT);
        }
    }

    private void roadLamp(int u, int z, int dir) {
        int y = u == 71 ? 0 : elevation(2, z);
        box(u, y + 1, z, u, y + 6, z, PIPE);
        box(u, y + 7, z, u + 3 * dir, y + 7, z, METAL);
        set(u + 3 * dir, y + 6, z, patina(u, z) < 55 ? GRATE : LAMP);
    }

    // A six-metre flight with an open undercroft. Successive flights have separate
    // runs so the guard across the foot of the upper opening never blocks a landing.
    private void stair(int u, int y, int z, int dir, int half) {
        if (!near(u - half - 1, z - dir, u + half + 1, z + 5 * dir)) return;
        box(u - half, y + 6, z, u + half, y + 6, z + dir * 4, AIR);
        for (int i = 0; i < 6; i++) {
            int h = y + i + 1, w = z + dir * i;
            box(u - half, h - 1, w, u + half, h - 1, w, STEEL);
            box(u - half, h, w, u + half, h, w, dir == 1 ? UP_S : UP_N);
            for (int d = -1; d <= 1; d += 2) {
                int edge = u + d * (half + 1);
                box(edge, h - 1, w, edge, h, w, METAL);
                set(edge, h + 1, w, i == 0 ? BLUE_LAMP : AZURE);
                if (i < 5) set(edge, y + 7, w, FROST);
            }
        }
        box(u - half - 1, y + 7, z - dir, u + half + 1, y + 7, z - dir, AZURE);
    }

    // The line from the north stops immediately inside the boundary. A transfer apron
    // separates its buffer from the independent airport line and its elevated pair.
    private void approachRail() {
        floor(0, NORTH, 5, -865, TILE);
        if (near(0, NORTH, 20, -1260)) {
            floor(0, NORTH, 19, -1260, SMOOTH);
            if (side == 1 || t.x1 < 0) {
                t.set(0, 1, NORTH, RAIL_N);
                buffer(0, 0, -1366);
            }
            box(0, 6, -1340, 18, 6, -1260, LIGHT);
            box(0, 12, -1340, 18, 12, -1260, SMOOTH);
            for (int y = 6; y <= 12; y += 6) {
                box(18, y + 1, -1340, 18, y + 1, -1260, AZURE);
                box(0, y + 1, -1340, 18, y + 1, -1340, WHITE);
                box(0, y + 1, -1260, y == 6 ? 18 : 4, y + 1, -1260, WHITE);
                if (y == 12) box(12, 13, -1260, 18, 13, -1260, WHITE);
            }
            for (int z = first(-1336, 12, t.z0 - 2); z <= Math.min(-1264, t.z1 + 2); z += 12) {
                if (z == -1300) continue;
                box(17, 1, z, 17, 18, z, STEEL);
                box(4, 1, z, 4, 11, z, METAL);
                box(16, 0, z - 1, 18, 2, z + 1, SLATE);
                box(2, 18, z, 18, 18, z, WHITE);
                set(12, 17, z, patina(12, z) < 55 ? METAL : LAMP);
            }
            stair(13, 0, -1326, 1, 2);
            stair(14, 6, -1308, 1, 2);
            stair(13, 0, -1272, -1, 2);
            stair(14, 6, -1290, -1, 2);
            for (int u = lo; u <= Math.min(20, hi); ++u) {
                int h = 19 + (u - 13) * (u - 13) / 48;
                box(u, h, -1340, u, h, -1260, u < 3 ? AZURE : u == 19 ? line : WHITE);
                for (int z = first(-1336, 12, t.z0); z <= Math.min(-1264, t.z1); z += 12)
                    box(u, 18, z, u, h - 1, z, METAL);
            }
            for (int z = first(-1358, 12, t.z0); z <= Math.min(-1262, t.z1); z += 12) {
                set(18, 0, z, BLUE_LAMP);
                set(5, 6, z, FROST);
            }
        }
        if (!near(0, -1259, 15, -865)) return;
        box(5, 12, -1259, 11, 12, -865, METAL);
        for (int d = -1; d <= 1; d += 2) {
            int u = 8 + 3 * d;
            box(u, 11, -1259, u, 11, -865, WHITE);
            box(u, 13, -1259, u, 13, -865, LIGHT);
            box(u - d, 10, -1259, u - d, 11, -865, STEEL);
        }
        floor(6, -1259, 10, -865, TILE);
        for (int z = first(-1252, 24, t.z0 - 3); z <= Math.min(-868, t.z1 + 3); z += 24) {
            box(6, 0, z - 2, 10, 1, z + 2, SLATE);
            box(7, 2, z - 1, 9, 8, z + 1, LIGHT);
            box(5, 9, z - 2, 11, 10, z + 2, WHITE);
            box(6, 8, z - 1, 10, 8, z + 1, STEEL);
            box(8, 2, z - 2, 8, 7, z - 2, PIPE);
            set(11, 13, z, patina(8, z) < 70 ? GRATE : BLUE_LAMP);
        }
    }

    // A pedestrian bridge from the buffer station to the night coach stands.
    // The four landings are outside the clear width of the bridge itself.
    private void coachCourt() {
        final int c = -1300;
        if (near(38, c - 42, 211, c + 42)) {
            floor(48, c - 42, 211, c + 42, TILE);
            floor(198, c - 32, 210, c + 32, GRAY);
            floor(204, c - 32, 204, c + 32, YELLOW);
            for (int d = -1; d <= 1; d += 2) {
                int lane = c + 32 * d;
                floor(38, lane - 6, 210, lane + 6, GRAY);
                floor(38, lane + 5 * d, 210, lane + 5 * d, WHITE);
                floor(38, lane - 5 * d, 198, lane - 5 * d, WHITE);
                floor(38, lane, 204, lane, YELLOW);
                if (!near(67, c + d * 8, 189, c + d * 25)) continue;
                for (int u = first(72, 8, lo - 4); u <= Math.min(184, hi + 4); u += 8) {
                    if ((u - 72) % 48 == 32) continue;
                    int end = c + 9 * d;
                    int wear = patina(u, lane);
                    floor(u - 3, end, u + 3, c + d * 25, GRAY);
                    floor(u - 4, end, u - 4, c + d * 25, WHITE);
                    floor(u - 3, end, u + 3, end, wear < 60 ? ICE : LIGHT);
                    if (wear < 54) bus(u, 0, d > 0 ? end + 1 : end - 14, wear < 28 ? WHITE : line);
                    else if (wear < 81) vehicle(u, 0, d > 0 ? end + 1 : end - 6, ICE);
                    if (wear > 196) box(u - 1, 1, end, u + 1, 1, end, SLAB);
                }
            }
        }
        if (!near(18, c - 15, 199, c + 15)) return;
        box(18, 6, c - 5, 199, 6, c + 5, SMOOTH);
        box(18, 6, c, 199, 6, c, line);
        box(18, 7, c - 4, 18, 7, c + 4, AIR);
        box(199, 7, c - 5, 199, 7, c + 5, METAL);
        for (int d = -1; d <= 1; d += 2) {
            int z = c + 5 * d;
            box(18, 7, z, 199, 7, z, WHITE);
            box(18, 8, z, 199, 9, z, AZURE);
            for (int u = first(46, 16, lo - 2); u <= Math.min(190, hi + 2); u += 16) {
                box(u, 1, z, u, 10, z, STEEL);
                box(u - 2, 5, z, u + 2, 5, z, LIGHT);
                box(u - 1, 0, z, u + 1, 1, z, SLATE);
                box(u, 10, z, u, 10, c, METAL);
                set(u, 10, c, patina(u, c) < 90 ? GRATE : LAMP);
            }
            for (int i = 0; i < 4; i++) {
                int u = i == 3 ? 194 : 58 + 48 * i;
                if (!near(u - 4, z, u + 4, c + 15 * d)) continue;
                int end = c + d * 14;
                box(u - 4, 6, z, u + 4, 6, end, LIGHT);
                box(u - 3, 7, z, u + 3, 9, z, AIR);
                box(u - 4, 7, z, u - 4, 7, end, METAL);
                box(u + 4, 7, z, u + 4, 7, end, METAL);
                box(u - 4, 7, end, u + 4, 7, end, METAL);
                stair(u, 0, end - d, -d, 2);
            }
        }
        for (int u = Math.max(lo, 18); u <= Math.min(199, hi); ++u) {
            int tooth = Math.floorMod(u - 46, 16);
            int h = 11 + tooth / 6;
            box(u, h, c - 5, u, h, c + 5, tooth > 11 ? ICE : WHITE);
            if (tooth == 0) box(u, 11, c - 5, u, 13, c + 5, AZURE);
        }
    }

    private void express() {
        // This car straddles x=0. A wholly western slice must place its half too.
        if ((side == 1 || t.x1 < 0) && t.near(-4, -1357, 4, -616)) {
            track(0, 0, -1355);
            for (int z = -824; z <= -744; z += 20) {
                if (t.near(-3, z, 3, z + 19)) carriage(0, 0, z, z == -744, SKY);
            }
        }
        if (near(4, -1330, 12, -616)) {
            track(8, 12, -1328);
            if (side == 1) {
                for (int z = -856; z <= -756; z += 20) {
                    if (near(5, z, 11, z + 19)) carriage(8, 12, z, z == -756, CYAN);
                }
            }
        }
    }

    private void track(int u, int y, int start) {
        int x = side * u;
        t.box(x - 1, y, start, x + 1, y, -620, SLATE);
        t.box(x, y + 1, start + 1, x, y + 1, -621, RAIL_N);
        for (int z = first(start, 3, t.z0); z <= Math.min(t.z1, -620); z += 3)
            t.box(x - 1, y, z, x + 1, y, z, STEEL);
        for (int d = -1; d <= 1; d += 2) {
            for (int z = Math.max(start, t.z0); z <= Math.min(-620, t.z1); ++z) {
                if (z > -865 || z < -1260) {
                    t.set(x + 3 * d, y, z, Math.abs(z + 696) <= 5 ? WHITE : YELLOW);
                    if (z % 16 == 0) t.set(x + 4 * d, y, z, AMBER);
                }
            }
        }
        buffer(x, y, start);
        buffer(x, y, -620);
    }

    private void buffer(int x, int y, int z) {
        t.box(x - 1, y + 1, z - 1, x + 1, y + 1, z + 1, STEEL);
        t.box(x - 1, y + 2, z, x + 1, y + 2, z, RED);
        t.set(x, y + 2, z, AMBER);
    }

    // Empty cars have an open gangway and two pairs of sliding doors per module.
    private void carriage(int x, int y, int z, boolean cab, PortBlock belt) {
        int last = cab ? 16 : 18;
        t.box(x - 2, y + 1, z, x + 2, y + 1, z + last, METAL);
        t.box(x - 1, y + 1, z, x + 1, y + 1, z + 19, TILE);
        t.box(x - 2, y + 5, z, x + 2, y + 5, z + last, WHITE);
        t.box(x - 1, y + 5, z, x + 1, y + 5, z + 18, LIGHT);
        t.set(x, y + 5, z + 8, patina(x, z) > 100 ? LAMP : GRATE);
        for (int d = -1; d <= 1; d += 2) {
            int wall = x + d * 2;
            t.box(wall, y + 1, z, wall, y + 1, z + last, belt);
            t.box(wall, y + 2, z, wall, y + 2, z + last, WHITE);
            t.box(wall, y + 3, z, wall, y + 4, z + last, NIGHT);
            for (int k = 0; k <= 16; k += 4)
                t.box(wall, y + 2, z + k, wall, y + 4, z + k, k == 0 ? STEEL : WHITE);
            for (int k = 2; k <= 13; k += 11) {
                t.box(wall, y + 2, z + k, wall, y + 4, z + k + 2, AIR);
                t.box(wall + d, y + 1, z + k, wall + d, y + 1, z + k + 2, d > 0 ? UP_W : UP_E);
            }
            t.box(x + d, y + 2, z + 6, x + d, y + 2, z + 10, SLAB);
            if (!cab) {
                t.box(x + d, y + 2, z + 19, x + d, y + 4, z + 19, STEEL);
                t.set(x, y + 5, z + 19, GRATE);
            }
        }
        if (cab) {
            t.box(x - 1, y + 2, z + 17, x + 1, y + 3, z + 18, TINT);
            t.box(x - 1, y + 4, z + 17, x + 1, y + 4, z + 17, NIGHT);
            t.box(x - 1, y + 2, z + 19, x + 1, y + 2, z + 19, WHITE);
            t.set(x - 1, y + 2, z + 19, LAMP);
            t.set(x + 1, y + 2, z + 19, METAL);
        } else if (x == 0 && z == -764) {
            // Open baggage hatch above the west reclaim spur.
            t.box(-2, 2, z + 8, -1, 3, z + 10, AIR);
            t.box(-3, 4, z + 8, -2, 4, z + 10, STEEL);
            t.box(-2, 1, z + 8, -1, 1, z + 10, GRATE);
        }
    }

    private static boolean portal(int z) {
        return Math.abs(z + 600) <= 9 || Math.abs(z + 696) <= 9 || Math.abs(z + 504) <= 9;
    }

    private static int vault(int u, int z) {
        int d = Math.abs(Math.floorMod(z + 648, 96) - 48);
        return 46 - (d * d + 170) / 350 - (u * u * 16 + 1568) / 3136;
    }

    private void station() {
        if (near(0, -864, 56, -400)) {
            floor(0, -864, 56, -400, SMOOTH);
            for (int y = 6; y <= 12; y += 6) {
                box(0, y, -864, 56, y, -400, LIGHT);
                well(29, 38, -838, -714, y);
                well(29, 38, -677, -622, y);
                well(0, 29, -581, -523, y);
                well(0, 29, -485, -419, y);
            }
            for (int y = 0; y <= 12; y += 6) {
                box(16, y, -864, 16, y, -611, ICE);
                box(47, y, -864, 47, y, -400, line);
                box(48, y, -864, 50, y, -400, SMOOTH);
                for (int z = -696; z <= -504; z += 96) {
                    if (!near(0, z - 8, 56, z + 8)) continue;
                    box(0, y, z - 5, 56, y, z + 5, SMOOTH);
                    box(0, y, z - 6, 56, y, z - 6, ICE);
                    box(0, y, z + 6, 56, y, z + 6, ICE);
                    box(12, y, z, 56, y, z, y == 6 ? ICE : line);
                }
                for (int z = first(-856, 16, t.z0); z <= Math.min(-408, t.z1); z += 16) {
                    set(47, y, z, patina(y, z) <= 52 ? GRATE : BLUE_LAMP);
                    if (y != 12) {
                        box(48, y + 5, z, 50, y + 5, z, FROST);
                        if ((z & 16) != 0) set(49, y + 5, z, LAMP);
                    }
                }
            }
            for (int z = first(-840, 96, t.z0 - 19); z <= Math.min(-456, t.z1 + 19); z += 96) {
                stationBay(z);
            }
            if (near(0, -610, 31, -400)) winterCourt();
        }
        stationShell();
    }

    private void well(int a, int b, int n, int s, int y) {
        if (!near(Math.max(0, a - 1), n - 1, b + 1, s + 1)) return;
        box(a, y, n, b, y, s, AIR);
        if (a > 0) box(a - 1, y + 1, n, a - 1, y + 1, s, AZURE);
        box(b + 1, y + 1, n, b + 1, y + 1, s, AZURE);
        box(a, y + 1, n - 1, b, y + 1, n - 1, FROST);
        box(a, y + 1, s + 1, b, y + 1, s + 1, FROST);
        for (int z = first(n, 8, t.z0); z <= Math.min(s, t.z1); z += 8) {
            if (a > 0) set(a - 1, y + 1, z, METAL);
            set(b + 1, y + 1, z, METAL);
        }
    }

    private void stationBay(int z) {
        // Paired stairs leave the outside aisle free. The inner set serves the slow train
        // directly, so changing platforms does not require a trip to the end of the hall.
        stair(43, 0, z - 12, 1, 2);
        stair(43, 6, z + 7, 1, 2);
        if (z < -600) {
            stair(21, 0, z + 12, -1, 2);
            stair(21, 6, z - 7, -1, 2);
            if (near(11, z - 18, 27, z + 18)) {
                for (int y = 0; y <= 12; y += 6) {
                    for (int d = -1; d <= 1; d += 2) {
                        boolean hatch = side < 0 && z == -744 && d < 0 && y == 0;
                        seats(14, y, z + d * 15, hatch ? 2 : 3);
                        if (!hatch) seats(26, y, z + d * 10, 3);
                    }
                    counter(22, y, z, y == 6 ? PALE : ICE);
                }
            }
        }
        if (side < 0 && z == -744 && near(3, -756, 33, -754)) {
            box(3, 1, -756, 33, 1, -754, METAL);
            box(3, 1, -755, 33, 1, -755, BLACK);
            box(7, 1, -755, 11, 1, -755, GRATE);
            box(17, 1, -756, 19, 1, -756, RUST);
            box(24, 1, -754, 27, 1, -754, XPIPE);
            set(29, 2, -755, SLAB);
            set(30, 2, -755, MUD);
        }
        if (near(31, z - 18, 37, z + 18)) {
            if (z > -600) {
                for (int y = 0; y <= 12; y += 6) {
                    if (y == 6) counter(35, y, z, WOOD);
                    else {
                        seats(34, y, z - 8, 5);
                        seats(34, y, z + 8, 5);
                    }
                }
            } else {
                // Dust-filled, dismantled baggage conveyors under the long light wells.
                box(32, 1, z - 17, 36, 1, z + 17, METAL);
                box(33, 1, z - 16, 35, 1, z + 16, BLACK);
                box(34, 2, z - 13, 34, 2, z + 13, STEEL);
                for (int k = -12; k <= 12; k += 4) {
                    set(34, 2, z + k, patina(k, z) < 60 ? RUST : GRATE);
                    if (k % 8 == 0) set(33, 2, z + k, SLAB);
                }
            }
        }
    }

    private void seats(int u, int y, int z, int radius) {
        if (!near(u - 1, z - radius, u + 1, z + radius)) return;
        box(u, y + 1, z - radius, u, y + 1, z + radius, STEEL);
        for (int i = -radius; i <= radius; i++) {
            if ((i + radius) % 4 == 3) {
                set(u, y + 1, z + i, METAL);
                continue;
            }
            if (patina(u + y, z + i) > 34) set(u - 1, y + 1, z + i, SLAB);
            if (patina(u - y, z - i) > 25) set(u + 1, y + 1, z + i, SLAB);
        }
    }

    private void counter(int u, int y, int z, PortBlock band) {
        if (!near(u - 2, z - 3, u + 2, z + 3)) return;
        box(u - 2, y + 1, z - 3, u - 2, y + 1, z + 3, band);
        box(u - 2, y + 1, z - 3, u + 2, y + 1, z - 3, METAL);
        box(u - 2, y + 1, z + 3, u + 2, y + 1, z + 3, METAL);
        box(u + 2, y + 1, z - 2, u + 2, y + 2, z, STEEL);
        set(u + 2, y + 3, z - 1, GRATE);
        set(u - 2, y + 2, z + 1, NIGHT);
        set(u - 2, y + 2, z - 2, SLAB);
        set(u, y + 1, z - 1, WOOD);
        for (int d = -1; d <= 1; d += 2)
            box(u - 1, y + 2, z + 3 * d, u - 1, y + 3, z + 3 * d, BAR);
        box(u - 2, y + 4, z - 3, u + 1, y + 4, z + 3, WHITE);
        box(u - 2, y + 4, z - 2, u - 2, y + 4, z + 2, band);
        set(u, y + 4, z, LAMP);
    }

    private void stationShell() {
        for (int z = Math.max(-870, t.z0); z <= Math.min(-398, t.z1); ++z) {
            int phase = Math.floorMod(z + 852, 24);
            boolean arch = phase <= 1, end = z == -864 || z == -400;
            boolean rim = z <= -868 || z >= -399;
            for (int u = lo; u <= Math.min(61, hi); ++u) {
                int h = vault(u, z);
                boolean glass = u < 5 || (u >= 26 && u <= 30) || (u >= 48 && u <= 49);
                boolean rib = arch || rim || u >= 60;
                int dx = u - 33, dz = z + (side > 0 ? 763 : 473);
                int split = 3 * dx * dx + dz * dz + patina(u, z) / 6;
                if (rib || split > 139) {
                    PortBlock skin = glass ? AZURE : u % 9 == 0 ? LIGHT : WHITE;
                    if (split < 212) skin = patina(u, z) < 85 ? RUST : GRATE;
                    set(u, h, z, rib ? WHITE : skin);
                    if (!glass || rib) set(u, h - 1, z, rib ? METAL : LIGHT);
                    if (glass && !rib && vault(u - 1, z) > h) set(u, h + 1, z, FROST);
                }
                if (arch) {
                    int tie = 22 + (56 - u) * (56 - u) / 224;
                    box(u, tie, z, u, tie + 1, z, WHITE);
                    box(u, h - 3, z, u, h - 2, z, STEEL);
                    if (u % 7 == 0 || u == 60) box(u, tie + 2, z, u, h - 3, z, METAL);
                    if (phase == 0 && u % 14 == 0) set(u, tie - 1, z, patina(u, z) < 70 ? METAL : LAMP);
                }
                if (end && u <= 56) {
                    int base = z == -400 && u < 17 ? 6 : z == -864 && u < 13 ? 18 : 1;
                    box(u, base, z, u, h - 2, z, u % 6 == 0 ? WHITE : TINT);
                    for (int y = 6; y < h - 1; y += 6)
                        if (y >= base) set(u, y, z, METAL);
                    if (z == -864 && u < 13) {
                        set(u, 7, z, AZURE);
                        if (u < 5 || u > 11) set(u, 13, z, WHITE);
                    }
                    if (z == -400 && u >= 34 && u <= 49) box(u, 1, z, u, 5, z, AIR);
                }
            }
            // The last diagonal branch of the footing reaches four metres inboard.
            if (z < -864 || z > -400 || hi < 48) continue;
            if (arch) {
                box(52, 0, z, 55, 2, z, SLATE);
                box(53, 3, z, 54, 21, z, WHITE);
                box(52, 17, z, 55, 22, z, METAL);
                for (int k = 0; k < 5; k++)
                    box(52 - k, 18 + k, z, 53 - k, 19 + k, z, WHITE);
            }
            int h = vault(56, z);
            box(56, 1, z, 56, h - 2, z, z % 6 == 0 ? WHITE : AZURE);
            for (int y = 0; y <= 12; y += 6) {
                set(56, y, z, STEEL);
                if (portal(z) && !(y == 6 && Math.abs(z + 600) <= 9))
                    box(56, y + 1, z, 56, y + 5, z, AIR);
            }
            if (z % 6 == 0) box(57, 19, z, 57, h - 2, z, METAL);
            box(56, 18, z, 56, 18, z, line);
        }
    }

    private void winterCourt() {
        floor(0, -610, 12, -400, SMOOTH);
        floor(9, -610, 9, -400, ICE);
        floor(12, -610, 12, -400, STEEL);
        for (int z = first(-608, 16, t.z0); z <= Math.min(-400, t.z1); z += 16)
            set(9, 0, z, BLUE_LAMP);
        for (int z = Math.max(t.z0, -580); z <= Math.min(t.z1, -425); z++) {
            int dz = z < -504 ? z + 552 : z + 452;
            for (int u = lo; u <= Math.min(28, hi); u++) {
                int r = (int) Math.round(Math.sqrt(u * u + dz * dz));
                if (r == 12 || r == 22 || r == 25) set(u, 0, z, r == 22 ? ICE : STEEL);
                if (u > 12 && r > 15 && r < 21 && Math.abs(dz) > 4) {
                    int h = 1 + (r == 18 && patina(u / 3, z / 3) < 84 ? 1 : 0);
                    box(u, 1, z, u, h, z, h == 1 ? ROCK : SLATE);
                }
            }
        }
        // A broken, suspended lunar astrolabe. The second hoop is tipped in depth.
        if (!near(0, -561, 16, -543)) return;
        for (int u = lo; u <= Math.min(15, hi); u++) {
            for (int y = 7; y <= 37; ++y) {
                int dy = y - 22, r2 = dy * dy + u * u;
                if (r2 >= 181 && r2 <= 236 && !(side < 0 && dy < -4 && dy > -10)) {
                    box(u, y, -553, u, y, -551, r2 >= 213 ? WHITE : STEEL);
                    if (u % 6 == 0) set(u, y, -550, ICE);
                }
                if (r2 <= 30) box(u, y, -553, u, y, -551, r2 > 20 ? FROST : ICE);
            }
            int depth = (int) Math.round(Math.sqrt(225 - u * u) * 0.46);
            int h = 22 + (u * side) / 3;
            for (int d = -1; d <= 1; d += 2) {
                int z = -552 + d * depth;
                box(u, h, z - 1, u, h, z + 1, d > 0 ? METAL : PALE);
            }
        }
        box(6, 35, -552, 6, vault(6, -552), -552, BAR);
        box(12, 31, -552, 12, vault(12, -552), -552, PIPE);
        set(0, 22, -550, BLUE_LAMP);
    }

    private void kerb() {
        for (int y = 0; y <= 12; y += 6) {
            box(176, y, -800, 215, y, -400, SMOOTH);
            box(176, y, -800, 176, y, -400, STEEL);
            box(182, y, -800, 182, y, -400, y == 0 ? WHITE : ICE);
            box(198, y, -800, 198, y, -400, WHITE);
            box(211, y, -800, 211, y, -400, line);
            if (y != 0) {
                box(176, y + 1, -800, 176, y + 1, -400, AZURE);
                for (int d = -1; d <= 1; d += 2) {
                    int z = -600 + d * 200;
                    box(176, y + 1, z, 182, y + 1, z, WHITE);
                    box(198, y + 1, z, 215, y + 1, z, WHITE);
                }
                box(215, y + 1, -800, 215, y + 1, -400, FROST);
            }
            for (int z = Math.max(-800, t.z0); z <= Math.min(-400, t.z1); ++z) {
                roadRow(190, y, z, false, false);
                if (portal(z)) {
                    int d = Math.abs(Math.floorMod(z + 648, 96) - 48);
                    if (d <= 5 && d % 2 == 0) box(183, y, z, 197, y, z, WHITE);
                    if (d == 7) box(198, y, z, 215, y, z, y == 6 ? ICE : line);
                    if (d <= 7) set(215, y + 1, z, AIR);
                    if (d <= 8 && !(y == 6 && Math.abs(z + 600) <= 9)) set(176, y + 1, z, AIR);
                } else if (z % 12 == 0) {
                    set(198, y + 1, z, METAL);
                    set(198, y + 2, z, patina(y, z) < 60 ? AMBER : WHITE);
                }
            }
            for (int z = first(-792, 24, t.z0 - 3); z <= Math.min(-408, t.z1 + 3); z += 24) {
                if (!portal(z)) seats(203, y, z, 3);
                if (y != 12) {
                    box(188, y + 5, z, 192, y + 5, z, METAL);
                    set(190, y + 5, z, patina(y, z) < 58 ? GRATE : LAMP);
                }
                set(211, y, z, BLUE_LAMP);
            }
        }
        for (int z = -696; z <= -504; z += 96) {
            for (int d = -1; d <= 1; d += 2) {
                stair(207, 0, z + 29 * d, -d, 2);
                stair(207, 6, z + 20 * d, -d, 2);
            }
        }
        for (int z = first(-780, 24, t.z0 - 1); z <= Math.min(-420, t.z1 + 1); z += 24) {
            for (int u = 180; u <= 201; u += 21) {
                box(u, 0, z - 1, u, 18, z + 1, STEEL);
                box(u - 1, 0, z, u + 1, 2, z, SLATE);
                for (int y = 4; y <= 16; y += 6) {
                    box(u - 1, y, z, u + 1, y, z, METAL);
                    box(u - 2, y + 1, z, u + 2, y + 1, z, LIGHT);
                }
                box(u - 2, 18, z, u + 2, 19, z, WHITE);
            }
        }
        for (int u = Math.max(lo, 176); u <= hi; ++u) {
            int h = 20 + (u - 191) * (u - 191) / 95;
            boolean light = Math.abs(u - 190) <= 2 || u == 209;
            box(u, h, -800, u, h, -400, light ? AZURE : u == 176 ? line : WHITE);
            for (int z = first(-780, 24, t.z0); z <= Math.min(-420, t.z1); z += 24) {
                box(u, 19, z, u, h - 1, z, METAL);
                if (u == 187 || u == 206) set(u, 18, z, LAMP);
            }
        }
        if (near(193, -781, 197, -415)) {
            bus(195, 0, side > 0 ? -770 : -657, line);
            bus(195, 6, side > 0 ? -567 : -470, WHITE);
            vehicle(195, 12, -745, side > 0 ? WHITE : ICE);
            vehicle(195, 12, -553, LIGHT);
            vehicle(195, 6, -633, PALE);
        }
    }

    // Two through arrivals galleries carry open upper walks. Between them the high
    // departure bridge has a clear ground-floor view into the check-in rotunda.
    private void crossing(int z) {
        boolean middle = z == -600;
        floor(55, z - 8, 70, z + 8, SMOOTH);
        floor(86, z - 8, middle ? 103 : 175, z + 8, SMOOTH);
        if (near(71, z - 5, 85, z + 5)) {
            for (int d = -4; d <= 4; d += 2) floor(71, z + d, 85, z + d, WHITE);
        }
        if (middle) {
            floor(161, z - 8, 175, z + 8, SMOOTH);
            box(104, 12, z, 160, 12, z, line);
            bridge(56, 103, z, true);
            bridge(161, 176, z, true);
        } else {
            bridge(56, 176, z, false);
        }
    }

    private void bridge(int a, int b, int z, boolean middle) {
        if (!near(a, z - 9, b, z + 9)) return;
        for (int y = middle ? 12 : 6; y <= 12; y += 6) {
            box(a, y, z - 9, b, y, z + 9, SMOOTH);
            box(a, y, z - 6, b, y, z - 6, ICE);
            box(a, y, z + 6, b, y, z + 6, ICE);
            box(a, y, z, b, y, z, y == 6 ? ICE : line);
            for (int d = -1; d <= 1; d += 2) {
                int edge = z + d * 9;
                box(a, y, edge, b, y, edge, STEEL);
                box(a, y + 1, edge, b, y + 1, edge, METAL);
                if (y == 6) box(a, 8, edge, b, 11, edge, AZURE);
                if (middle) box(a, 14, edge, b, 18, edge, TINT);
                if (!middle) {
                    box(125, y + 1, edge, 139, y + 4, edge, AIR);
                    box(124, y + 5, edge, 140, y + 5, edge, WHITE);
                }
            }
        }
        for (int u = first(60, 8, lo - 2); u <= Math.min(172, hi + 2); u += 8) {
            if (u < a || u > b) continue;
            for (int d = -1; d <= 1; d += 2) {
                int edge = z + 9 * d;
                if (u < 125 || u > 139) {
                    box(u, middle ? 12 : 6, edge, u, 18, edge, WHITE);
                    if (u % 16 == 12) set(u, 13, edge, BLUE_LAMP);
                }
                if (u == 60 || u == 92 || u == 116 || u == 148 || u == 172) {
                    box(u - 1, 0, edge, u + 1, 1, edge, SLATE);
                    box(u, 2, edge, u, middle ? 11 : 5, edge, METAL);
                    int h = middle ? 11 : 5;
                    box(u - 2, h, edge, u + 2, h, edge, STEEL);
                }
            }
        }
        for (int u = Math.max(lo, a); u <= Math.min(b, hi); u++) {
            boolean rib = Math.floorMod(u - 60, 8) == 0;
            for (int dz = -9; dz <= 9; dz++) {
                if (z + dz < t.z0 || z + dz > t.z1) continue;
                int h = 19 + (middle ? 5 : 3) * (81 - dz * dz) / 81;
                if (rib) box(u, 18, z + dz, u, h, z + dz, METAL);
                else set(u, h, z + dz, Math.abs(dz) <= 2 ? FROST : WHITE);
                if (rib && dz == 0) set(u, 18, z, patina(u, z) > 65 ? LAMP : GRATE);
            }
        }
    }

    private void bus(int u, int y, int z, PortBlock body) {
        if (!near(u - 2, z, u + 2, z + 13)) return;
        box(u - 1, y + 1, z + 1, u + 1, y + 1, z + 12, body);
        box(u - 1, y + 2, z, u + 1, y + 3, z + 13, NIGHT);
        box(u, y + 2, z + 1, u, y + 3, z + 12, AIR);
        box(u - 1, y + 4, z + 1, u + 1, y + 4, z + 12, WHITE);
        box(u - 1, y + 1, z, u + 1, y + 1, z, METAL);
        box(u - 1, y + 1, z + 13, u + 1, y + 1, z + 13, body);
        for (int d = -1; d <= 1; d += 2) {
            set(u + d, y + 1, z + 3, BLACK);
            set(u + d, y + 1, z + 10, BLACK);
            set(u + d, y + 1, z, FROST);
            set(u + d, y + 1, z + 13, RED);
            box(u + d, y + 2, z + 5, u + d, y + 3, z + 5, WHITE);
        }
        box(u, y + 2, z + 12, u, y + 2, z + 12, WOOD);
        int door = u == 29 ? -1 : 1; // shuttle bays face the central promenade
        for (int k = 1; k <= 7; k += 6) {
            box(u + door, y + 2, z + k, u + door, y + 3, z + k + 1, AIR);
            box(u + 2 * door, y + 1, z + k, u + 2 * door, y + 1, z + k + 1, SLAB);
        }
    }

    private void vehicle(int u, int y, int z, PortBlock body) {
        if (!near(u - 1, z, u + 1, z + 5)) return;
        box(u - 1, y + 1, z, u + 1, y + 1, z + 5, body);
        box(u - 1, y + 2, z + 1, u + 1, y + 2, z + 4, TINT);
        box(u - 1, y + 3, z + 2, u + 1, y + 3, z + 3, SLAB);
        for (int d = -1; d <= 1; d += 2) {
            set(u + d, y + 1, z + 1, BLACK);
            set(u + d, y + 1, z + 4, BLACK);
            set(u + d, y + 1, z, FROST);
            set(u + d, y + 2, z + 3, body);
        }
    }

    // Four park decks. The public spine through the garages is at u=132. Drivers
    // use the outside cross aisles to return to the foot of the next 1:8 ramp.
    private void garage(int c) {
        int dir = c < -600 ? 1 : -1;
        int entry = c - 34 * dir;
        if (near(78, entry - 6, 111, entry + 6)) {
            floor(78, entry - 6, 111, entry + 6, GRAY);
            floor(78, entry - 5, 111, entry - 5, WHITE);
            floor(78, entry + 5, 111, entry + 5, WHITE);
            floor(78, entry, 111, entry, YELLOW);
        }
        if (!near(96, c - 44, 170, c + 44)) return;
        for (int y = 0; y <= 18; y += 6) {
            box(96, y, c - 44, 170, y, c + 44, TILE);
            box(128, y, c - 44, 136, y, c + 44, SMOOTH);
            box(128, y, c - 44, 128, y, c + 44, line);
            box(136, y, c - 44, 136, y, c + 44, ICE);
            for (int d = -1; d <= 1; d += 2) {
                int u = 133 + 37 * d;
                int z = c + 44 * d;
                box(u, y, c - 44, u, y, c + 44, WHITE);
                box(u, y + 1, c - 44, u, y + 1, c + 44, METAL);
                box(96, y, z, 170, y, z, WHITE);
                box(96, y + 1, z, 170, y + 1, z, y == 18 ? LIGHT : STEEL);
                if (y < 18) {
                    if (d == dir) box(125, y + 1, z, 139, y + 1, z, AIR);
                    box(u, y + 4, c - 44, u, y + 4, c + 44, d < 0 ? ICE : LIGHT);
                    box(u, y + 5, c - 44, u, y + 5, c + 44, LIGHT);
                }
            }
            if (y == 0) {
                box(96, 1, entry - 5, 96, 4, entry + 5, AIR);
                floor(96, entry - 5, 110, entry + 5, GRAY);
                floor(96, entry, 110, entry, YELLOW);
                box(96, 5, entry - 6, 99, 5, entry + 6, WHITE);
                box(97, 1, entry + 6, 100, 3, entry + 8, TINT);
                box(97, 4, entry + 6, 100, 4, entry + 8, METAL);
            }
            for (int u = 118; u <= 154; u += 18) {
                if (!near(u, c - 28, u + 8, c + 28)) continue;
                for (int z = first(c - 28, 4, t.z0 - 4); z <= Math.min(c + 28, t.z1); z += 4) {
                    box(u, y, z, u + 7, y, z, LIGHT);
                    if (z == c + 28) continue;
                    int wear = patina(u + y * 19, z);
                    if (wear < 46) parked(u + 1, y, z + 2, wear);
                    else if (wear < 59) box(u + 6, y + 1, z + 1, u + 6, y + 1, z + 3, SLAB);
                }
            }
            for (int z = first(c - 40, 8, t.z0 - 1); z <= Math.min(c + 40, t.z1 + 1); z += 8) {
                if (y < 18) {
                    for (int u = 96; u <= 170; u += 74) {
                        if (y == 0 && u == 96 && Math.abs(z - entry) < 6) continue;
                        box(u, y + 1, z, u, y + 5, z, METAL);
                        set(u, y + 2, z, y == 6 ? ICE : WHITE);
                    }
                    if ((z - c) % 16 == 0) {
                        for (int u = 127; u <= 145; u += 18) {
                            box(u, y + 1, z, u, y + 5, z, LIGHT);
                            set(u, y + 2, z, line);
                            box(u - 2, y + 5, z, u + 2, y + 5, z, METAL);
                        }
                        set(132, y + 5, z, patina(132 + y, z) < 80 ? GRATE : LAMP);
                    }
                }
                set(128, y, z, z == c ? BLUE_LAMP : FROST);
            }
        }
        if (near(100, c - 25, 110, c + 24)) {
            for (int z = Math.max(t.z0, c - 24); z <= Math.min(t.z1, c + 23); z++) {
                int rise = (z - c + 24) / 8 + 1;
                for (int y = 0; y < 18; y += 6) {
                    int h = y + rise;
                    if (rise < 6) box(101, y + 6, z, 109, y + 6, z, AIR);
                    box(101, h, z, 109, h, z, GRAY);
                    set(105, h, z, YELLOW);
                    set(101, h + 1, z, LIGHT);
                    set(109, h + 1, z, LIGHT);
                }
            }
            for (int y = 6; y <= 18; y += 6) {
                box(100, y + 1, c - 24, 100, y + 1, c + 23, WHITE);
                box(110, y + 1, c - 24, 110, y + 1, c + 23, WHITE);
            }
            box(101, 19, c - 25, 109, 19, c - 25, LIGHT);
        }
        for (int d = -1; d <= 1; d += 2) {
            int z = c + 35 * d;
            for (int y = 0; y < 18; y += 6)
                stair(166, y, z - (y * 2 + 3) * d, -d, 1);
            if (near(162, z, 169, z - d * 36)) {
                box(162, 23, z, 169, 23, z - d * 36, WHITE);
                box(165, 23, z, 167, 23, z - d * 36, AZURE);
                for (int k = 0; k <= 36; k += 12) {
                    box(169, 19, z - d * k, 169, 22, z - d * k, METAL);
                    box(162, 22, z - d * k, 169, 22, z - d * k, LIGHT);
                }
            }
        }
    }

    private void parked(int u, int y, int z, int wear) {
        PortBlock skin = wear < 10 ? ICE : wear < 23 ? LIGHT : wear < 31 ? WHITE : STEEL;
        box(u, y + 1, z - 1, u + 5, y + 1, z + 1, skin);
        box(u + 1, y + 2, z - 1, u + 4, y + 2, z + 1, wear == 0 ? GRATE : NIGHT);
        if (wear != 0) box(u + 2, y + 3, z - 1, u + 3, y + 3, z + 1, SLAB);
        for (int d = -1; d <= 1; d += 2) {
            set(u + 1, y + 1, z + d, BLACK);
            set(u + 4, y + 1, z + d, BLACK);
            set(u, y + 1, z + d, FROST);
            set(u + 3, y + 2, z + d, skin);
        }
    }

    // Two different-height hotels share the transfer spine. The narrower upper drum
    // steps back behind a balustrade. Each room module faces the window ribbon.
    private void hotel() {
        int lounge = side < 0 ? 54 : 48;
        if (near(85, -656, 175, -544)) {
            floor(86, -654, 103, -546, TILE);
            floor(161, -654, 175, -546, TILE);
            floor(85, -638, 103, -622, GRAY);
            floor(85, -578, 103, -562, GRAY);
            floor(90, -638, 100, -562, GRAY);
            floor(95, -631, 95, -569, WHITE);
            for (int z = first(-648, 16, t.z0 - 4); z <= Math.min(-552, t.z1 + 4); z += 16) {
                if (Math.abs(z + 600) <= 9) continue;
                seats(170, 0, z, 4);
                if (Math.abs(z + 600) > 16) {
                    box(101, 1, z, 101, 5, z, STEEL);
                    box(98, 5, z, 103, 5, z, WHITE);
                }
            }
            box(98, 6, -652, 103, 6, -548, WHITE);
            box(99, 6, -652, 100, 6, -548, AZURE);
            vehicle(98, 0, -619, ICE);
        }
        for (int d = -1; d <= 1; d += 2) {
            int a = -600 + d * 76, b = -600 + d * 86;
            if (!near(124, a, 140, b)) continue;
            for (int y = 0; y <= 12; y += 6) {
                box(124, y, a, 140, y, b, SMOOTH);
                box(132, y, a, 132, y, b, ICE);
                for (int u = 124; u <= 140; u += 16) {
                    box(u, y + 1, a, u, y + 1, b, METAL);
                    if (y < 12) box(u, y + 2, a, u, y + 5, b, AZURE);
                }
            }
            box(124, 18, a, 140, 18, b, WHITE);
            box(130, 18, a, 134, 18, b, FROST);
            for (int u = 124; u <= 140; u += 16) {
                box(u, 0, a + d * 6, u, 17, a + d * 6, WHITE);
                box(u, 0, b, u, 17, b, STEEL);
            }
        }
        if (!near(104, -676, 160, -524)) return;
        for (int z = Math.max(-676, t.z0); z <= Math.min(-524, t.z1); ++z) {
            int dz = Math.abs(z + 600);
            int w = halfHotel(dz, false);
            box(132 - w, 18, z, 132 + w, 18, z, SMOOTH);
            for (int y = 0; y < 18; y += 6) hotelRow(z, dz, y, false);
            for (int d = -1; d <= 1; d += 2) {
                int e = 132 + w * d;
                int inner = dz == 76 ? 132 : 132 + halfHotel(dz + 1, false) * d;
                box(e, 19, z, inner, 19, z, AZURE);
            }
            if (dz > 68) continue;
            for (int y = 18; y <= lounge; y += 6) hotelRow(z, dz, y, true);
            int r = halfHotel(dz, true);
            box(132 - r, lounge + 6, z, 132 + r, lounge + 6, z, WHITE);
            for (int u = Math.max(lo, 132 - r); u <= Math.min(hi, 132 + r); u++) {
                int dx = u - 132;
                int rr = dx * dx + Math.max(0, dz - 50) * Math.max(0, dz - 50);
                if (rr > 360) continue;
                int h = lounge + 7 + (360 - rr) / 90;
                boolean rib = z % 8 == 0 || dx == 0;
                if (rib) box(u, lounge + 6, z, u, h, z, METAL);
                else box(u, lounge + 6, z, u, h, z, Math.abs(dx) <= 5 ? AZURE : LIGHT);
            }
        }
        if (near(108, -663, 156, -537)) {
            lobby();
            for (int y = 18; y < lounge; y += 6) {
                for (int d = -1; d <= 1; d += 2) {
                    if (!near(132 + 4 * d, -636, 132 + 21 * d, -564)) continue;
                    for (int z = first(-632, 8, t.z0 - 8); z <= Math.min(-576, t.z1); z += 8) {
                        suite(d, y, z);
                    }
                    box(132 + 4 * d, y, -636, 132 + 4 * d, y, -564, WOOD);
                }
                for (int z = first(-628, 16, t.z0); z <= Math.min(-572, t.z1); z += 16)
                    set(132, y + 5, z, patina(y, z) < 44 ? GRATE : LAMP);
            }
            for (int d = -1; d <= 1; d += 2) {
                int c = -600 + d * 44;
                if (!near(109, c - 19, 155, c + 19)) continue;
                for (int y = 0; y < lounge; y += 6) {
                    boolean out = y % 12 == 0;
                    int dir = out ? d : -d;
                    stair(out ? 125 : 139, y, c - dir * 3, dir, 1);
                    if (y >= 18) {
                        seats(132, y, c + d * 13, 3);
                        box(119, y + 1, c, 119, y + 4, c, STEEL);
                        box(145, y + 1, c, 145, y + 4, c, STEEL);
                        set(119, y + 5, c, LAMP);
                        set(145, y + 5, c, FROST);
                    }
                }
                // An outer door opens onto the setback terrace at the first guest floor.
                box(132 + d * 22, 19, c - 2, 132 + d * 23, 22, c + 2, AIR);
            }
            dining(lounge, true);
        }
    }

    private static int halfHotel(int d, boolean tower) {
        int r = tower ? 18 : 20;
        int end = Math.max(0, d - (tower ? 50 : 56));
        return (tower ? 4 : 8) + (int) Math.round(Math.sqrt(r * r - end * end));
    }

    private void hotelRow(int z, int dz, int y, boolean tower) {
        int w = halfHotel(dz, tower);
        int w2 = dz == (tower ? 68 : 76) ? 0 : halfHotel(dz + 1, tower);
        box(132 - w, y, z, 132 + w, y, z, tower ? PALE : SMOOTH);
        for (int d = -1; d <= 1; d += 2) {
            int u = 132 + d * w, end = 132 + d * w2;
            boolean mullion = z % (tower ? 8 : 6) == 0 || w2 != w && dz % 4 == 1;
            boolean loss = tower && patina(u + y * 17, z / 2) < 12;
            if (!tower && (dz == 76 || (dz <= 8 && y != 6))) continue;
            box(u, y + 1, z, end, y + 1, z, tower ? WHITE : SLATE);
            box(u, y + 2, z, end, y + 4, z, mullion ? WHITE : loss ? GRATE : tower ? TINT : AZURE);
            box(u, y + 5, z, end, y + 5, z, tower ? ICE : STEEL);
            if (tower) {
                box(u + d, y, z, end + d, y, z, y % 12 == 0 ? WHITE : LIGHT);
                if (mullion) box(u + d, y + 1, z, u + d, y + 4, z, METAL);
            } else if (dz >= 26 && dz <= 34 && y == 0) {
                box(u, 1, z, end, 4, z, AIR);
            }
        }
    }

    private void lobby() {
        well(118, 146, -608, -592, 6);
        for (int d = -1; d <= 1; d += 2) {
            for (int f = -1; f <= 1; f += 2) {
                int u = 132 + 18 * d, z = -600 + 18 * f;
                if (!near(u - 6, z - 8, u + 6, z + 8)) continue;
                box(u, 0, z, u, 17, z, WHITE);
                box(u - 1, 0, z - 1, u + 1, 1, z + 1, STEEL);
                box(u - 1, 16, z - 1, u + 1, 17, z + 1, METAL);
                seats(u + 4 * d, 0, z, 4);
                seats(u - 4 * d, 12, z, 4);
            }
            int z = -600 + 15 * d;
            box(124, 1, z, 140, 1, z, WOOD);
            box(124, 1, z + d, 140, 1, z + d, METAL);
            for (int u = 126; u <= 138; u += 4) {
                set(u, 2, z + d, NIGHT);
                set(u, 1, z + 3 * d, SLAB);
            }
            seats(113, 12, -600 + d * 36, 5);
            seats(151, 12, -600 + d * 36, 5);
            counter(114, 0, -600 + d * 40, ICE);
            counter(150, 0, -600 + d * 40, WOOD);
        }
        dining(6, false);
        for (int u = Math.max(lo, 120); u <= Math.min(hi, 144); ++u) {
            int dx = u - 132;
            for (int z = Math.max(t.z0, -611); z <= Math.min(t.z1, -589); z++) {
                int dz = z + 600, r = dx * dx + dz * dz;
                if (r >= 68 && r <= 92) set(u, 0, z, ICE);
                if (r < 32 && r >= 18) {
                    int bottom = 8 + Math.abs(dx) / 2;
                    box(u, bottom, z, u, 11, z, dx == 0 ? AMBER : GOLD);
                }
            }
        }
    }

    private void suite(int d, int y, int z) {
        int wall = 132 + 5 * d, back = 132 + 21 * d;
        int wear = patina(wall + y, z);
        box(wall, y + 1, z, back, y + 5, z, LIGHT);
        box(wall, y + 1, z + 8, back, y + 5, z + 8, LIGHT);
        box(wall, y + 1, z + 1, wall, y + 5, z + 7, wear < 46 ? LIGHT : WOOD);
        box(wall, y + 1, z + 1, wall, y + 3, z + 3, AIR);
        set(wall, y + 4, z + 2, ICE);
        box(wall + 4 * d, y + 1, z + 4, wall + 4 * d, y + 4, z + 7, FROST);
        box(wall + d, y + 1, z + 6, wall + 2 * d, y + 3, z + 7, WOOD);
        set(wall + 3 * d, y + 1, z + 5, SLAB);
        box(back - 9 * d, y, z + 2, back - 3 * d, y, z + 6, wear < 80 ? ICE : TILE);
        box(back - 8 * d, y + 1, z + 7, back - 4 * d, y + 2, z + 7, WOOD);
        box(back - 7 * d, y + 1, z + 4, back - 5 * d, y + 1, z + 6, wear < 12 ? GRATE : SLAB);
        box(back - 7 * d, y + 1, z + 6, back - 5 * d, y + 1, z + 6, WHITE);
        if (wear > 55) set(back - 4 * d, y + 3, z + 7, LAMP);
        box(back - 2 * d, y + 1, z + 1, back, y + 1, z + 2, WOOD);
        set(back - d, y + 2, z + 1, wear < 32 ? GRATE : NIGHT);
        set(back - d, y + 1, z + 3, SLAB);
    }

    private void dining(int y, boolean high) {
        for (int d = -1; d <= 1; d += 2) {
            int u = 132 + 16 * d;
            if (!near(u - 3, -634, u + 3, -566)) continue;
            for (int z = first(-630, 10, t.z0 - 3); z <= Math.min(-570, t.z1 + 3); z += 10) {
                if (!high && Math.abs(z + 600) < 14) continue;
                box(u - 1, y + 1, z, u + 1, y + 1, z, WOOD);
                for (int f = -1; f <= 1; f += 2)
                    box(u - 1, y + 1, z + 2 * f, u + 1, y + 1, z + 2 * f, SLAB);
                box(u, y + 4, z, u, y + 5, z, BAR);
                set(u, y + 3, z, patina(u, z) < 66 ? FROST : LAMP);
            }
        }
        if (high) {
            counter(129, y, -610, WOOD);
            counter(135, y, -590, PALE);
            seats(132, y, -652, 3);
            seats(132, y, -548, 3);
        }
    }

    // Passenger forecourt. Keep the centre clear even under the transverse hoops.
    // The south edge is an entirely flat interface to the original instance.
    private void shuttle() {
        if (near(0, -399, 26, SOUTH)) {
            floor(0, -399, 13, SOUTH, SMOOTH);
            floor(9, -399, 9, SOUTH, ICE);
            floor(12, -399, 12, SOUTH, STEEL);
            floor(13, -399, 26, -206, TILE);
            floor(26, -399, 26, -237, WHITE);
            for (int z = first(-392, 16, t.z0); z <= Math.min(SOUTH, t.z1); z += 16) {
                set(9, 0, z, patina(9, z) < 40 ? GRATE : BLUE_LAMP);
                floor(10, z, 12, z, LIGHT);
            }
            for (int z = first(-376, 32, t.z0 - 7); z <= Math.min(-248, t.z1 + 7); z += 32) {
                seats(20, 0, z, 5);
                box(16, 1, z - 4, 16, 2, z + 4, TINT);
                box(16, 3, z - 4, 16, 3, z + 4, METAL);
                set(16, 2, z, ICE);
                if (patina(20, z) < 52) {
                    box(16, 1, z + 2, 16, 2, z + 3, AIR);
                    set(17, 1, z + 4, SLAB);
                }
            }
        }
        if (near(26, -399, 86, -224)) {
            floor(27, -399, 41, -225, GRAY);
            floor(40, -399, 40, -225, WHITE);
            floor(28, -399, 28, -225, WHITE);
            floor(34, -399, 34, -225, YELLOW);
            for (int z = first(-396, 8, t.z0 - 2); z <= Math.min(-228, t.z1); z += 8) {
                floor(31, z, 31, z + 2, LIGHT);
                floor(37, z, 37, z + 2, LIGHT);
            }
            floor(34, -389, 78, -377, GRAY);
            floor(41, -388, 71, -388, WHITE);
            floor(41, -378, 71, -378, WHITE);
            floor(34, -383, 78, -383, YELLOW);
            floor(34, -237, 55, -225, GRAY);
            floor(41, -236, 49, -236, WHITE);
            floor(34, -231, 55, -231, YELLOW);
            bus(29, 0, side > 0 ? -368 : -337, line);
            bus(29, 0, side > 0 ? -275 : -303, side > 0 ? LIGHT : WHITE);
            for (int z = first(-361, 32, t.z0 - 1); z <= Math.min(-262, t.z1 + 1); z += 32) {
                box(42, 0, z - 1, 44, 1, z + 1, SLATE);
                box(43, 2, z, 43, 7, z, STEEL);
                box(39, 7, z, 42, 7, z, WHITE);
                set(39, 6, z, LAMP);
            }
        }
        if (near(0, -399, 31, -208)) {
            for (int z = Math.max(-399, t.z0); z <= Math.min(-208, t.z1); z++) {
                int d = Math.abs(Math.floorMod(z + 392, 32) - 16);
                int reach = 31 - d * d / 50;
                boolean frame = d == 16;
                for (int u = lo; u <= Math.min(hi, reach); u++) {
                    int h = 9 + (u - 16) * (u - 16) / 54 + (16 - d) / 7;
                    boolean strip = u <= 3 || u == 23 || u == 24;
                    if (frame) box(u, h - 2, z, u, h, z, METAL);
                    else if (d != 7 || u < 25) set(u, h, z, u == reach ? line : strip ? AZURE : WHITE);
                }
                if (!frame) continue;
                box(15, 0, z, 17, 1, z, SLATE);
                box(16, 2, z, 16, 7, z, WHITE);
                for (int k = 1; k <= 3; ++k) {
                    box(16 - k, k + 4, z, 16 + k, k + 4, z, METAL);
                }
                set(21, 6, z, patina(21, z) < 60 ? GRATE : LAMP);
            }
        }
        if (near(0, -207, 45, SOUTH)) {
            for (int z = Math.max(t.z0, -207); z <= Math.min(SOUTH, t.z1); z++) {
                int d = z + 174;
                for (int u = lo; u <= Math.min(45, hi); u++) {
                    int r = (int) Math.round(Math.sqrt(d * d + u * u));
                    if (r <= 34) {
                        if (r == 19 || r == 30 || r == 34) set(u, 0, z, r == 30 ? STEEL : ICE);
                        else if (u > 12) set(u, 0, z, r < 19 ? SMOOTH : TILE);
                        if (u > 16 && r >= 23 && r < 28 && Math.abs(d) > 5) {
                            set(u, 1, z, r == 23 ? SLAB : ROCK);
                            if (r >= 25 && patina(u / 4, z / 3) < 64) set(u, 2, z, SLATE);
                        }
                    }
                    if (Math.abs(d) <= 2 && u <= 21) {
                        int outer = (int) Math.sqrt(441 - u * u);
                        int inner = u < 18 ? (int) Math.sqrt(324 - u * u) : 0;
                        box(u, inner + 1, z, u, outer + 1, z, d == 0 ? STEEL : WHITE);
                        if (d == -2 && u % 6 == 0) set(u, outer + 1, z, AZURE);
                    }
                }
            }
            for (int z = first(-198, 16, t.z0 - 1); z <= Math.min(-134, t.z1 + 1); z += 16) {
                box(13, 0, z - 1, 14, 1, z + 1, METAL);
                set(13, 2, z, FROST);
                set(14, 2, z, LAMP);
            }
        }
    }
}
