package com.tonywww.slashblade_sendims.worldgen.mega.airport;

import static com.tonywww.slashblade_sendims.worldgen.mega.airport.PortBlock.*;

/**
 * Airside transfer courts between the central concourse and the tower.
 * u increases away from the public walk on either side. Leave its existing
 * moon stone, tactile strips and recessed lights intact all the way to Z170.
 */
final class MoonPlaza {
    private final PortTile t;
    private final int side, lo, hi;
    private final PortBlock line;

    static void build(PortTile t) {
        if (!t.near(-723, 42, 723, 169)) return;
        for (int s = -1; s <= 1; s += 2) {
            if (t.near(s * 12, 42, s * 438, 169)
                    || t.near(s * 439, 121, s * 706, 169)
                    || t.near(s * 707, 143, s * 723, 157)) new MoonPlaza(t, s).place();
        }
    }

    private MoonPlaza(PortTile t, int side) {
        this.t = t;
        this.side = side;
        lo = side > 0 ? t.x0 : -t.x1;
        hi = side > 0 ? t.x1 : -t.x0;
        line = side > 0 ? CYAN : BLUE;
    }

    private boolean near(int a, int n, int b, int s) {
        return t.near(side * a, n, side * b, s);
    }

    private void pad(int a, int n, int b, int s, PortBlock block) {
        t.pad(side * a, n, side * b, s, block);
    }

    private void box(int a, int y, int n, int b, int h, int s, PortBlock block) {
        t.box(side * a, y, n, side * b, h, s, block);
    }

    private void put(int u, int y, int z, PortBlock block) {
        t.set(side * u, y, z, block);
    }

    private int wear(int u, int z) {
        long h = t.seed ^ (side * u * 0x9E3779B97F4A7C15L) ^ (z * 0xD1B54A32D192ED03L);
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        return (int) (h ^ (h >>> 27)) & 255;
    }

    private void place() {
        if (near(12, 42, 174, 142)) forecourt();
        if (near(193, 61, 312, 141)) baggage();
        if (near(329, 62, 422, 141)) workshop();
        if (near(439, 121, 706, 142)) staging();
        if (near(12, 143, 723, 157)) crossRoad();
        if (near(15, 103, 169, 143)) loop(48, 136, 136, 26, 7);
        if (near(181, 49, 437, 143)) loop(204, 414, 72, 18, 5);
        if (near(315, 59, 325, 143)) spur(320, 59, 143, 5);
        if (near(532, 121, 538, 143)) spur(535, 121, 143, 3);
        if (near(174, 69, 211, 77)) crossing(174, 211, 186, 72, 74);
        if (near(295, 72, 339, 85)) crossing(295, 339, 320, 75, 82);
        if (near(12, 157, 706, 169)) standAccess();
        if (near(28, 66, 152, 110)) station();
    }

    // The original walk is a wide, flush crossing. Both banks stop short of
    // it. The other ends cut just the inner edge line of the 724 m roads.
    private void crossRoad() {
        pad(12, 143, 723, 157, GRAY);
        pad(12, 143, 715, 143, WHITE);
        pad(12, 157, 715, 157, WHITE);
        for (int u = Math.max(12, lo); u <= Math.min(715, hi); u++) {
            if (u >= 28 && u % 14 < 5) put(u, 0, 150, WHITE);
            if (u <= 16 && (u & 1) == 0) pad(u, 144, u, 156, SMOOTH);
        }
        pad(20, 144, 20, 156, WHITE);
        put(19, 0, 144, AMBER);
        put(19, 0, 156, AMBER);
        pad(712, 144, 712, 156, WHITE);
    }

    /** A U turn with circular fillets. Project onto the three straight
     * centrelines and their two quadrants only inside this 16 m window. */
    private void loop(int first, int last, int bend, int r, int w) {
        int n = bend - r - w;
        for (int u = Math.max(first - r - w, lo); u <= Math.min(last + r + w, hi); u++) {
            int du = Math.max(first - u, u - last);
            for (int z = Math.max(n, t.z0); z <= Math.min(143, t.z1); z++) {
                int v = bend - z;
                if (du < 0 && v < 0) continue;
                int d = du <= 0 ? v : v <= 0 ? du : (int) Math.round(Math.sqrt(du * du + v * v));
                int offset = d - r;
                if (Math.abs(offset) > w) continue;
                PortBlock surface = GRAY;
                if (Math.abs(offset) == w) surface = WHITE;
                else if (offset == 0 && (du > 0 && v > 0 || (v <= 0 ? z : u) % 12 < 4))
                    surface = w == 7 ? PALE : YELLOW;
                put(u, 0, z, surface);
            }
        }
    }

    private void spur(int u, int n, int s, int w) {
        pad(u - w, n, u + w, s, GRAY);
        pad(u - w, n, u - w, s, WHITE);
        pad(u + w, n, u + w, s, WHITE);
        for (int z = Math.max(n, t.z0); z <= Math.min(s, t.z1); z++) {
            if (z % 8 < 4) put(u, 0, z, WHITE);
        }
        pad(u - w + 1, s - 3, u + w - 1, s - 3, PALE);
    }

    // The gallery is also a walk from the bus kerb to the repair shop.
    // Keep the stripes level across the tug lanes, with no raised bollards.
    private void crossing(int a, int b, int road, int start, int end) {
        for (int u = Math.max(a, lo); u <= Math.min(b, hi); u++) {
            int z = Math.min(end, start + (u - a) / 2);
            int d = Math.abs(u - road);
            if (d < 5) {
                if ((d & 1) == 0) pad(u, z - 2, u, z + 2, WHITE);
            } else if (d > 5) {
                pad(u, z - 2, u, z + 2, SMOOTH);
                put(u, 0, z - 3, d == 6 ? AMBER : ICE);
                put(u, 0, z + 3, d == 6 ? AMBER : line);
            }
        }
    }

    // Lead out on the tug side of each remote stand, clear of the nose lines.
    private void standAccess() {
        for (int i = 0; i < 6; i++) {
            int u = 239 + 89 * i;
            if (near(u - 8, 157, u + 8, 169)) {
                for (int z = Math.max(157, t.z0); z <= Math.min(169, t.z1); z++) {
                    int w = 4 + Math.max(0, 161 - z);
                    pad(u - w, z, u + w, z, GRAY);
                    put(u - w, 0, z, WHITE);
                    put(u + w, 0, z, WHITE);
                    if (z >= 164) put(u, 0, z, PALE);
                }
                pad(u - 3, 162, u + 3, 162, WHITE);
            }
            if (near(u - 67, 160, u - 13, 164)) {
                pad(u - 67, 162, u - 13, 162, LIGHT);
                for (int x = Math.max(lo, u - 67); x <= Math.min(hi, u - 13); x++) {
                    if ((u - x) % 9 < 4) put(x, 0, 163, WHITE);
                }
                put(u - 32, 0, 162, BLUE_LAMP);
            }
        }
        if (near(12, 159, 147, 169)) {
            pad(12, 162, 145, 166, SMOOTH);
            pad(12, 162, 145, 162, ICE);
            pad(12, 166, 145, 166, LIGHT);
            for (int u = 24; u <= 144; u += 24) put(u, 0, 162, GRATE);
        }
    }

    private void forecourt() {
        // Nested stone courses fan out from the existing grid of lunar pavers.
        // Leave broad fields between them, including the approach from the hub.
        if (near(12, 46, 171, 107)) {
            for (int u = Math.max(12, lo); u <= Math.min(171, hi); u++) {
                int north = 118 - (int) Math.round(71 * Math.sqrt(1 - u * u / 32761.0));
                if (north > t.z1 || north + 12 < t.z0) continue;
                put(u, 0, north, LIGHT);
                put(u, 0, north + 1, u % 15 == 0 ? STEEL : SLATE);
                pad(u, north + 2, u, north + 5, u % 15 == 0 ? ROCK : TILE);
                put(u, 0, north + 6, u % 15 == 0 ? GRATE : SMOOTH);
                if (u % 30 < 3) pad(u, north + 7, u, north + 11, LIGHT);
                if (u % 30 == 1) put(u, 0, north + 7, FROST);
                if (u % 30 < 24) put(u, 0, north + 12, STONE);
            }
        }
        if (near(12, 65, 173, 102)) {
            for (int u = Math.max(28, lo); u <= Math.min(152, hi); u++) {
                int inset = Math.max(0, Math.max(43 - u, u - 137));
                int n = 65 + inset / 2, s = 102 - inset * inset / 26;
                pad(u, n, u, s, u % 16 == 6 ? LIGHT : SMOOTH);
                if (u % 8 < 7) put(u, 0, s - 1, TILE);
                put(u, 0, s, u % 16 == 6 ? GRATE : WHITE);
            }
            pad(12, 69, 173, 75, SMOOTH);
            pad(12, 69, 173, 69, ICE);
            pad(12, 75, 173, 75, line);
            for (int x = 24; x <= 168; x += 24) put(x, 0, 69, wear(x, 69) < 65 ? GRATE : BLUE_LAMP);
            if (near(15, 80, 25, 96)) {
                pad(15, 80, 24, 92, TILE);
                box(16, 1, 81, 16, 1, 91, SLAB);
                box(23, 1, 81, 23, 1, 91, SLAB);
                box(16, 1, 80, 23, 1, 80, STEEL);
                for (int z = 81; z <= 85; z += 2) trolley(18, z, false);
                trolley(21, side < 0 ? 87 : 82, false);
                if (side < 0) trolley(24, 94, true);
            }
        }
        if (near(32, 119, 152, 141)) {
            // Recessed grilles in the low island echo the shelter's outline.
            for (int u = Math.max(32, lo); u <= Math.min(152, hi); u++) {
                int d = Math.max(0, Math.abs(u - 92) - 44);
                int n = 119 + d * d / 21;
                pad(u, n, u, 141, LIGHT);
                pad(u, n + 1, u, 140, TILE);
                put(u, 0, n + 1, u % 7 < 4 ? PALE : GRAY);
                if (d > 4 && (u + 92) % 4 == 0) pad(u, n + 2, u, 139, WHITE);
                if (Math.abs(u - 92) <= 40) {
                    int z = 124 + (u - 92) * (u - 92) / 190;
                    pad(u, z, u, z + 4, ROCK);
                    put(u, 0, z, STEEL);
                    put(u, 0, z + 4, SMOOTH);
                    if ((u & 7) < 3) pad(u, z + 1, u, z + 3, GRATE);
                    if (Math.abs(u - 92) > 10 && Math.abs(u - 92) < 37) {
                        put(u, 1, z + 4, SLAB);
                        if (u % 12 == 0) put(u, 0, z + 3, wear(u, z) < 74 ? GRATE : BLUE_LAMP);
                    }
                }
            }
            mast(42, 135, 11);
            mast(142, 135, 11);
        }
    }

    private void mast(int x, int z, int h) {
        if (!near(x - 3, z - 1, x + 3, z + 1)) return;
        box(x - 1, 1, z - 1, x + 1, 1, z + 1, TILE);
        box(x, 2, z, x, h, z, PIPE);
        put(x, 2, z, STEEL);
        put(x, 3, z, WHITE);
        box(x - 2, h, z, x + 2, h, z, XPIPE);
        for (int s = -1; s <= 1; s += 2) {
            int a = x + 2 * s;
            box(a, h - 1, z, a + s, h - 1, z, METAL);
            put(a, h - 2, z, wear(a, z) < 64 ? GRATE : LAMP);
            put(a + s, h - 2, z, FROST);
        }
    }

    private void trolley(int x, int z, boolean fallen) {
        if (fallen) {
            box(x, 1, z, x + 1, 1, z, GRATE);
            put(x, 1, z + 1, BAR);
            put(x, 1, z + 2, METAL);
        } else {
            box(x, 1, z, x, 1, z + 1, SLAB);
            put(x, 1, z + 1, GRATE);
            put(x, 2, z + 1, BAR);
        }
    }

    private static int spine(int u) {
        return 89 - (u - 86) * (u - 86) / 232;
    }

    // The valley rises at both tips. A pair of glazing strips follow the
    // gutter, leaving an opaque white leading edge above the boarding line.
    private void station() {
        for (int u = Math.max(30, lo); u <= Math.min(142, hi); u++) {
            int d = Math.abs(u - 86), c = spine(u), e = Math.max(0, d - 40);
            int n = c - 9 + e / 4, s = 103 - e * e / 16;
            int h = 8 + d * d / 540;
            int inner = u - Integer.signum(u - 86);
            int innerC = spine(inner), innerH = 8 + (inner - 86) * (inner - 86) / 540;
            boolean rib = d % 16 == 0;
            for (int z = Math.max(n, t.z0); z <= Math.min(s, t.z1); z++) {
                int v = Math.abs(z - c), y = h + v * v / 56;
                boolean edge = z == n || z == s || d == 56;
                if (side < 0 && u >= 106 && u <= 113 && z > c && v <= 3) continue;
                // Close both the transverse and longitudinal steps, including
                // the double rise where a roof rib changes height and station.
                int below = Math.min(h + (v - 1) * (v - 1) / 56,
                        innerH + (z - innerC) * (z - innerC) / 56);
                if (below < y) box(u, below, z, u, y - 1, z, METAL);
                if (edge || rib) {
                    box(u, y - 1, z, u, y, z, edge ? METAL : ZPIPE);
                    put(u, y + 1, z, SLAB);
                    if (z == s) put(u, y - 1, z, rib ? BLUE_LAMP : line);
                } else if (v == 0) {
                    box(u, h - 1, z, u, h, z, XPIPE);
                } else if (v <= 4 || z == s - 3) {
                    put(u, y, z, v == 1 ? FROST : AZURE);
                } else {
                    put(u, y, z, z <= n + 2 || z >= s - 2 ? WHITE : LIGHT);
                }
            }
        }
        for (int x = 38; x <= 134; x += 16) {
            int c = spine(x), h = 8 + (x - 86) * (x - 86) / 540;
            if (!near(x - 1, c - 5, x + 1, c + 5)) continue;
            box(x - 1, 1, c, x + 1, 1, c, SLATE);
            box(x, 2, c, x, h - 1, c, PIPE);
            for (int s = -1; s <= 1; s += 2) {
                for (int i = 1; i <= 4; i++) {
                    box(x, h - 6 + i, c + s * i, x, h - 5 + i, c + s * i, STEEL);
                }
                put(x, h - 2, c + s * 5, wear(x, c + s) < 60 ? GRATE : LAMP);
            }
        }
        for (int x = 60; x <= 124; x += 32) {
            if (near(x - 13, 76, x + 13, 110)) stop(x);
        }
    }

    private void stop(int x) {
        boolean occupied = (x == 92) == (side > 0);
        for (int s = -1; s <= 1; s += 2) {
            int end = x + 9 * s, start = x + 3 * s;
            // Stagger the windbreaks and keep the centre aisle through each bay.
            box(start, 1, 93, end, 1, 93, STEEL);
            box(start, 2, 93, end, 3, 93, AZURE);
            box(start, 1, 93, start, 4, 93, METAL);
            box(end, 1, 93, end, 4, 93, METAL);
            box(start, 4, 93, end, 4, 93, TOP);
            for (int k = 4; k <= 8; k++) {
                int u = x + k * s;
                if (wear(u, 94) < 40) continue;
                put(u, 1, 94, UP_N);
                if ((k & 1) == 0) put(u, 2, 93, WOOD);
            }
            if (x == 60 && side > 0 && s < 0) {
                box(end + 1, 2, 93, end + 2, 3, 93, AIR);
                trolley(end - 2, 94, true);
            }
            int door = x + 4 * s;
            pad(door, 98, door, 102, line);
            pad(door + s, 99, door + s, 102, ICE);
            put(door, 0, 101, BLUE_LAMP);
            int edge = x + 9 * s;
            pad(edge, 104, edge, 109, WHITE);
            pad(edge, 109, edge - s * 2, 109, WHITE);
            for (int i = 0; i < 4; i++) put(edge + s * (i + 1), 0, 105 + i, PALE);
        }
        pad(x - 10, 97, x + 10, 97, ICE);
        pad(x - 8, 103, x + 8, 103, LIGHT);
        // Overhead opportunity charger. Its shoes retract above an empty bay.
        box(x, 1, 101, x, 7, 101, PIPE);
        box(x - 1, 1, 101, x - 1, 3, 101, STEEL);
        put(x - 1, 3, 100, occupied ? AQUA : TINT);
        box(x, 7, 101, x, 7, 107, ZPIPE);
        box(x, 6, 102, x, 6, 103, METAL);
        box(x - 1, 6, 106, x + 1, 6, 107, occupied ? STEEL : GRATE);
        if (occupied) bus(x, 105, side < 0 && x == 124);
    }

    // Low floor, two double doors on the kerb side. The narrow through aisle
    // lies between the single row of folding seats and the open thresholds.
    private void bus(int x, int z, boolean stripped) {
        box(x - 7, 1, z, x + 7, 1, z + 3, WHITE);
        box(x - 6, 1, z + 1, x + 6, 1, z + 2, TILE);
        box(x - 6, 4, z, x + 6, 4, z + 3, WHITE);
        box(x - 3, 5, z + 1, x + 2, 5, z + 2, stripped ? GRATE : METAL);
        for (int i = 0; i <= 3; i += 3) {
            box(x - 6, 2, z + i, x + 6, 3, z + i, NIGHT);
            box(x - 2, 1, z + i, x + 2, 1, z + i, line);
            for (int k = -5; k <= 5; k += 5) {
                put(x + k, 3, z + i, STEEL);
                put(x + k, 2, z + i, METAL);
            }
        }
        for (int s = -1; s <= 1; s += 2) {
            int edge = x + 7 * s;
            box(edge, 2, z, edge, 3, z + 3, s > 0 ? TINT : METAL);
            box(edge, 4, z + 1, edge, 4, z + 2, SLAB);
            put(edge, 1, z, s > 0 ? FROST : RED);
            put(edge, 1, z + 3, s > 0 ? FROST : RED);
            put(x + 3 * s, 1, z, BLACK);
            put(x + 3 * s, 1, z + 3, BLACK);
            box(x + 4 * s, 2, z, x + 5 * s, 3, z, AIR);
            box(x + 4 * s, 1, z - 1, x + 5 * s, 1, z - 1, SLAB);
            box(x + 4 * s, 2, z + 2, x + 4 * s, 3, z + 2, BAR);
        }
        box(x + 6, 2, z + 1, x + 6, 2, z + 2, STEEL);
        put(x + 5, 2, z + 2, WOOD);
        box(x - 2, 2, z + 2, x + 2, 2, z + 2, UP_S);
        box(x - 7, 2, z + 1, x - 7, 2, z + 2, GRATE);
        if (stripped) {
            box(x - 3, 2, z + 3, x - 1, 3, z + 3, AIR);
            put(x - 3, 1, z + 3, RUST);
            box(x - 6, 4, z + 1, x - 5, 4, z + 2, GRATE);
        }
    }

    private void baggage() {
        if (near(198, 62, 308, 118)) {
            for (int u = Math.max(lo, 198); u <= Math.min(308, hi); u++) {
                int clip = Math.max(0, Math.abs(u - 253) - 41);
                pad(u, 62 + clip, u, 118 - clip, u % 14 == 1 ? STONE : TILE);
                put(u, 0, 118 - clip, LIGHT);
                if (u % 9 < 3) put(u, 0, 117 - clip, PALE);
            }
        }
        if (near(206, 65, 300, 97)) sortHall();
        if (near(211, 71, 295, 78)) gallery();
        if (near(218, 79, 288, 109)) carousel();
        if (near(197, 110, 312, 141)) {
            for (int u = Math.max(202, lo); u <= Math.min(304, hi); u++) {
                if (u % 12 < 5) put(u, 0, 123, WHITE);
                if (u % 8 < 4) put(u, 0, 129, PALE);
            }
            // Keep the south steps of the carousel in line with a clear aisle.
            train(side > 0 ? 214 : 202, 113, 4);
            train(side > 0 ? 267 : 261, 134, 3);
            if (near(210, 130, 240, 139)) {
                pad(210, 138, 240, 138, WHITE);
                for (int x = 210; x <= 240; x += 6) {
                    pad(x, 131, x, 138, WHITE);
                    if (x == 216 || x == 234) dolly(x + 3, 134, x == 234);
                }
            }
            mast(201, 137, 13);
            mast(307, 137, 13);
        }
    }

    // A barrel vault over the intake half of the sorter. The southern
    // tangent of the belt is open to the tug road and visible from the tower.
    private void sortHall() {
        for (int z = Math.max(t.z0, 65); z <= Math.min(t.z1, 97); z++) {
            int d = Math.abs(z - 81), h = 15 - d * d / 43;
            boolean step = (d + 1) * (d + 1) / 43 != d * d / 43;
            for (int u = Math.max(206, lo); u <= Math.min(300, hi); u++) {
                int bay = Math.floorMod(u - 211, 14);
                boolean rib = bay == 0 || u == 206 || u == 300;
                boolean exposed = side > 0 && u > 267 && u < 281 && z >= 84;
                if (rib || d == 16) {
                    box(u, h - 1, z, u, h, z, rib ? STEEL : METAL);
                    put(u, h + 1, z, SLAB);
                } else if (!exposed || step) {
                    PortBlock b = d <= 2 || bay == 1 ? FROST : d < 13 ? LIGHT : WHITE;
                    put(u, h, z, exposed ? XPIPE : b);
                    if (step) put(u, h - 1, z, METAL);
                }
            }
        }
        if (near(211, 67, 295, 67)) {
            box(211, 1, 67, 295, 2, 67, BRICK);
            box(211, 3, 67, 295, 5, 67, TINT);
            box(211, 6, 67, 295, 6, 67, line);
            box(211, 7, 67, 295, 10, 67, AZURE);
            for (int x = 218; x <= 288; x += 35) {
                box(x - 3, 1, 67, x + 3, 5, 67, AIR);
                box(x - 3, 6, 67, x + 3, 6, 67, METAL);
            }
        }
        for (int x = 211; x <= 295; x += 14) {
            if (!near(x - 1, 67, x + 1, 95)) continue;
            box(x, 1, 67, x, 11, 67, PIPE);
            if ((x - 211) % 28 == 0) {
                box(x, 1, 94, x, 12, 94, PIPE);
                box(x - 1, 1, 94, x + 1, 2, 94, STEEL);
                box(x, 9, 93, x, 10, 93, METAL);
                box(x, 10, 92, x, 11, 92, METAL);
            }
            box(x, 12, 76, x, 12, 85, ZPIPE);
            put(x, 13, 81, STEEL);
            put(x, 11, 81, wear(x, 81) < 48 ? GRATE : LAMP);
        }
        box(211, 10, 94, 295, 10, 94, XPIPE);
    }

    private void gallery() {
        box(218, 6, 71, 288, 6, 78, METAL);
        box(218, 6, 73, 288, 6, 76, TILE);
        for (int z = 71; z <= 78; z += 7) {
            box(218, 5, z, 288, 5, z, XPIPE);
            box(218, 7, z, 288, 7, z, AZURE);
            for (int u = 225; u <= 281; u += 14) {
                if (u != 253) box(u, 1, z, u, 5, z, PIPE);
                put(u, 7, z, STEEL);
                if (z == 78 && u != 253) {
                    put(u, 8, z - 1, TINT);
                    put(u, 7, z - 1, GRATE);
                }
            }
        }
        for (int s = -1; s <= 1; s += 2) {
            int end = 253 + 35 * s;
            PortBlock up = side * s > 0 ? UP_W : UP_E;
            box(end, 7, 72, end, 7, 72, STEEL);
            box(end, 7, 77, end, 7, 77, STEEL);
            for (int y = 1; y <= 6; y++) {
                int u = end + (7 - y) * s;
                if (y > 1) box(u, y - 1, 73, u, y - 1, 76, STEEL);
                box(u, y, 73, u, y, 76, up);
                for (int z = 72; z <= 77; z += 5) {
                    box(u, 1, z, u, y, z, METAL);
                    put(u, y + 1, z, y == 1 || y == 6 ? STEEL : AZURE);
                }
            }
        }
    }

    // Two intake hoods feed one racetrack. Use squared distance to the
    // centre segment, so the end curves meet both straight belt runs.
    private void carousel() {
        for (int u = Math.max(218, lo); u <= Math.min(288, hi); u++) {
            int du = Math.max(0, Math.abs(u - 253) - 22);
            for (int z = Math.max(83, t.z0); z <= Math.min(109, t.z1); z++) {
                int r = du * du + (z - 96) * (z - 96);
                if (r >= 144 && r <= 169) put(u, 0, z, PALE);
                if (r < 49 || r > 121) continue;
                boolean edge = r < 64 || r > 100;
                PortBlock belt = (du > 0 ? z : u) % 5 == 0 ? GRATE : BLACK;
                put(u, 1, z, edge ? METAL : belt);
            }
        }
        for (int x = 239; x <= 267; x += 28) {
            if (!near(x - 4, 79, x + 4, 90)) continue;
            box(x - 2, 1, 79, x + 2, 1, 86, GRATE);
            box(x - 1, 1, 79, x + 1, 1, 86, DARK);
            for (int s = -1; s <= 1; s += 2) {
                int u = x + s * 3;
                box(u, 1, 79, u, 4, 84, STEEL);
                box(u, 2, 84, u, 4, 84, METAL);
                put(u, 4, 85, s > 0 ? GOLD : AMBER);
                put(x + s * 2, 2, 85, RUST);
            }
            box(x - 3, 5, 79, x + 3, 5, 84, WHITE);
            box(x - 2, 4, 84, x + 2, 4, 84, TINT);
            box(x - 2, 5, 81, x + 2, 5, 82, GRATE);
            put(x + 1, 2, 83, MUD);
        }
        if (near(228, 87, 278, 106)) {
            for (int u = 231; u <= 275; u += 4) {
                int k = wear(u, 105);
                if (k >= 104 || u >= 250 && u <= 255) continue;
                int z = k < 68 ? 105 : 87;
                put(u, 2, z, k < 20 ? ICE : k < 58 ? MUD : RUST);
                if ((k & 3) == 1) put(u + 1, 2, z, DARK);
            }
        }
        // Steps over the low return belt into the service island.
        for (int z = 101; z <= 108; z += 7) {
            box(251, 1, z, 255, 1, z, z == 101 ? UP_S : UP_N);
            box(251, 1, z == 101 ? 102 : 107, 255, 1, z == 101 ? 102 : 107, YELLOW);
        }
    }

    private void train(int x, int z, int count) {
        int tractor = x + 6 * count + 2;
        if (!near(x - 2, z - 1, tractor + 2, z + 1)) return;
        box(x, 1, z, tractor - 2, 1, z, XPIPE);
        for (int i = 0; i < count; i++) {
            int u = x + 6 * i;
            if (near(u - 2, z - 1, u + 2, z + 1)) dolly(u, z, wear(u, z) < 144);
        }
        tug(tractor, 0, z, false);
    }

    private void dolly(int x, int z, boolean loaded) {
        box(x - 2, 1, z - 1, x + 2, 1, z + 1, GRATE);
        for (int s = -1; s <= 1; s += 2) {
            put(x - 1, 1, z + s, BLACK);
            put(x + 1, 1, z + s, BLACK);
            put(x - 2, 2, z + s, BAR);
            put(x + 2, 2, z + s, BAR);
        }
        if (loaded) {
            box(x - 1, 2, z - 1, x + 1, 2, z + 1, METAL);
            box(x - 1, 3, z, x + 1, 3, z + 1, LIGHT);
            box(x, 2, z - 1, x, 3, z + 1, ICE);
        }
    }

    private void tug(int x, int y, int z, boolean bare) {
        box(x - 2, y + 1, z - 1, x + 2, y + 1, z + 1, bare ? STEEL : ORANGE);
        for (int s = -1; s <= 1; s += 2) {
            put(x - 1, y + 1, z + s, BLACK);
            put(x + 1, y + 1, z + s, bare ? GRATE : BLACK);
            put(x + 2, y + 1, z + s, FROST);
            put(x, y + 2, z + s, BAR);
        }
        put(x + 2, y + 1, z, GRATE);
        box(x - 2, y + 2, z - 1, x - 1, y + 2, z + 1, bare ? GRATE : RUST);
        put(x, y + 2, z, WOOD);
        if (bare) return;
        box(x + 1, y + 2, z - 1, x + 1, y + 2, z + 1, AZURE);
        box(x - 1, y + 3, z - 1, x + 1, y + 3, z + 1, SLAB);
    }

    private void workshop() {
        if (near(331, 64, 416, 112)) {
            for (int x = Math.max(lo, 331); x <= Math.min(hi, 416); x++) {
                int clip = Math.max(0, Math.abs(x - 373) - 32);
                pad(x, 64 + clip, x, 112 - clip, TILE);
                put(x, 0, 64 + clip, LIGHT);
            }
        }
        if (near(338, 69, 408, 106)) {
            for (int x = 351; x <= 395; x += 22) {
                if (near(x - 11, 69, x + 11, 106)) serviceBay(x);
            }
            for (int x = 340; x <= 406; x += 22) {
                if (!near(x - 2, 69, x + 2, 106)) continue;
                box(x, 8, 69, x, 8, 106, ZPIPE);
                for (int z = 73; z <= 103; z += 15) {
                    box(x - 1, 1, z, x + 1, 1, z, SLATE);
                    box(x, 2, z, x, 8, z, PIPE);
                    box(x, 2, z, x, 3, z, YELLOW);
                    box(x - 1, 6, z, x + 1, 7, z, METAL);
                    box(x - 2, 7, z, x + 2, 7, z, STEEL);
                }
                put(x, 6, 104, wear(x, 103) < 100 ? GOLD : AMBER);
            }
            for (int x = 340; x <= 406; x += 66) {
                box(x, 1, 74, x, 2, 102, SLATE);
                box(x, 3, 74, x, 6, 102, TINT);
                box(x, 7, 74, x, 7, 102, METAL);
                box(x, 1, 80, x, 5, 84, AIR);
                box(x, 1, 95, x, 5, 99, AIR);
                box(x, 1, 88, x, 7, 88, PIPE);
            }
        }
        if (near(329, 114, 422, 141)) {
            // Keep the manoeuvring apron in front of all three doors empty.
            for (int x = Math.max(lo, 335); x <= Math.min(hi, 415); x++) {
                if (x % 10 < 4) put(x, 0, 117, PALE);
                if (x % 9 < 6) put(x, 0, 124, WHITE);
            }
            for (int x = 346; x <= 400; x += 9) {
                if (!near(x - 4, 126, x + 4, 139)) continue;
                pad(x - 4, 127, x - 4, 138, WHITE);
                pad(x + 4, 127, x + 4, 138, WHITE);
                pad(x - 3, 138, x + 3, 138, WHITE);
                pad(x - 1, 136, x + 1, 136, YELLOW);
                if (wear(x, 132) < 90 || x == 373) tug(x, 0, 132, x == 373);
            }
            mast(333, 137, 13);
            mast(418, 137, 13);
        }
    }

    // Three north-lit repair bays. Raised clerestories, exposed crane tracks,
    // and open ends give the shop a different silhouette from the sort hall.
    private void serviceBay(int x) {
        boolean lift = x == (side > 0 ? 351 : 395);
        boolean stripped = x == (side > 0 ? 395 : 351);
        for (int u = Math.max(lo, x - 10); u <= Math.min(hi, x + 10); u++) {
            int d = Math.abs(u - x);
            int y = 13 - (d * d + 10) / 22;
            boolean roofLost = stripped && u > x && d < 9;
            for (int z = Math.max(t.z0, 69); z <= Math.min(t.z1, 106); z++) {
                boolean truss = z == 73 || z == 88 || z == 103;
                if (roofLost && z > 88 && z < 103 && d != 5) continue;
                if (truss || z == 69 || z == 106) {
                    box(u, y - 1, z, u, y, z, truss ? ZPIPE : WHITE);
                    put(u, y + 1, z, SLAB);
                } else if (d == 3) {
                    box(u, y - 1, z, u, y, z, FROST);
                } else if (d < 3) {
                    put(u, y, z, AZURE);
                } else {
                    put(u, y, z, roofLost && d == 5 ? ZPIPE : d >= 9 ? METAL : LIGHT);
                    if ((d * d + 10) / 22 != ((d + 1) * (d + 1) + 10) / 22) put(u, y - 1, z, METAL);
                }
            }
            if (near(u, 73, u, 73)) {
                box(u, 1, 73, u, 3, 73, BRICK);
                box(u, 4, 73, u, 6, 73, TINT);
                if (y >= 9) box(u, 7, 73, u, y - 2, 73, LIGHT);
                put(u, 7, 73, line);
            }
        }
        box(x - 2, 1, 73, x + 2, 5, 73, AIR);
        box(x - 10, 7, 103, x + 10, 8, 103, STEEL);
        box(x - 8, 7, 104, x + 8, 7, 104, WHITE);
        if (stripped) {
            for (int i = 0; i < 4; i++) box(x + 2 + i, 6 - i, 103, x + 8, 6 - i, 103, GRATE);
        }
        if (near(x - 10, 75, x + 10, 102)) {
            for (int s = -1; s <= 1; s += 2) {
                int u = x + 5 * s;
                pad(u, 82, u, 101, PALE);
                pad(x + 2 * s, 86, x + 2 * s, 96, GRATE);
                box(u, 8, 76, u, 8, 102, ZPIPE);
                for (int z = 77; z <= 101; z += 12) {
                    box(u, 9, z, u, 11, z, BAR);
                    put(u, 7, z, wear(u, z) < 80 ? FROST : LAMP);
                }
            }
            box(x - 5, 7, 91, x + 5, 7, 91, YELLOW);
            box(x - 1, 6, 91, x + 1, 6, 91, STEEL);
            box(x, lift ? 5 : 4, 91, x, 5, 91, BAR);
            if (lift) {
                for (int s = -1; s <= 1; s += 2) {
                    box(x - 1, 1, 91 + s, x + 1, 1, 91 + s, STEEL);
                    put(x, 2, 91 + s, YELLOW);
                }
                tug(x, 2, 91, true);
                put(x, 4, 91, GRATE);
                put(x + 3, 1, 95, BLACK);
                put(x + 4, 1, 95, SLAB);
            } else if (!stripped) {
                tug(x, 0, 91, false);
            }
            box(x - 9, 1, 76, x - 4, 1, 77, METAL);
            box(x - 9, 2, 76, x - 4, 2, 76, WOOD);
            put(x - 5, 2, 77, GRATE);
            box(x + 4, 1, 76, x + 9, 1, 76, STEEL);
            box(x + 4, 3, 76, x + 9, 3, 76, STEEL);
            for (int k = 4; k <= 9; k++) {
                put(x + k, 2, 76, k == 4 || k == 9 ? METAL : BLACK);
                if (k % 3 == 0) put(x + k, 4, 76, BLACK);
            }
        }
    }

    // Low equipment pockets beyond the tips of the two piers. The strip at
    // 535 remains open from the bridge service lanes to the transverse road.
    private void staging() {
        if (near(449, 121, 516, 142)) {
            pocket(454, 510);
            mobileSteps(side < 0 ? 467 : 495);
            tug(side < 0 ? 493 : 469, 0, 131, false);
            mast(452, 139, 10);
        }
        if (near(575, 121, 646, 142)) {
            pocket(578, 635);
            train(side < 0 ? 590 : 606, 131, 3);
            if (side > 0) {
                dolly(585, 131, false);
                dolly(591, 131, true);
            }
            mast(642, 139, 10);
        }
        if (near(670, 122, 697, 140)) {
            pocket(670, 697);
            if (side < 0) mobileSteps(684);
        }
    }

    private void pocket(int a, int b) {
        pad(a, 123, b, 139, TILE);
        pad(a, 123, b, 123, PALE);
        pad(a, 124, a, 139, WHITE);
        pad(b, 124, b, 139, WHITE);
        for (int u = Math.max(lo, a + 1); u <= Math.min(hi, b - 1); u++) {
            if (u % 8 < 4) put(u, 0, 139, WHITE);
            if (Math.min(u - a, b - u) <= 4) {
                for (int z = Math.max(124, t.z0); z <= Math.min(138, t.z1); z++) {
                    if ((u + z) % 5 == 0) put(u, 0, z, PALE);
                }
            }
        }
    }

    // Towable boarding stairs parked with the ramp deployed. The glass
    // cheeks start beside the first tread and wrap the upper landing.
    private void mobileSteps(int x) {
        if (!near(x - 6, 128, x + 5, 134)) return;
        box(x - 3, 1, 129, x + 4, 1, 133, STEEL);
        for (int s = -1; s <= 1; s += 2) {
            int z = 131 + s * 2;
            put(x - 2, 1, z, BLACK);
            put(x + 3, 1, z, BLACK);
            put(x + 4, 1, z, ORANGE);
            box(x + 3, 2, z, x + 3, 5, z, PIPE);
            box(x, 6, z, x + 4, 6, z, WHITE);
            box(x, 7, z, x + 4, 7, z, AZURE);
        }
        box(x, 6, 130, x + 4, 6, 132, GRATE);
        box(x + 4, 7, 130, x + 4, 7, 132, METAL);
        for (int i = 0; i < 6; i++) {
            int u = x - 6 + i;
            box(u, i + 1, 130, u, i + 1, 132, side > 0 ? UP_E : UP_W);
            for (int z = 129; z <= 133; z += 4) {
                if (i > 0) put(u, i, z, STEEL);
                put(u, i + 1, z, WHITE);
                put(u, i + 2, z, AZURE);
            }
        }
    }
}
