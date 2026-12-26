package com.tonywww.slashblade_sendims.worldgen.mega.airport;

import static com.tonywww.slashblade_sendims.worldgen.mega.airport.PortBlock.*;

/** S1/S2. Inside either pier u = |x| increases towards the outer stands. */
final class MoonSatellite {
    private static final int NORTH = 800;
    private static final int SOUTH = 1579;
    private static final int HUB = 1190;

    private final PortTile t;
    private final int side;
    private final int u0;
    private final int u1;
    private final PortBlock stripe;
    private final PortBlock lens;
    private final PortBlock beacon;

    static void build(PortTile t) {
        if (!t.near(-540, NORTH, 540, SOUTH)) return;
        if (t.near(-399, HUB - 34, 399, HUB + 34)) bridge(t);
        if (t.near(-540, NORTH, -400, SOUTH)) new MoonSatellite(t, -1).pier();
        if (t.near(400, NORTH, 540, SOUTH)) new MoonSatellite(t, 1).pier();
    }

    private MoonSatellite(PortTile tile, int sign) {
        t = tile;
        side = sign;
        u0 = sign > 0 ? t.x0 : -t.x1;
        u1 = sign > 0 ? t.x1 : -t.x0;
        stripe = sign > 0 ? CYAN : PALE;
        lens = sign > 0 ? AQUA : GOLD;
        beacon = sign > 0 ? BLUE_LAMP : AMBER;
    }

    private boolean near(int a, int z, int b, int end) {
        return t.near(side * a, z, side * b, end);
    }

    private void box(int a, int y, int z, int b, int top, int end, PortBlock block) {
        t.box(side * a, y, z, side * b, top, end, block);
    }

    private void set(int u, int y, int z, PortBlock block) {
        t.set(side * u, y, z, block);
    }

    private void pad(int a, int z, int b, int end, PortBlock block) {
        t.pad(side * a, z, side * b, end, block);
    }

    // Sample by component rather than by tile. Damage and outages survive arbitrary slice offsets.
    private static int wear(long seed, int a, int b) {
        long h = seed ^ (a * 0x632BE59BD9B4E019L) ^ (b * 0x9E3779B97F4A7C15L);
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        return (int) ((h ^ (h >>> 27)) & 255);
    }

    private void pier() {
        int first = Math.max(t.z0, NORTH);
        int last = Math.min(t.z1, SOUTH);
        for (int z = first; z <= last; z++) {
            int in = inner(z);
            int out = 935 - in;
            if (u1 < in - 5 || u0 > out + 5) continue;
            decks(z, in, out);
            shell(z, in, out);
        }
        int frame = Math.max(820, Math.floorDiv(first + 18, 20) * 20);
        for (int z = frame; z <= Math.min(1560, last + 1); z += 20) {
            if (near(426, z - 1, 450, z + 1)) tree(438, z);
            if (near(485, z - 1, 509, z + 1)) tree(497, z);
            if (z % 40 == 0 && Math.abs(z - HUB) > 80 && near(461, z, 474, z)) {
                canopy(z);
            }
        }

        if (near(400, HUB - 80, 535, HUB + 80)) transfer();
        if (near(440, NORTH, 495, NORTH + 17)) endLounge(NORTH, 1);
        if (near(440, SOUTH - 17, 495, SOUTH)) endLounge(SOUTH, -1);
        if (near(420, 816, 515, 1563)) concourse();
        if (near(400, 803, 535, 1576)) gates();
        if (near(425, 838, 510, 1540)) stairs();
    }

    // Two 96 m piers flare to 136 m at the exchange. The last 24 m taper to a glazed bow.
    private static int inner(int z) {
        int tip = Math.max(0, 24 - Math.min(z - NORTH, SOUTH - z));
        int spread = Math.min(20, Math.max(0, 150 - Math.abs(z - HUB)) / 4);
        return 420 - spread + tip * tip / 24;
    }

    private void decks(int z, int in, int out) {
        int d = Math.abs(z - HUB);
        // The APM author owns the entire 7 x 26 floor opening, including foundation writes.
        if (z >= HUB && z <= HUB + 25) {
            pad(in, z, 476, z, TILE);
            pad(484, z, out, z, TILE);
        } else {
            pad(in, z, out, z, z % 20 == 0 ? ROCK : TILE);
        }
        if (in <= 442) {
            set(442, 0, z, GRATE);
            set(493, 0, z, GRATE);
        }
        box(461, 0, z, 474, 0, z, SMOOTH);
        set(462, 0, z, stripe);
        set(473, 0, z, stripe);

        // Arrivals overlook the train from both sides of the level crossing.
        if (d >= 9 && d <= 38) {
            box(in, 6, z, 450, 6, z, LIGHT);
            box(490, 6, z, out, 6, z, LIGHT);
            set(450, 7, z, FROST);
            set(490, 7, z, FROST);
        } else {
            box(in, 6, z, out, 6, z, LIGHT);
            box(462, 6, z, 473, 6, z, SMOOTH);
            if (d == 8 || d == 39) box(450, 7, z, 490, 7, z, FROST);
        }
        boolean upper = z >= 817 && z <= 1562;
        if (z % 20 == 10 && d > 38 && u1 >= 464 && u0 <= 471) {
            box(464, 5, z, 471, 5, z, LIGHT);
            set(468, 5, z, wear(t.seed, 468 * side, z) < 22 ? GRATE : LAMP);
            if (upper && d > 54) set(468, 12, z, beacon);
        }
        if (!upper) return;
        int edge = in + 14;
        int far = out - 14;
        // Two high transverse walks cross between the long balconies, under the oculus.
        if (d <= 53 && (d < 16 || d > 24)) {
            box(edge, 12, z, 444, 12, z, SMOOTH);
            box(491, 12, z, far, 12, z, SMOOTH);
            set(444, 13, z, AZURE);
            set(491, 13, z, AZURE);
        } else {
            box(edge, 12, z, far, 12, z, SMOOTH);
            if (d == 16 || d == 24 || d == 54) box(444, 13, z, 491, 13, z, AZURE);
        }
        if (d >= 16 && d <= 24) {
            box(400, 12, z, edge, 12, z, SMOOTH);
            if (d == 16 || d == 24) box(400, 13, z, edge, 13, z, AZURE);
        } else {
            set(edge, 13, z, FROST);
        }
        set(far, 13, z, FROST);
        if (z == 817 || z == 1562) box(edge, 13, z, far, 13, z, FROST);
        set(far, 11, z, STEEL);
        set(edge, 11, z, STEEL);
        for (int y = 6; y <= 12; y += 6) {
            // Paired continuous paths remain clear even beside the stair landings.
            set(440, y, z, stripe);
            set(495, y, z, stripe);
            if (y == 6 || d > 54) {
                set(446, y, z, TILE);
                if (d < 9 || d > 38) set(489, y, z, TILE);
            }
            if (z % 20 == 10) {
                set(440, y, z, beacon);
                set(495, y, z, beacon);
            }
        }
    }

    private static int crown(int z) {
        int d = Math.abs(z - HUB);
        int bow = Math.max(0, 28 - Math.min(z - NORTH, SOUTH - z));
        int wave = Math.abs(z % 40 - 20);
        return 34 + Math.max(0, 160 - d) / 12 + (d < 94 ? 2 : 0) + (d < 54 ? 3 : 0)
                + wave / 9 - bow / 5;
    }

    private static int fall(int a) {
        // Three lips with vertical clerestories, then a slight upturn at each outer gutter.
        return a / 5 + (a >= 12 ? 2 : 0) + (a >= 33 ? 2 : 0) + (a >= 54 ? 2 : 0)
                - (a % 21 >= 18 ? 1 : 0);
    }

    private static int roof(int u, int z) {
        return crown(z) - fall(Math.abs(u - 468));
    }

    private void shell(int z, int in, int out) {
        int eave = Math.max(400, in - 5);
        int peak = crown(z);
        int dz = Math.abs(z - HUB);
        int zDrop = peak - Math.min(crown(z - 1), crown(z + 1));
        int rib = z % 20;
        int scar = z - (side < 0 ? 934 : 1414);
        int pitch = Math.abs(z % 40 - 20);
        for (int u = Math.max(eave, u0); u <= Math.min(out + 5, u1); u++) {
            int a = Math.abs(u - 468);
            int y = peak - fall(a);
            int depth = Math.max(zDrop, Math.max(fall(a + 1), fall(a - 1)) - fall(a));
            boolean lip = u == eave || u == out + 5;
            boolean skylight = a <= 4 || (a >= 23 && a <= 29 && pitch < 15 - Math.abs(a - 26))
                    || (a <= 22 && dz <= 57 && 7 * a * a + dz * dz < 3280);
            boolean seam = a == 5 || a == 22 || a == 30 || a == 53 || rib == 0;
            int breach = Math.abs(scar) * 2 + Math.abs(u - 502 + scar / 2);
            if (breach > 6 || rib == 0) {
                PortBlock skin = WHITE;
                if (lip || seam) skin = METAL;
                else if (skylight) skin = (a % 8 == 0 || z % 10 == 0) ? FROST : AZURE;
                else if (a % 21 > 15 || z % 10 == 0) skin = LIGHT;
                if (breach <= 10) skin = wear(t.seed, side * u, z) < 96 ? RUST : STEEL;
                if (depth > 0) box(u, y - depth, z, u, y - 1, z, seam ? STEEL : AZURE);
                set(u, y, z, skin);
                if (lip) box(u, y - 2, z, u, y - 1, z, STEEL);
                if (a == 32 || a == 11) set(u, y + 1, z, SLAB);
            } else if (u == 500 || u == 504) {
                set(u, y - 1, z, ZPIPE);
                if (scar == 0) box(u, y - 6, z, u, y - 2, z, PIPE);
            }
            if (rib == 0) {
                // Open Warren truss: two continuous chords and alternating lattice diagonals.
                int tooth = Math.abs(Math.floorMod(u - 468, 8) - 4);
                box(u, y - 5 - Math.max(0, depth - 1), z, u, y - 4, z, STEEL);
                if (tooth == 0 || depth > 0 || lip) box(u, y - 4, z, u, y - 1, z, METAL);
                else box(u, y - tooth - 1, z, u, y - tooth, z, GRATE);
            }
            if (z == NORTH || z == SOUTH) bowWindow(u, y, z);
        }
        // Also close the reveals where the rounded nose steps in by two blocks per row.
        int back = Math.max(inner(z - 1), inner(z + 1));
        if (u0 <= Math.max(in, back)) curtain(in, Math.max(in, back), z, false);
        if (u1 >= 935 - Math.max(in, back)) curtain(out, 935 - Math.max(in, back), z, true);
    }

    private void curtain(int wall, int reveal, int z, boolean outside) {
        int y = roof(wall, z);
        int d = Math.abs(z - HUB);
        boolean link = !outside && d <= 24;
        boolean post = z % 5 == 0;
        PortBlock pane = post ? (z % 20 == 0 ? WHITE : STEEL) : AZURE;
        box(wall, 1, z, reveal, 5, z, post ? METAL : TINT);
        set(wall, 5, z, STEEL);
        set(wall, 6, z, METAL);
        if (link) {
            if (d <= 4) box(wall, 1, z, wall, 4, z, AIR);
            int head = Math.min(y, bridgeTop(399, d));
            box(wall, head, z, wall, y, z, pane);
            set(wall, head, z, STEEL);
            return;
        }
        box(wall, 7, z, reveal, y, z, pane);
        if (!post) {
            set(wall, 11, z, TINT);
            set(wall, 12, z, STEEL);
            if (y >= 26) set(wall, 19, z, FROST);
            set(wall, y - 2, z, NIGHT);
        }
        int bay = z % 40;
        int crack = Math.abs(z - (side < 0 ? 934 : 1414));
        if (bay >= 14 && bay <= 26 && wall > 400 && wall < 535 && (!outside || crack >= 5)) {
            int h = Math.min(y - 2, 13 + Math.abs(20 - bay));
            set(wall + (outside ? 1 : -1), h, z, METAL);
        }
        if (outside && crack < 5 && !post) {
            box(wall, 14 + crack, z, wall, 20, z, AIR);
            set(wall, 13 + crack, z, GRAY);
        }
    }

    private void tree(int c, int z) {
        int top = roof(c, z) - 5;
        box(c, 1, z, c, top, z, METAL);
        box(c - 1, 1, z, c + 1, 2, z, SLATE);
        box(c - 1, 7, z, c + 1, 8, z, WHITE);
        box(c - 1, 5, z, c + 1, 5, z, STEEL);
        box(c - 1, 11, z, c + 1, 11, z, METAL);
        set(c, 8, z, stripe);
        int start = Math.max(17, top - 9);
        for (int k = -1; k <= 1; k += 2) {
            box(c, 3, z + k, c, 5, z + k, STEEL);
            box(c, 9, z + k, c, 11, z + k, PIPE);
            int target = Math.max(17, roof(c + 12 * k, z) - 5);
            for (int i = 1; i <= 12; i++) {
                int u = c + k * i;
                int h = start + (target - start) * i / 12;
                box(u, h, z, u, h + 1, z, i > 10 ? STEEL : WHITE);
            }
        }
        if (wear(t.seed, c * side, z) > 63) {
            set(c, 4, z, beacon);
            set(c, 10, z, LAMP);
            set(c, 16, z, beacon);
        }
    }

    private void bowWindow(int u, int y, int z) {
        if (u < 444 || u > 491) return;
        int a = Math.abs(u - 468);
        box(u, 1, z, u, y, z, a % 6 == 0 ? STEEL : AZURE);
        set(u, 5, z, METAL);
        set(u, 6, z, STEEL);
        set(u, 12, z, WHITE);
        set(u, y - 3, z, METAL);
        if (a <= 4) box(u, 1, z, u, 4, z, AIR);
        if (a == 5) box(u, 1, z, u, 4, z, WHITE);
    }

    private void canopy(int z) {
        int h = 19 + (z % 80 == 0 ? 1 : 0);
        for (int k = -1; k <= 1; k += 2) {
            int u = k < 0 ? 462 : 473;
            box(u, h + 1, z, u, roof(u, z) - 5, z, BAR);
            box(u - 1, h, z, u + 1, h, z, METAL);
            set(u, h - 1, z, wear(t.seed, side * u, z) > 36 ? beacon : TINT);
        }
        box(464, h, z, 471, h, z, XPIPE);
        box(465, h - 1, z, 470, h - 1, z, lens);
    }

    // Visit just the stands whose waiting areas meet this slice. No sampling from adjacent tiles.
    private void gates() {
        if (u1 >= 498) {
            gateRow(829, 40, 19, 1);
            int first = Math.max(0, Math.floorDiv(t.z0 - 849 + 35, 40));
            for (int i = first; i < 18 && 849 + 40 * i <= t.z1 + 4; i++) {
                int z = 849 + 40 * i;
                if (near(499, z - 4, 535, z + 4)) groundExit(z);
            }
        }
        if (u0 <= 439) {
            gateRow(834, 48, 6, -1);
            gateRow(1310, 48, 6, -1);
        }
    }

    private void gateRow(int origin, int spacing, int count, int dir) {
        int first = Math.max(0, Math.floorDiv(t.z0 - 19 - origin + spacing - 1, spacing));
        for (int i = first; i < count && origin + spacing * i <= t.z1 + 19; i++) {
            int z = origin + spacing * i;
            int desk = dir > 0 ? 502 : 433;
            int nose = dir > 0 ? 535 : 400;
            int approach = dir > 0 ? 498 : 439;
            if (!near(approach, z - 19, nose, z + 19)) continue;
            if (near(approach, z - 8, nose, z + 8)) portal(desk, nose, dir, z);
            if (near(desk, z - 19, desk + 30 * dir, z + 19)) waiting(desk, dir, z, i);
            int bag = dir > 0 && Math.abs(z - HUB) < 62 ? 519 : desk + 5 * dir;
            if (near(bag - 5, z - 11, bag + 5, z + 11)) {
                if ((dir == 1) == (side > 0)) reclaim(bag, z);
                else sorting(bag, z);
            }
        }
    }

    private void portal(int desk, int nose, int dir, int z) {
        // Where the 48 m gate pitch meets a 20 m frame, straddle the queue with a lintel.
        if (dir < 0 && Math.abs(Math.floorMod(z + 10, 20) - 10) <= 3) {
            box(437, 7, z - 2, 439, 10, z + 2, AIR);
            box(438, 7, z - 4, 438, 10, z - 4, METAL);
            box(438, 7, z + 4, 438, 10, z + 4, METAL);
            box(438, 11, z - 4, 438, 11, z + 4, STEEL);
        }
        // The final cross-section always has a solid 5 m threshold and y=7..10 clear.
        for (int k = -3; k <= 3; k++) {
            int row = z + k;
            int wall = dir > 0 ? 935 - inner(row) : inner(row);
            int q = Math.abs(k);
            box(desk - dir * 3, 6, row, nose, 6, row, q == 2 ? stripe : SMOOTH);
            if (q == 3) {
                box(wall, 7, row, nose, 10, row, TINT);
                box(wall, 7, row, nose, 7, row, STEEL);
                box(wall, 7, row, wall, 10, row, WHITE);
                box(nose, 7, row, nose, 10, row, METAL);
                if (Math.abs(nose - wall) >= 9) {
                    int pier = nose - 5 * dir;
                    pad(pier - 1, row, pier + 1, row, SLATE);
                    box(pier, 1, row, pier, 5, row, STEEL);
                    box(pier - 1, 5, row, pier + 1, 5, row, METAL);
                    box(pier, 8, row, pier, 10, row, WHITE);
                }
            } else {
                box(wall - dir, 7, row, wall, 10, row, AIR);
                set(nose, 6, row, GRATE);
            }
            box(wall, 11, row, nose, 11, row, WHITE);
            set(nose, 11, row, q == 2 ? beacon : STEEL);
            if (Math.abs(nose - wall) > 5 && q == 0) {
                box(wall, 12, row, nose, 12, row, XPIPE);
                set(nose - 4 * dir, 11, row, LAMP);
            }
        }
        // Ticket readers, paired queue fences, a shuttered podium and an empty gate lightbox.
        for (int s = -1; s <= 1; s += 2) {
            int back = z + s * 3;
            box(desk, 7, back, desk, 10, back, METAL);
            box(desk, 8, back, desk, 9, back, lens);
            box(desk - dir * 3, 7, back, desk - dir, 7, back, GRAY);
            set(desk - dir * 3, 8, back, NIGHT);
            box(desk - dir * 2, 7, z + s * 6, desk + dir, 7, z + s * 6, AZURE);
            set(desk + dir, 8, z + s * 6, BAR);
        }
        box(desk, 11, z - 3, desk, 11, z + 3, STEEL);
        set(desk, 11, z, wear(t.seed, desk * side, z) > 81 ? beacon : GRAY);
        box(desk + dir * 2, 7, z - 8, desk + dir * 3, 7, z - 4, WHITE);
        box(desk + dir * 2, 8, z - 8, desk + dir * 2, 8, z - 4, TOP);
        set(desk + dir * 3, 8, z - 7, NIGHT);
    }

    private void groundExit(int z) {
        for (int k = -4; k <= 4; k++) {
            int row = z + k;
            int w = 935 - inner(row);
            int end = Math.min(535, w + 5);
            if (w < 535) pad(w + 1, row, 535, row, TILE);
            box(499, 0, row, 535, 0, row, Math.abs(k) == 3 ? YELLOW : ROCK);
            box(w, 5, row, end, 5, row, METAL);
            if (Math.abs(k) == 4) {
                box(w, 1, row, w, 4, row, STEEL);
                set(w, 3, row, AMBER);
            } else {
                box(w - 1, 1, row, w, 4, row, AIR);
                set(end, 5, row, k == 0 ? LAMP : LIGHT);
            }
        }
    }

    private void waiting(int desk, int dir, int z, int bay) {
        int c = desk + dir * 6;
        for (int s = -1; s <= 1; s += 2) {
            int row = z + 12 * s;
            if (inner(row) > 422) continue;
            seats(c, 6, row, s, 3);
            if (inner(row + s) <= 422) seats(c, 6, row + s, -s, 3);
            if (inner(row + 5 * s) <= 422 && (bay + side + s) % 3 != 0) {
                seats(c, 6, row + 5 * s, s, 3);
            } else {
                box(c - 1, 7, row + 3 * s, c + 1, 7, row + 3 * s, SLAB);
                set(c - 2, 7, row + 4 * s, MUD);
            }
            if (inner(row) <= 404) {
                seats(c + 15 * dir, 6, row, s, 6);
                seats(c + 15 * dir, 6, row + s, -s, 6);
            }
        }
        if (inner(z) <= 405) {
            box(c + 7 * dir, 7, z + 6, c + 19 * dir, 7, z + 6, WOOD);
            box(c + 8 * dir, 8, z + 6, c + 18 * dir, 8, z + 6, TOP);
            set(c + 9 * dir, 9, z + 6, NIGHT);
            set(c + 17 * dir, 9, z + 6, NIGHT);
        }
    }

    private void seats(int c, int floor, int z, int back, int half) {
        if (!near(c - half, z, c + half, z)) return;
        int damage = wear(t.seed + floor, c * side, z);
        PortBlock chair = back > 0 ? UP_S : UP_N;
        for (int u = Math.max(u0, c - half); u <= Math.min(u1, c + half); u++) {
            int n = Math.abs(u - c);
            if (damage < 44 && u >= c && u < c + 2) continue;
            if (n == half || n == 0) set(u, floor + 1, z, STEEL);
            else if (damage < 72 && u == c - 1) set(u, floor + 1, z, SLAB);
            else set(u, floor + 1, z, chair);
        }
    }

    // Ground baggage loops and sorting cages leave the transverse apron doors unobstructed.
    private void reclaim(int c, int z) {
        for (int row = Math.max(z - 10, t.z0); row <= Math.min(z + 10, t.z1); row++) {
            int d = Math.abs(row - z);
            int w = 4 - Math.max(0, d - 7);
            box(c - w, 1, row, c + w, 1, row, BLACK);
            set(c - w, 1, row, GRATE);
            set(c + w, 1, row, GRATE);
            if (d <= 8) box(c - w + 2, 2, row, c + w - 2, 2, row, SLAB);
        }
        box(c - 1, 2, z - 7, c + 1, 5, z - 5, STEEL);
        box(c - 1, 2, z - 4, c + 1, 3, z - 4, NIGHT);
        box(c - 1, 4, z - 4, c + 1, 4, z - 4, stripe);
        box(c - 5, 5, z + 3, c + 5, 5, z + 3, METAL);
        set(c, 5, z + 3, LAMP);
        if (wear(t.seed, c * side, z) > 80) {
            set(c - 3, 2, z + 4, MUD);
            set(c + 3, 2, z + 6, ICE);
        }
    }

    private void sorting(int c, int z) {
        for (int k = -1; k <= 1; k += 2) {
            int u = c + k * 4;
            box(u, 1, z - 11, u, 4, z - 11, STEEL);
            box(u, 1, z + 11, u, 4, z + 11, STEEL);
            box(u, 4, z - 11, u, 4, z + 11, GRATE);
            box(u, 2, z - 11, u, 2, z + 11, GRATE);
            box(u, 1, z, u, 4, z, PIPE);
            if (wear(t.seed, u * side, z) > 75) box(u, 3, z + 3, u, 3, z + 6, MUD);
        }
        box(c - 1, 1, z - 8, c + 1, 1, z + 8, GRAY);
        box(c, 1, z - 8, c, 1, z + 8, GRATE);
        set(c, 2, z + 5, BROWN);
        box(c - 1, 2, z - 4, c - 1, 4, z - 2, METAL);
        box(c + 1, 2, z - 4, c + 1, 4, z - 2, METAL);
        box(c, 4, z - 4, c, 4, z - 2, STEEL);
        set(c, 4, z - 2, beacon);
    }

    private void stairs() {
        int first = Math.max(0, Math.floorDiv(t.z0 - 849 + 28, 40));
        for (int i = first; i < 18 && 849 + i * 40 <= t.z1 + 11; i++) {
            int z = 849 + i * 40;
            if (Math.abs(z - HUB) < 80) continue;
            int dir = (i & 2) == 0 ? 1 : -1;
            stair((i & 1) == 0 ? 451 : 484, z - 8 * dir, dir, 11);
        }
        // The upper walks occupy offsets 16..24. Start the well guard at 25 and the flight at 26.
        int upperOffset = 17;
        int reach = 9 + upperOffset + 5;
        if (near(430, HUB - reach, 505, HUB + reach)) {
            for (int s = -1; s <= 1; s += 2) {
                stair(433, HUB + 9 * s, s, upperOffset);
                stair(502, HUB + 9 * s, s, upperOffset);
            }
        }
    }

    private void stair(int c, int z, int dir, int upperOffset) {
        if (!near(c - 3, z - dir, c + 3, z + dir * (upperOffset + 5))) return;
        for (int f = 0; f <= 1; f++) {
            int y = 6 * f;
            int start = z + upperOffset * f * dir;
            box(c - 2, y + 6, start, c + 2, y + 6, start + dir * 4, AIR);
            box(c - 2, y + 7, start - dir, c + 2, y + 7, start - dir, FROST);
            for (int k = 0; k < 6; k++) {
                int row = start + dir * k;
                int h = y + k + 1;
                if (k != 0) box(c - 2, h - 1, row, c + 2, h - 1, row, LIGHT);
                box(c - 2, h, row, c + 2, h, row, dir > 0 ? UP_S : UP_N);
                for (int s = -1; s <= 1; s += 2) {
                    int u = c + s * 3;
                    box(u, h, row, u, h + 1, row, k == 0 ? METAL : AZURE);
                    set(u, y + 7, row, k == 5 ? beacon : FROST);
                }
            }
        }
    }

    private void endLounge(int end, int dir) {
        // Last view down the apron. Low bleachers under the fan window and a split ground lobby.
        int z = end + 10 * dir;
        for (int s = -1; s <= 1; s += 2) {
            int u = 468 + 15 * s;
            seats(u, 6, z, dir, 6);
            seats(u, 6, z + dir * 4, dir, 6);
            box(u - 3, 1, z, u + 3, 1, z, METAL);
            box(u - 2, 2, z, u + 2, 2, z, TOP);
            set(u, 3, z, NIGHT);
            box(u, 4, z, u, 5, z, BAR);
            box(u - 2, 5, z, u + 2, 5, z, WHITE);
            set(u, 5, z, beacon);
        }
        box(461, 6, end + 3 * dir, 475, 6, end + 5 * dir, AZURE);
        box(460, 7, end + 6 * dir, 476, 7, end + 6 * dir, SLAB);
    }

    private void concourse() {
        int first = Math.max(0, Math.floorDiv(t.z0 - 849 + 20, 40));
        for (int i = first; i < 18 && 849 + i * 40 <= t.z1 + 19; i++) {
            int z = 849 + i * 40;
            if (Math.abs(z - HUB) < 80) continue;
            int c = (i & 1) == 0 ? 484 : 451;
            if (near(459, z - 16, 476, z + 16)) movingWalks(z);
            if (near(c - 7, z - 17, c + 7, z + 17)) {
                int kind = (i + (side > 0 ? 2 : 0)) % 4;
                if (kind == 0 || kind == 3) customs(c, 0, z);
                else pavilion(c, 0, z, true);
                if (kind == 1 || kind == 3) pavilion(c, 6, z, false);
                else customs(c, 6, z);
                if (kind == 2) playDeck(c, z);
                else if (kind == 3) quietPods(c, z);
                else cafe(c, z);
            }
            int other = 935 - c;
            if (near(other - 5, z - 16, other + 5, z + 16)) {
                seats(other, 12, z - 14, 1, 4);
                seats(other, 12, z + 14, -1, 4);
                seats(other, 6, z - 14, 1, 4);
                seats(other, 6, z + 14, -1, 4);
                box(other - 4, 5, z - 14, other + 4, 5, z - 14, XPIPE);
                set(other, 5, z - 14, LAMP);
            }
        }
        int scar = side < 0 ? 934 : 1414;
        if (near(496, scar - 2, 511, scar + 4)) {
            // A torn cable and displaced ceiling slats line up with the impact above.
            box(500, 16, scar, 500, roof(500, scar) - 2, scar, BAR);
            box(500, 16, scar, 504, 16, scar, XPIPE);
            box(504, 14, scar, 504, 16, scar, PIPE);
            box(504, 7, scar + 4, 510, 7, scar + 4, GRATE);
            box(507, 7, scar + 3, 511, 7, scar + 3, SLAB);
            set(508, 8, scar + 4, RUST);
        }
    }

    private void movingWalks(int z) {
        for (int k = -1; k <= 1; k += 2) {
            int c = k < 0 ? 462 : 473;
            box(c - 1, 6, z - 16, c + 1, 6, z + 16, GRATE);
            box(c, 6, z - 15, c, 6, z + 15, GRAY);
            box(c - 2, 7, z - 14, c - 2, 7, z + 14, TINT);
            box(c + 2, 7, z - 14, c + 2, 7, z + 14, TINT);
            set(c, 6, z + k * 15, beacon);
            // Glazed departure walk, with a recessed strip light over the belt below.
            box(c - 1, 12, z - 16, c + 1, 12, z + 16, FROST);
            box(c, 11, z - 16, c, 11, z + 16, ZPIPE);
            set(c, 11, z - 9, LAMP);
            set(c, 11, z + 9, LAMP);
        }
    }

    private void customs(int c, int y, int z) {
        for (int k = -1; k <= 1; k++) {
            int u = c + 5 * k;
            box(u - 1, y + 1, z - 4, u + 1, y + 1, z + 4, METAL);
            box(u, y + 2, z - 4, u, y + 2, z + 4, GRATE);
            box(u - 1, y + 2, z - 1, u + 1, y + 4, z + 1, LIGHT);
            box(u, y + 2, z - 2, u, y + 3, z + 2, NIGHT);
            set(u, y + 4, z - 1, k != 0 ? stripe : beacon);
            box(u, y + 1, z - 12, u, y + 1, z - 7, AZURE);
            box(u, y + 1, z + 8, u, y + 1, z + 11, STEEL);
            set(u, y + 2, z + 8, TINT);
        }
        box(c - 6, y + 5, z, c + 6, y + 5, z, STEEL);
        set(c - 3, y + 5, z, LAMP);
        set(c + 3, y + 5, z, LAMP);
    }

    private void pavilion(int c, int y, int z, boolean service) {
        // Pass-through storefront with a service opening on each face and two accessible ends.
        for (int k = -1; k <= 1; k += 2) {
            int u = c + 5 * k;
            box(u, y + 1, z - 10, u, y + 4, z + 10, service ? METAL : TINT);
            box(u, y + 1, z - 5, u, y + 4, z + 5, AIR);
            box(u, y + 1, z - 5, u, y + 1, z + 5, service ? GRAY : WOOD);
            box(u, y + 2, z - 5, u, y + 2, z + 5, SLAB);
            set(u - k, y + 2, z - 3, NIGHT);
            box(u - k, y + 1, z - 4, u - k, y + 1, z - 2, STEEL);
            box(c - 5, y + 1, z + 10 * k, c + 5, y + 4, z + 10 * k, AZURE);
            box(c - 1, y + 1, z + 10 * k, c + 1, y + 4, z + 10 * k, AIR);
            box(c + 3 * k, y + 1, z - 8, c + 3 * k, y + 1, z - 6, DARK);
            box(c + 3 * k, y + 2, z - 8, c + 3 * k, y + 3, z - 6, GRATE);
            box(u, y + 5, z - 11, u, y + 5, z + 11, stripe);
            set(u, y + 5, z, beacon);
        }
        box(c - 2, y + 1, z + 4, c + 2, y + 1, z + 6, service ? STEEL : WOOD);
        box(c - 1, y + 2, z + 5, c + 1, y + 2, z + 5, TOP);
    }

    private void cafe(int c, int z) {
        box(c - 6, 12, z - 13, c + 6, 12, z + 13, WOOD);
        box(c - 6, 13, z - 13, c + 6, 16, z - 13, TINT);
        box(c - 5, 13, z - 12, c + 5, 14, z - 12, STEEL);
        box(c - 6, 13, z - 8, c + 3, 13, z - 8, OAK);
        box(c - 6, 14, z - 8, c + 3, 14, z - 8, TOP);
        set(c - 3, 15, z - 8, NIGHT);
        box(c - 6, 17, z - 13, c + 6, 17, z - 7, LIGHT);
        box(c - 6, 17, z - 7, c + 6, 17, z - 7, stripe);
        for (int k = -1; k <= 1; k += 2) {
            int u = c + 4 * k;
            box(u, 13, z - 8, u, 16, z - 8, METAL);
            set(u, 17, z - 9, LAMP);
            for (int p = -2; p <= 12; p += 7) {
                int row = z + p;
                box(u - 1, 13, row, u + 1, 13, row, TOP);
                seats(u, 12, row - 2, -1, 2);
                seats(u, 12, row + 2, 1, 2);
            }
        }
    }

    private void quietPods(int c, int z) {
        for (int k = -1; k <= 1; k += 2) {
            int u = c + 6 * k;
            box(u, 13, z - 13, u, 16, z + 13, ICE);
            box(u, 17, z - 13, c + 2 * k, 17, z + 13, METAL);
            for (int p = -12; p <= 12; p += 6) {
                box(u, 13, z + p, c + 2 * k, 16, z + p, TINT);
                set(c + 2 * k, 17, z + p, stripe);
                if (p == 12) continue;
                box(u - k, 13, z + p + 1, u - 2 * k, 13, z + p + 4, SLAB);
                set(u - k, 14, z + p + 1, WHITE);
                set(u, 15, z + p + 4, lens);
            }
        }
    }

    private void playDeck(int c, int z) {
        // A dismantled miniature lander with a crawl-through cabin and a two-step boarding ramp.
        box(c - 6, 12, z - 11, c + 6, 12, z + 11, ICE);
        for (int k = -1; k <= 1; k += 2) {
            box(c + 4 * k, 13, z - 4, c + 4 * k, 14, z - 3, METAL);
            box(c + 4 * k, 13, z + 3, c + 4 * k, 14, z + 4, METAL);
            box(c + 3 * k, 15, z - 4, c + 3 * k, 17, z + 4, WHITE);
            box(c + 3 * k, 16, z - 2, c + 3 * k, 16, z + 2, AQUA);
        }
        box(c - 3, 14, z - 5, c + 3, 14, z + 5, GRAY);
        box(c - 3, 18, z - 4, c + 3, 18, z + 4, WHITE);
        box(c - 2, 19, z - 2, c + 2, 19, z + 1, stripe);
        box(c - 1, 13, z + 7, c + 1, 13, z + 7, UP_N);
        box(c - 1, 14, z + 6, c + 1, 14, z + 6, UP_N);
        box(c - 1, 13, z - 7, c + 1, 13, z - 7, UP_S);
        box(c - 1, 14, z - 6, c + 1, 14, z - 6, UP_S);
        seats(c, 12, z + 14, 1, 5);
    }

    private void transfer() {
        // Below the high walks the public concourse is uninterrupted from the bridge to the apron.
        if (near(400, HUB - 6, 534, HUB + 6)) {
            box(400, 6, HUB - 5, 497, 6, HUB + 5, SMOOTH);
            for (int s = -1; s <= 1; s += 2) {
                box(400, 6, HUB + s * 6, 497, 6, HUB + s * 6, stripe);
                box(400, 0, HUB + s * 5, 476, 0, HUB + s * 5, LIGHT);
                box(484, 0, HUB + s * 5, 534, 0, HUB + s * 5, LIGHT);
            }
        }
        for (int s = -1; s <= 1; s += 2) {
            int row = HUB + s * 68;
            if (near(444, row - 12, 491, row + 12)) {
                // Paired transfer banks frame a 19 m central street.
                for (int k = -1; k <= 1; k += 2) {
                    int u = k < 0 ? 450 : 485;
                    if (side < 0) {
                        customs(u, 0, row);
                        pavilion(u, 6, row, false);
                    } else {
                        reclaim(u, row);
                        customs(u, 6, row);
                    }
                    customs(u, 12, row);
                }
            }
            int gallery = HUB + s * 39;
            if (near(405, HUB + 9 * s, 426, HUB + 25 * s)) exchangeDesk(s);
            if (near(416, gallery - 15, 429, gallery + 15)) {
                if (side < 0) cafe(423, gallery);
                else quietPods(423, gallery);
            }
            if (near(506, gallery - 15, 519, gallery + 15)) {
                if (side > 0) cafe(512, gallery);
                else quietPods(512, gallery);
            }
            if (near(403, HUB + s * 25, 429, HUB + s * 74)) {
                int bay = HUB + s * 49;
                sorting(411, bay);
                pavilion(423, 0, bay, true);
                if (side > 0) customs(423, 6, bay);
                else pavilion(423, 6, bay, false);
                for (int p = 31; p <= 68; p += 9) {
                    seats(410, 6, HUB + s * p, s, 5);
                    seats(410, 6, HUB + s * p + s, -s, 5);
                }
            }
            if (near(440, HUB + s * 8, 495, HUB + s * 54)) {
                int cross = HUB + s * 20;
                for (int k = -1; k <= 1; k += 2) {
                    int edge = cross + k * 4;
                    box(445, 11, edge, 490, 11, edge, STEEL);
                    box(445, 12, edge, 490, 12, edge, stripe);
                    for (int u = 448; u <= 488; u += 10) {
                        set(u, 11, edge, beacon);
                        set(u, 13, edge, METAL);
                    }
                }
                seats(454, 0, HUB + s * 32, s, 5);
                seats(487, 0, HUB + s * 32, s, 5);
                box(450, 6, HUB + s * 8, 490, 6, HUB + s * 8, METAL);
                box(450, 6, HUB + s * 39, 490, 6, HUB + s * 39, METAL);
                for (int n = 0; n <= 1; n++) {
                    int u = n == 0 ? 450 : 490;
                    box(u, 5, HUB + s * 8, u, 5, HUB + s * 39, STEEL);
                    set(u, 6, HUB + s * 9, beacon);
                    set(u, 6, HUB + s * 38, beacon);
                    set(u, 7, HUB + s * 24, METAL);
                }
            }
        }
        if (near(451, HUB - 38, 485, HUB - 9)) {
            dial();
            if (side < 0) eclipse();
            else sailingShip();
        }
        if (near(445, HUB + 11, 490, HUB + 37)) pendants();
    }

    private void exchangeDesk(int dir) {
        // Banks on either side of the train approach. The straight sight line down the H stays open.
        int z = HUB + 17 * dir;
        for (int u = Math.max(u0, 405); u <= Math.min(u1, 426); u++) {
            int bend = Math.abs(415 - u) / 4;
            int front = z + dir * (bend - 4);
            box(u, 0, front, u, 0, z + dir * 7, side < 0 ? PALE : LIGHT);
            box(u, 5, front, u, 5, front + dir, STEEL);
            if (u < 414 || u > 417) {
                box(u, 1, front, u, 1, front + dir, side < 0 ? WOOD : METAL);
                set(u, 2, front, SLAB);
                if (u % 4 == 0) {
                    set(u, 2, front + dir, NIGHT);
                    set(u, 5, front, beacon);
                }
            }
            if (u == 405 || u == 426) {
                box(u, 1, front, u, 4, z + dir * 7, TINT);
                box(u, 1, front, u, 5, front, WHITE);
            }
        }
        int back = z + dir * 7;
        box(405, 1, back, 426, 4, back, METAL);
        box(414, 1, back, 417, 4, back, AIR);
        for (int i = 0; i < 2; i++) {
            int u = 406 + 13 * i;
            box(u, 1, back - dir, u + 6, 1, back - dir, STEEL);
            box(u, 3, back - dir, u + 6, 3, back - dir, GRATE);
            set(u + 2, 2, back - dir, i == 0 ? ICE : MUD);
            set(u + 5, 4, back - dir, BROWN);
            seats(u + 3, 6, z, dir, 3);
            seats(u + 3, 6, z + dir, -dir, 3);
        }
    }

    private void dial() {
        // Inlaid lunar phases, visible on arrival from the train as well as from above.
        for (int u = Math.max(u0, 454); u <= Math.min(u1, 482); u++) {
            int dx = u - 468;
            for (int z = Math.max(t.z0, HUB - 37); z <= Math.min(t.z1, HUB - 9); z++) {
                int dz = z - HUB + 23;
                int r = dx * dx + dz * dz;
                if (r > 196) continue;
                PortBlock b = r >= 169 || (r > 81 && r <= 100) ? STEEL : LIGHT;
                if (r >= 110 && (dx == 0 || dz == 0 || Math.abs(dx) == Math.abs(dz))) b = stripe;
                if (r <= 64) b = r - 8 * dx + 16 < 49 ? GRAY : WHITE;
                if (r == 144) b = beacon;
                set(u, 0, z, b);
            }
        }
    }

    private void eclipse() {
        int row = HUB - 23;
        // One complete suspension ring and a displaced, partly missing second orbit.
        for (int u = Math.max(u0, 454); u <= Math.min(u1, 482); u++) {
            int dx = u - 468;
            for (int h = -14; h <= 14; h++) {
                int r = dx * dx + h * h;
                if (r >= 156 && r <= 196) {
                    set(u, 30 + h, row, h % 6 == 0 ? METAL : PALE);
                    if (r < 181) set(u, 30 + h, row + 1, GOLD);
                }
                if (r <= 81 && r - 8 * dx + 16 >= 64) {
                    box(u, 30 + h, row - 1, u, 30 + h, row, h == 0 ? AMBER : CUT);
                }
                if (h >= -11 && h < -9 && Math.abs(dx) < 9) {
                    set(u, 30 + h, row + dx / 3, STEEL);
                }
            }
            if (Math.abs(dx) == 8 || dx == 0) {
                int h = dx == 0 ? 38 : 40;
                box(u, h, row, u, roof(u, row) - 1, row, BAR);
            }
        }
        box(460, 30, row - 1, 476, 30, row - 1, XPIPE);
        box(468, 30, row - 1, 468, 43, row - 1, BAR);
        box(460, 20, row - 2, 460, 20, row, ZPIPE);
        box(476, 20, row, 476, 20, row + 2, ZPIPE);
        box(463, 20, row - 2, 463, 20, row, ZPIPE);
        box(473, 20, row, 473, 20, row + 2, ZPIPE);
    }

    private void sailingShip() {
        // S2's decommissioned sailer hangs nose-down, open frames aft and two unequal solar wings.
        int c = HUB - 23;
        for (int z = Math.max(t.z0, c - 12); z <= Math.min(t.z1, c + 12); z++) {
            int p = z - c;
            int h = 30 - Math.floorDiv(p, 5);
            int w = Math.min(4, 1 + (12 - p) / 3);
            box(467, h, z, 469, h + 1, z, STEEL);
            if (p >= 0 || p % 3 == 0) {
                box(468 - w, h - 1, z, 468 + w, h - 1, z, METAL);
                box(468 - w, h, z, 468 - w, h + 2, z, WHITE);
                box(468 + w, h, z, 468 + w, h + 2, z, WHITE);
                box(468 - w, h + 3, z, 468 + w, h + 3, z, p >= 4 ? AQUA : LIGHT);
            }
            if (Math.abs(p) <= 4) {
                int tip = p < -1 ? 478 : 484;
                box(452, h + 1, z, tip, h + 1, z, p % 4 == 0 ? METAL : BLUE);
                set(452, h + 1, z, CYAN);
                set(tip, h + 1, z, CYAN);
            }
            if (p == -9 || p == 6) {
                box(466, h + 4, z, 466, roof(466, z) - 1, z, BAR);
                box(470, h + 4, z, 470, roof(470, z) - 1, z, BAR);
            }
        }
        box(465, 31, c - 13, 471, 34, c - 13, GRATE);
        set(466, 32, c - 13, BLUE_LAMP);
        set(470, 32, c - 13, NIGHT);
    }

    private void pendants() {
        int first = Math.max(0, Math.floorDiv(u0 - 445 + 1, 5));
        for (int i = first; i <= 8 && 446 + 5 * i <= u1; i++) {
            int u = 446 + 5 * i;
            int z = HUB + 14 + Math.abs(i - 4) * 4;
            if (!near(u, z - 2, u + 2, z + 2)) continue;
            int y = 23 + Math.abs(i - 4) * 3;
            box(u, y + 1, z, u, roof(u, z) - 1, z, BAR);
            if (wear(t.seed, side * u, z) < 42) continue;
            box(u, y, z - 2, u + 2, y, z + 2, METAL);
            box(u + 1, y - 1, z - 2, u + 1, y - 1, z + 2, lens);
            set(u + 1, y - 1, z, beacon);
        }
    }

    // The bridge alone uses signed world X. No part of its foundation runs across the apron.
    private static int swell(int x) {
        return Math.max(0, Math.min(10, (76 - Math.abs(x)) / 4));
    }

    private static int bridgeTop(int x, int d) {
        return 30 + swell(x) + Math.abs(x % 40) / 14 - d * d / 80 - (d >= 11 ? 2 : 0);
    }

    private static void bridge(PortTile t) {
        int left = Math.max(t.x0, -399);
        int right = Math.min(t.x1, 399);
        for (int x = left; x <= right; x++) {
            int width = 24 + swell(x);
            if (t.z0 > HUB + width || t.z1 < HUB - width) continue;
            int bay = Math.floorMod(x, 80) - 40;
            int delta = Math.abs(bay);
            t.box(x, 6, HUB - width, x, 6, HUB + width, LIGHT);
            t.box(x, 6, HUB - 4, x, 6, HUB + 4, SMOOTH);
            if (delta <= 5) {
                t.box(x, 12, HUB - 16, x, 12, HUB + 16, SMOOTH);
                if (delta == 5) {
                    t.box(x, 11, HUB - 16, x, 11, HUB + 16, STEEL);
                    t.box(x, 13, HUB - 16, x, 13, HUB + 16, AZURE);
                }
            }
            for (int k = -1; k <= 1; k += 2) {
                bridgeSide(t, x, k, width, delta);
            }
            for (int z = Math.max(t.z0, HUB - width); z <= Math.min(t.z1, HUB + width); z++) {
                int d = Math.abs(z - HUB);
                int h = bridgeTop(x, d);
                int lower = Math.min(bridgeTop(x, d + 1), Math.min(bridgeTop(x - 1, d), bridgeTop(x + 1, d)));
                boolean frame = x % 20 == 0 || d == 6 || d == 15;
                boolean window = d <= 5 || (d > 10 && d < 15) || (Math.abs(x) < 31 && d <= 19);
                PortBlock skin = frame ? METAL : window ? (x % 5 == 0 ? FROST : AZURE) : WHITE;
                t.box(x, lower, z, x, h, z, skin);
                if (x % 20 == 0) {
                    t.set(x, h - 3, z, STEEL);
                    t.set(x, h - 1 - Math.abs(d % 4 - 2), z, METAL);
                    if (d % 8 == 0) t.box(x, h - 3, z, x, h - 1, z, STEEL);
                }
            }
        }
        // 80 m spans. Include the outward feet and stair landings in the slice selection.
        int first = Math.floorDiv(left - 16 + 40, 80);
        for (int x = first * 80 + 40; x <= right + 16; x += 80) {
            if (x < -360 || x > 360) continue;
            for (int k = -1; k <= 1; k += 2) {
                if (t.near(x - 16, HUB + k * 9, x + 16, HUB + k * 23)) {
                    bridgeSupport(t, x, k);
                }
            }
        }
        int lounge = Math.floorDiv(left - 18 + 79, 80);
        for (int x = lounge * 80; x <= right + 18; x += 80) {
            if (x == 0 || Math.abs(x) > 320) continue;
            for (int k = -1; k <= 1; k += 2) {
                if (t.near(x - 18, HUB + k * 16, x + 18, HUB + k * 23)) {
                    lookout(t, x, k);
                }
            }
        }
        if (t.near(-31, HUB - 33, 31, HUB + 33)) observatory(t);
    }

    private static void bridgeSide(PortTile t, int x, int k, int width, int delta) {
        int edge = HUB + k * width;
        int ledge = HUB + k * 16;
        int h = bridgeTop(x, width);
        int r = Math.abs(Math.floorMod(x, 20) - 10);
        PortBlock trim = x < 0 ? PALE : CYAN;
        t.box(x, 12, ledge, x, 12, edge, SMOOTH);
        t.set(x, 12, ledge, trim);
        t.set(x, 11, ledge, STEEL);
        if (delta >= 5) t.set(x, 13, ledge, FROST);
        t.box(x, 5, edge, x, 6, edge, STEEL);
        t.box(x, 7, edge, x, h, edge, x % 5 == 0 ? METAL : AZURE);
        t.set(x, 12, edge, STEEL);
        t.set(x, h - 1, edge, WHITE);
        t.set(x, 7 + r, edge, WHITE);
        t.set(x, 8 + r, edge, WHITE);
        if (x % 20 == 0) {
            t.box(x, 5, HUB + 2 * k, x, 5, edge, METAL);
            t.box(x, 7, edge - k, x, h - 2, edge - k, STEEL);
            t.set(x, 10, edge - k, x > 0 ? BLUE_LAMP : AMBER);
        }
        if (delta > 16 && Math.abs(x) > 45) {
            t.box(x, 6, HUB + 6 * k, x, 6, HUB + 8 * k, GRATE);
            t.set(x, 6, HUB + 7 * k, delta == 17 ? trim : GRAY);
            if (delta > 18) {
                t.set(x, 7, HUB + 5 * k, TINT);
                t.set(x, 7, HUB + 9 * k, TINT);
            }
        } else {
            t.set(x, 6, HUB + 6 * k, trim);
        }
        if (delta == 0) t.set(x, 11, HUB + 7 * k, LAMP);
        if (x % 20 == 0 && delta != 0) {
            t.set(x, 6, HUB + 6 * k, x < 0 ? AMBER : BLUE_LAMP);
            t.set(x, 12, HUB + 17 * k, LAMP);
        }
    }

    private static void bridgeSupport(PortTile t, int x, int k) {
        int z = HUB + 18 * k;
        t.pad(x - 3, z - 2, x + 3, z + 2, SLATE);
        t.box(x - 1, 1, z - 1, x + 1, 4, z + 1, METAL);
        t.box(x - 5, 5, z - 2, x + 5, 5, z + 2, STEEL);
        t.box(x, 7, z, x, 11, z, WHITE);
        t.set(x, 10, z, x < 0 ? AMBER : BLUE_LAMP);
        for (int s = -1; s <= 1; s += 2) {
            for (int i = 1; i <= 4; i++) {
                t.box(x + i * s, i, z, x + i * s, i + 1, z, LIGHT);
            }
        }
        // Stairs rise along X into opposite edges of each crosswalk, clear of the ribbon windows.
        int c = HUB + 12 * k;
        int landing = x - 5 * k;
        t.box(landing, 13, c - 2, landing, 13, c + 2, AIR);
        for (int i = 0; i < 6; i++) {
            int u = landing + (i - 6) * k;
            int y = 7 + i;
            if (i > 0) t.box(u, y - 1, c - 2, u, y - 1, c + 2, STEEL);
            t.box(u, y, c - 2, u, y, c + 2, k > 0 ? UP_E : UP_W);
            for (int s = -1; s <= 1; s += 2) {
                t.box(u, y, c + 3 * s, u, y + 1, c + 3 * s, AZURE);
            }
        }
    }

    private static void lookout(PortTile t, int x, int k) {
        int z = HUB + k * 21;
        for (int s = -1; s <= 1; s += 2) {
            int u = x + 10 * s;
            t.box(u - 6, 7, z, u + 6, 7, z, k > 0 ? UP_N : UP_S);
            t.box(u - 6, 7, z - k, u + 6, 7, z - k, STEEL);
            t.set(u, 7, z, SLAB);
            t.box(u - 4, 13, z + k, u + 4, 13, z + k, WOOD);
            t.box(u - 4, 14, z + k, u + 4, 14, z + k, TOP);
            t.set(u - 3, 13, z - k, k > 0 ? UP_N : UP_S);
            t.set(u + 3, 13, z - k, k > 0 ? UP_N : UP_S);
            if (wear(t.seed, u, z) < 50) {
                t.set(u + 2, 13, z, MUD);
                t.set(u + 1, 7, z, AIR);
            }
        }
    }

    private static void observatory(PortTile t) {
        // The galleries fan out around a freestanding annular window suspended over the axis.
        for (int x = Math.max(t.x0, -29); x <= Math.min(t.x1, 29); x++) {
            int span = 29 - Math.abs(x) / 2;
            for (int k = -1; k <= 1; k += 2) {
                t.box(x, 6, HUB + k * 9, x, 6, HUB + k * span, TILE);
                t.set(x, 6, HUB + k * span, METAL);
                t.set(x, 12, HUB + k * 30, LIGHT);
                if (x % 8 == 0) {
                    t.box(x, 13, HUB + k * 25, x, 13, HUB + k * 28, SLAB);
                    t.set(x, 13, HUB + k * 29, x < 0 ? UP_W : UP_E);
                }
                if (Math.abs(x) <= 18 && Math.abs(x) >= 7) {
                    t.set(x, 7, HUB + k * 26, k > 0 ? UP_N : UP_S);
                    t.set(x, 7, HUB + k * 25, WOOD);
                }
            }
        }
        if (!t.near(-4, HUB - 13, 4, HUB + 13)) return;
        for (int z = Math.max(t.z0, HUB - 13); z <= Math.min(t.z1, HUB + 13); z++) {
            int d = z - HUB;
            for (int dy = -12; dy <= 12; dy++) {
                int r = dy * dy + d * d;
                if (r >= 111 && r <= 144) {
                    t.box(-1, 24 + dy, z, 1, 24 + dy, z, r < 124 ? FROST : METAL);
                    t.set(-2, 24 + dy, z, GOLD);
                    t.set(2, 24 + dy, z, AQUA);
                }
                if (r >= 46 && r <= 76 && d + dy < 6) t.set(0, 24 + dy, z, WHITE);
            }
            if (Math.abs(d) == 8) {
                t.box(0, 24, z, 0, bridgeTop(0, 8) - 1, z, BAR);
                t.set(0, 15, z, LAMP);
            }
        }
    }
}
