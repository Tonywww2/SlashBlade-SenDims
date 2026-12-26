package com.tonywww.slashblade_sendims.worldgen.mega.airport;

import static com.tonywww.slashblade_sendims.worldgen.mega.airport.PortBlock.*;

/** The two north terminals. Local x increases from the forecourt towards the apron. */
final class MoonTerminals {
    private static final int CENTER = -600;

    private final PortTile t;
    private final int side, lo, hi;
    private final boolean east;
    private final int back, north, south, tipN, tipS;
    private final PortBlock accent, stripe;

    static void build(PortTile t) {
        if (t.near(-530, -1284, -210, 83)) new MoonTerminals(t, -1).place();
        if (t.near(210, -1306, 530, 105)) new MoonTerminals(t, 1).place();
    }

    private MoonTerminals(PortTile t, int side) {
        this.t = t;
        this.side = side;
        east = side > 0;
        lo = east ? t.x0 : -t.x1;
        hi = east ? t.x1 : -t.x0;
        back = east ? 353 : 351;
        north = east ? -807 : -800;
        south = east ? -394 : -401;
        tipN = east ? -1302 : -1280;
        tipS = east ? 101 : 79;
        accent = east ? CYAN : BLUE;
        stripe = east ? PALE : SKY;
    }

    private boolean near(int a, int n, int b, int s) {
        return t.near(side * a, n, side * b, s);
    }

    private void box(int a, int y, int n, int b, int top, int s, PortBlock material) {
        t.box(side * a, y, n, side * b, top, s, material);
    }

    private void put(int x, int y, int z, PortBlock material) {
        t.set(side * x, y, z, material);
    }

    private void pad(int a, int n, int b, int s) {
        t.pad(side * a, n, side * b, s, TILE);
    }

    // First member of a regular series in the requested inclusive range, also for negative Z.
    private static int first(int start, int step, int lower) {
        return lower <= start ? start : lower + Math.floorMod(start - lower, step);
    }

    private int wear(int x, int z) {
        long k = t.seed ^ (side * x * 0x9E3779B97F4A7C15L) ^ (z * 0xD1B54A32D192ED03L);
        k = (k ^ (k >>> 30)) * 0xBF58476D1CE4E5B9L;
        k = (k ^ (k >>> 27)) * 0x94D049BB133111EBL;
        return (int) (k ^ (k >>> 31)) & 255;
    }

    private void place() {
        if (near(210, north - 5, back + 5, south + 5)) hall();
        if (near(466, tipN - 4, 530, tipS + 4)) pier();
        if (near(back, CENTER - 114, 466, CENTER + 114)) {
            link(CENTER - 96, east ? 16 : 14);
            if (east) link(CENTER, 21);
            link(CENTER + 96, east ? 16 : 14);
        }
    }

    // Each level has uninterrupted cross aisles on the 48 m grid. The circulation cores,
    // counters and baggage plant occupy the intervening bays.
    private void hall() {
        if (near(216, north, back, south)) {
            pad(216, north, back, south);
            for (int y = 0; y <= 12; y += 6) {
                if (y != 0) box(216, y, north, back, y, south, SMOOTH);
                promenade(228, y, north, south);
                promenade(290, y, north, south);
                promenade(344, y, north, south);
                PortBlock guide = y == 6 ? ICE : stripe;
                boolean split = !east && y > 0;
                for (int z = first(-792, 48, t.z0 - 6); z <= Math.min(-408, t.z1 + 6); z += 48) {
                    box(216, y, z - 5, back, y, z + 5, LIGHT);
                    box(216, y, z - 6, back, y, z - 6, STEEL);
                    box(216, y, z + 6, back, y, z + 6, STEEL);
                    box(216, y, z, split && z == CENTER ? 290 : back, y, z, guide);
                }
                // T1 has no middle gallery. Turn at the promenade before the screening bays.
                if (split && lo <= 290 && hi >= 290) {
                    box(290, y, CENTER - 96, 290, y, CENTER + 96, guide);
                    for (int z = CENTER - 96; z <= CENTER + 96; z += 96) put(290, y, z, BLUE_LAMP);
                }
            }
            facade(216, north, south, 23);
            facade(back, north, south, 23);
            endWall(216, back, north, 23);
            endWall(216, back, south, 23);
            for (int c = first(-768, 48, t.z0 - 18); c <= Math.min(-432, t.z1 + 18); c += 48) {
                hallBay(c);
            }
            if (near(243, -618, 282, -582)) {
                centerpiece();
                if (near(252, CENTER - 10, 276, CENTER + 10)) transfer();
            }
            for (int z = CENTER - 96; z <= CENTER + 96; z += 96) {
                if (near(216, z - 10, 221, z + 10)) forecourt(z);
            }
        }
        hallRoof();
        if (east) {
            for (int z = first(-761, 46, t.z0 - 12); z <= Math.min(-439, t.z1 + 12); z += 46) {
                for (int x = 230; x <= 338; x += 54) if (near(x - 2, z - 12, x + 2, z + 12)) fork(x, z);
            }
        } else {
            for (int z = first(-780, 24, t.z0 - 1); z <= Math.min(-420, t.z1 + 1); z += 24) {
                for (int x = 230; x <= 338; x += 54) {
                    if (near(x - 2, z - 1, x + 2, z + 1)) column(x, z, chord(x));
                }
            }
        }
    }

    private void promenade(int x, int y, int n, int s) {
        if (hi < x - 3 || lo > x + 3) return;
        box(x - 3, y, n, x + 3, y, s, LIGHT);
        box(x - 3, y, n, x - 3, y, s, accent);
        box(x + 3, y, n, x + 3, y, s, stripe);
        for (int z = first(n + 8, 16, t.z0); z <= Math.min(s, t.z1); z += 16) {
            put(x - 3, y, z, wear(x + y, z) < 55 ? GRATE : BLUE_LAMP);
            if (y < 12) {
                // Beyond the mezzanine edge these lights cantilever from the balcony fascia.
                if (x == 506) box(x - 3, y + 5, z, x - 2, y + 5, z, XPIPE);
                box(x - 1, y + 5, z, x + 1, y + 5, z, wear(x, z) < 42 ? METAL : FROST);
            }
        }
    }

    // Plinth, dark ribbon windows, aluminium spandrels and a taller upper curtain wall.
    private void facade(int x, int n, int s, int top) {
        if (lo > x || hi < x) return;
        box(x, 1, n, x, 1, s, SLATE);
        box(x, 2, n, x, 4, s, TINT);
        box(x, 5, n, x, 6, s, METAL);
        box(x, 7, n, x, 10, s, AZURE);
        box(x, 11, n, x, 11, s, STEEL);
        box(x, 12, n, x, 12, s, WHITE);
        box(x, 13, n, x, top, s, AZURE);
        box(x, 17, n, x, 17, s, ICE);
        for (int z = first(n, 6, t.z0); z <= Math.min(s, t.z1); z += 6) {
            boolean heavy = (z - n) % 24 == 0;
            box(x, 1, z, x, top, z, heavy ? WHITE : METAL);
            if (heavy) box(x, 1, z, x, 2, z, ROCK);
        }
        // Old opaque patches and oxidised window saddles, above all door heads.
        if (top > 18) {
            for (int z = Math.max(n, t.z0); z <= Math.min(s, t.z1); z++) {
                int pane = (z - n) / 6;
                if (wear(x, pane) >= 39) continue;
                int j = (z - n) % 6;
                if (j == 0) box(x, 18, z, x, 19, z, RUST);
                else box(x, 18, z, x, 18 + Math.abs(3 - j), z, j == 1 ? STEEL : TINT);
            }
        }
    }

    private void endWall(int a, int b, int z, int top) {
        if (z < t.z0 || z > t.z1) return;
        box(a, 1, z, b, 5, z, METAL);
        box(a, 2, z, b, 3, z, NIGHT);
        box(a, 7, z, b, top, z, AZURE);
        box(a, 11, z, b, 12, z, WHITE);
        box(a, 17, z, b, 17, z, STEEL);
        for (int x = first(a, 6, lo); x <= Math.min(hi, b); x += 6) {
            box(x, 1, z, x, top, z, (x - a) % 24 == 0 ? WHITE : METAL);
        }
    }

    private void forecourt(int z) {
        for (int y = 0; y <= 12; y += 6) {
            box(216, y, z - 8, 221, y, z + 8, SMOOTH);
            box(216, y + 1, z - 7, 216, y + 4, z + 7, AIR);
            for (int d = -1; d <= 1; d += 2) {
                int edge = z + d * 8;
                box(216, y + 1, edge, 220, y + 4, edge, FROST);
                box(216, y + 1, edge, 216, y + 4, edge, WHITE);
                box(220, y + 1, edge, 220, y + 4, edge, STEEL);
                box(217, y, edge - d, 221, y, edge - d, accent);
                put(216, y + 4, edge, BLUE_LAMP);
            }
            box(216, y + 5, z - 9, 220, y + 5, z + 9, WHITE);
            box(216, y + 5, z - 7, 216, y + 5, z + 7, accent);
            box(218, y + 5, z - 3, 218, y + 5, z + 3, FROST);
            put(218, y + 5, z, LAMP);
        }
    }

    // T1 is a single extruded gull section. The bottom tie sags between the three bearings.
    private static int gull(int x) {
        int a = Math.abs(x - 284) - 55;
        return 44 - (14 * a * a + 1512) / 3025;
    }

    private static int chord(int x) {
        int d = Math.min(62, Math.abs(x - 284));
        return 27 + d * (d - 37) / 150;
    }

    private static int wave(int z) {
        return (int) Math.round(5.0 + 5.0 * Math.cos((z - CENTER) * (Math.PI / 23.0)));
    }

    private static int crown(int x) {
        int d = x - 285;
        return 4 - (d * d + 625) / 1250;
    }

    private void hallRoof() {
        int last = back + 5;
        for (int z = Math.max(t.z0, north - 5); z <= Math.min(t.z1, south + 5); z++) {
            int swell = east ? wave(z) : 0;
            int phase = Math.abs(Math.floorMod(z - CENTER + 23, 46) - 23);
            boolean frame = east ? phase == 12 : Math.floorMod(z - CENTER, 24) == 12;
            boolean end = z == north || z == south;
            boolean edge = z <= north - 4 || z >= south + 4;
            for (int x = Math.max(lo, 210); x <= Math.min(hi, last); x++) {
                int roof = east ? 31 + swell + crown(x) : gull(x);
                boolean lip = edge || x <= 211 || x >= last - 1;
                int dx = Math.abs(x - (east ? 285 : 284));
                boolean light = east ? (phase <= 2 && dx < 62) || Math.abs(dx - 29) <= 1
                                     : (dx <= 3 || Math.abs(dx - 42) <= 2) && !frame;
                boolean seam = east ? phase == 23 || dx % 18 == 0 : dx % 14 == 0;
                PortBlock skin = east ? WHITE : SKY;
                if (seam) skin = east ? LIGHT : BLUE;
                if (frame || lip) skin = WHITE;
                if (light && !lip) skin = frame ? FROST : AZURE;
                if ((end && x >= 216 && x <= back) || ((x == 216 || x == back) && z >= north && z <= south)) {
                    boolean post = end ? (x - 216) % 6 == 0 : (z - north) % 6 == 0;
                    box(x, 24, z, x, roof - 2, z, post ? METAL : TINT);
                    put(x, 25, z, post ? WHITE : ICE);
                }
                put(x, roof - 1, z, lip || frame ? WHITE : light ? GLASS : LIGHT);
                put(x, roof, z, skin);
                if (frame) {
                    box(x, roof - 3, z, x, roof - 2, z, WHITE);
                    if (!east) {
                        int tie = chord(x);
                        box(x, tie - 1, z, x, tie, z, METAL);
                        if (dx % 5 == 0) {
                            box(x, tie, z, x, roof - 3, z, WHITE);
                            put(x, tie - 1, z, WHITE);
                            if (dx % 15 == 0) put(x, tie - 2, z, wear(x, z) < 54 ? STEEL : LAMP);
                        }
                    }
                }
                if (east && (x == 230 || x == 284 || x == 338)) {
                    box(x, roof - 3, z, x, roof - 2, z, METAL);
                }
                if (lip) put(x, roof - 2, z, accent);
                if (!lip && !frame && !light && wear(x >> 2, z >> 3) < 10) {
                    put(x, roof, z, wear(x, z) < 36 ? METAL : LIGHT);
                }
            }
        }
    }

    private void column(int x, int z, int top) {
        box(x - 1, 1, z, x + 1, top, z, WHITE);
        box(x, 1, z - 1, x, top, z + 1, METAL);
        for (int y = 0; y <= 12; y += 6) {
            box(x - 1, y + 1, z - 1, x + 1, y + 1, z + 1, ROCK);
            box(x - 1, y + 2, z, x + 1, y + 2, z, accent);
            if (y < 12) box(x - 2, y + 5, z - 1, x + 2, y + 5, z + 1, WHITE);
        }
        box(x - 2, top - 1, z, x + 2, top, z, WHITE);
    }

    private void fork(int x, int z) {
        int base = 22 + crown(x);
        column(x, z, base);
        for (int p = Math.max(t.z0, z - 11); p <= Math.min(t.z1, z + 11); p++) {
            int d = Math.abs(p - z);
            int y = base + d;
            box(x - 1, y - 1, p, x + 1, y, p, WHITE);
            put(x, y + 1, p, STEEL);
            if (d == 11) box(x - 1, y, p, x + 1, 30 + wave(p) + crown(x), p, WHITE);
            if (d == 6) put(x, y - 2, p, wear(x, p) < 45 ? TINT : LAMP);
        }
    }

    private void hallBay(int c) {
        int dir = c < CENTER ? -1 : 1;
        // The baggage halls have a much finer column grid than the free-span check-in hall.
        for (int z = c - 17; z <= c + 17; z += 34) {
            if (z < t.z0 || z > t.z1) continue;
            for (int x = first(248, 38, lo); x <= Math.min(hi, 324); x += 38) {
                box(x, 1, z, x, 11, z, METAL);
                put(x, 1, z, ROCK);
                put(x, 7, z, ROCK);
            }
            for (int y = 5; y <= 11; y += 6) {
                box(217, y, z, back - 1, y, z, LIGHT);
                for (int x = first(233, 18, lo - 1); x <= Math.min(hi + 1, back - 2); x += 18) {
                    box(x - 1, y, z, x + 1, y, z, FROST);
                    put(x, y, z, wear(x + y, z) < 68 ? TINT : LAMP);
                }
            }
        }
        if (near(238, c - 9, 244, c + 9)) stairs(241, c, dir);
        if (near(328, c - 9, 334, c + 9)) stairs(331, c, -dir);
        if (near(221, c - 16, 225, c + 16)) {
            for (int y = 0; y <= 12; y += 6) {
                seats(223, y, c - 11, 1, false);
                seats(223, y, c + 11, 1, false);
                kiosks(223, y, c);
            }
        }
        if (near(248, c - 17, 279, c + 17)) {
            if (Math.abs(c - CENTER) == 24) {
                lightCourt(c);
            } else {
                checkIn(c);
                reclaim(c);
                sorter(c);
            }
        }
        if (near(296, c - 17, 322, c + 17)) {
            screening(c, 12);
            if (Math.abs(c - CENTER) <= 72) screening(c, 6);
            else serviceRoom(300, 6, c, c < CENTER ? 1 : 0);
            serviceRoom(300, 0, c, 2);
            for (int d = -1; d <= 1; d += 2) {
                kiosks(320, 6, c + d * 11);
                seats(320, 0, c + d * 10, 1, false);
            }
        }
    }

    // Two straight flights rise away from the interchange. The five-block middle landing
    // opens on BOTH sides. Only the uphill floor is pierced, never the slab at the foot.
    private void stairs(int x, int c, int dir) {
        for (int y = 0; y <= 6; y += 6) {
            int start = c + dir * (y == 0 ? -8 : 3);
            box(x - 2, y + 6, start, x + 2, y + 6, start + 4 * dir, AIR);
            box(x - 3, y + 7, start - dir, x + 3, y + 7, start - dir, FROST);
            for (int i = 0; i < 6; i++) {
                int z = start + dir * i;
                int h = y + i + 1;
                if (i > 0) box(x - 2, y + 1, z, x + 2, h - 1, z, METAL);
                box(x - 2, h, z, x + 2, h, z, dir > 0 ? UP_S : UP_N);
                for (int d = -3; d <= 3; d += 6) {
                    box(x + d, y + 1, z, x + d, h, z, STEEL);
                    box(x + d, h + 1, z, x + d, y + 7, z, AZURE);
                    put(x + d, h, z, i == 0 || i == 5 ? BLUE_LAMP : stripe);
                }
            }
            box(x - 2, y, start - dir, x + 2, y, start - dir, GRATE);
            box(x - 2, y + 6, start + dir * 6, x + 2, y + 6, start + dir * 6, GRATE);
        }
        box(x - 3, 6, c, x + 3, 6, c, accent);
    }

    // Twin octagonal light wells flank the unbroken bridge through the centre doors.
    private void lightCourt(int c) {
        for (int x = Math.max(lo, 251); x <= Math.min(hi, 277); x++) {
            for (int z = Math.max(t.z0, c - 13); z <= Math.min(t.z1, c + 13); z++) {
                int a = Math.abs(x - 264), b = Math.abs(z - c);
                if (a + b > 20) continue;
                boolean rim = a == 13 || b == 13 || a + b == 20;
                for (int y = 6; y <= 12; y += 6) {
                    put(x, y, z, rim ? STEEL : AIR);
                    if (rim) put(x, y + 1, z, (a + b) % 5 == 0 ? WHITE : AZURE);
                }
                int r = a * a + b * b;
                if (rim || (r >= 83 && r < 102)) put(x, 0, z, accent);
                if (r < 67) put(x, 0, z, r < 40 ? MUD : PALE);
                if (r < 34 && r > 21 && a * b > 3) put(x, 1, z, SLAB);
            }
        }
        // Worn bearings of the two old lift capsules. The surviving halves face one another.
        box(262, 1, c - 2, 266, 1, c + 2, STEEL);
        box(263, 2, c - 1, 265, 2, c + 1, METAL);
        int d = c < CENTER ? -1 : 1;
        box(263, 2, c + 2 * d, 265, 4, c + 2 * d, TINT);
        for (int p = 262; p <= 266; p += 4) {
            box(p, 2, c, p, 4, c + d, WHITE);
            put(p, 3, c - d, AQUA);
            put(p, 5, c + d, METAL);
        }
        box(263, 5, c, 265, 5, c + 2 * d, WHITE);
        put(264, 5, c, BLUE_LAMP);
        box(263, 1, c - 2 * d, 265, 1, c - 2 * d, SLAB);
    }

    // Two shallow arcs of transfer desks on the bridge, clear of both balustrades.
    private void transfer() {
        for (int d = -1; d <= 1; d += 2) {
            for (int x = Math.max(lo, 252); x <= Math.min(hi, 276); x++) {
                int a = Math.abs(x - 264);
                int z = CENTER + d * (6 + a * a / 42);
                for (int y = 0; y <= 12; y += 6) {
                    put(x, y, z - d, accent);
                    put(x, y + 1, z, a <= 3 ? WHITE : WOOD);
                    if (a == 4 || a == 9) put(x, y + 2, z, wear(x + y, z) < 72 ? NIGHT : AQUA);
                    if (a == 11) box(x, y + 2, z, x, y + 4, z, PIPE);
                    put(x, y + 5, z, a == 0 ? LAMP : WHITE);
                    put(x, y + 5, z + d, a == 7 ? BLUE_LAMP : METAL);
                }
            }
        }
    }

    private void centerpiece() {
        if (!east) {
            // A crescent cut out of a pale disc, still hanging in its bronze orbital race.
            if (!near(262, CENTER - 10, 266, CENTER + 10)) return;
            for (int z = Math.max(t.z0, CENTER - 10); z <= Math.min(t.z1, CENTER + 10); z++) {
                int u = z - CENTER;
                for (int v = -10; v <= 10; v++) {
                    int r = u * u + v * v;
                    if (r >= 78 && r <= 108) {
                        put(264, 26 + v, z, wear(v, z) < 25 ? RUST : METAL);
                        put(263, 26 + v, z, (u == 0 || v == 0) ? AMBER : GOLD);
                    } else if (r <= 53 && (u - 4) * (u - 4) + (v - 2) * (v - 2) > 47) {
                        box(263, 26 + v, z, 264, 26 + v, z, r < 38 ? PALE : WHITE);
                    }
                }
                if (Math.abs(u) == 6) box(264, 34, z, 264, gull(264) - 1, z, BAR);
            }
            box(262, 24, CENTER - 9, 266, 24, CENTER - 9, STEEL);
            box(262, 24, CENTER + 9, 266, 24, CENTER + 9, STEEL);
            box(264, 25, CENTER - 9, 264, 25, CENTER - 6, METAL);
            return;
        }
        // Suspended stripped survey glider. One skin panel is missing between the spars.
        box(250, 23, CENTER - 1, 277, 25, CENTER + 1, WHITE);
        box(246, 24, CENTER, 280, 24, CENTER, METAL);
        box(251, 26, CENTER - 1, 257, 26, CENTER + 1, NIGHT);
        box(253, 27, CENTER, 256, 27, CENTER, AZURE);
        box(259, 22, CENTER - 1, 272, 22, CENTER + 1, STEEL);
        for (int z = Math.max(t.z0, CENTER - 16); z <= Math.min(t.z1, CENTER + 16); z++) {
            int d = Math.abs(z - CENTER);
            if (d < 2) continue;
            int a = 257 + d / 2, b = 269 + d / 5, h = 24 + d / 7;
            if (z < CENTER || d < 6 || d > 12 || d % 3 == 0) box(a, h, z, b, h, z, WHITE);
            box(a, h - 1, z, a + 1, h, z, METAL);
            box(b, h - 1, z, b, h, z, accent);
            if (d == 16) box(a, h, z, b, h, z, SKY);
            if (d == 5) {
                box(264, 23, z, 275, 24, z, STEEL);
                put(275, 24, z, TINT);
                box(272, 25, z, 274, 28, z, WHITE);
                box(273, 29, z, 275, 29, z, accent);
            }
            if (d == 3) {
                box(259, h + 1, z, 259, 30 + wave(z) + crown(259), z, BAR);
                box(269, h + 1, z, 269, 30 + wave(z) + crown(269), z, BAR);
            }
        }
    }

    private void checkIn(int c) {
        // Shared outbound belt between two banks of scales, overhead fascias and queue lanes.
        box(250, 13, c - 1, 277, 13, c + 1, STEEL);
        box(250, 13, c, 277, 13, c, GRATE);
        box(274, 14, c - 1, 277, 16, c + 1, METAL);
        box(274, 14, c, 274, 15, c, NIGHT);
        for (int d = -1; d <= 1; d += 2) {
            box(250, 17, c + d, 277, 17, c + d * 3, WHITE);
            box(250, 17, c + d * 3, 277, 17, c + d * 3, accent);
            for (int x = first(251, 4, lo - 2); x <= Math.min(275, hi + 1); x += 4) {
                int roll = wear(x, c + d);
                box(x - 1, 13, c + 2 * d, x, 13, c + 3 * d, roll < 20 ? ROCK : PALE);
                box(x + 1, 13, c + d, x + 1, 13, c + 3 * d, GRATE);
                put(x, 14, c + 2 * d, roll < 120 ? NIGHT : AQUA);
                if (roll > 55) box(x - 1, 16, c + d * 3, x, 16, c + d * 3, TINT);
                if (roll > 200) put(x + 1, 14, c + d, MUD);
                if (roll > 170) put(x + 1, 17, c + d * 2, LAMP);
                if ((x - 251) % 12 == 0) box(x, 14, c + d, x, 16, c + d, PIPE);
            }
            for (int r = 8; r <= 14; r += 3) {
                int z = c + r * d;
                int start = r == 11 ? 254 : 250;
                box(start, 12, z, start + 22, 12, z, TILE);
                for (int x = first(start, 5, lo); x <= Math.min(hi, start + 20); x += 5) {
                    if (wear(x, z) > 38) put(x, 13, z, BAR);
                }
            }
        }
    }

    private void reclaim(int c) {
        // Chamfered return belt, stainless inner lip, pairs of rubber flaps and abandoned bags.
        for (int x = Math.max(lo, 250); x <= Math.min(hi, 277); x++) {
            int dx = Math.min(x - 250, 277 - x);
            int r = 9 - Math.max(0, 4 - dx);
            for (int z = Math.max(t.z0, c - r); z <= Math.min(t.z1, c + r); z++) {
                int edge = Math.min(dx, r - Math.abs(z - c));
                put(x, 7, z, edge == 0 ? METAL : edge < 3 ? BLACK : LIGHT);
                if (edge == 3) put(x, 8, z, STEEL);
                if (edge == 1 && wear(x, z) < 13) put(x, 8, z, wear(z, x) < 100 ? BROWN : MUD);
            }
        }
        box(259, 8, c - 5, 268, 10, c + 5, METAL);
        for (int d = -1; d <= 1; d += 2) {
            box(260, 8, c + d * 5, 267, 9, c + d * 5, NIGHT);
            put(259, 10, c + d * 5, AMBER);
            seats(253, 6, c + d * 14, 1, false);
            seats(274, 6, c + d * 14, -1, false);
        }
        box(258, 11, c - 6, 269, 11, c + 6, WHITE);
        box(262, 11, c - 6, 265, 11, c + 6, accent);
    }

    private void sorter(int c) {
        box(250, 1, c - 1, 278, 1, c + 1, STEEL);
        box(250, 1, c, 278, 1, c, GRATE);
        box(259, 1, c - 5, 268, 5, c + 5, METAL);
        box(259, 2, c - 1, 268, 3, c + 1, NIGHT);
        for (int d = -1; d <= 1; d += 2) {
            box(262, 1, c + 5 * d, 264, 1, c + 14 * d, BLACK);
            box(263, 1, c + 5 * d, 263, 1, c + 14 * d, GRATE);
            box(262, 2, c + 5 * d, 264, 3, c + 5 * d, TINT);
            put(263, 4, c + 5 * d, AMBER);
            rack(251, c + d * 11);
            rack(275, c + d * 11);
        }
        for (int x = first(250, 5, lo); x <= Math.min(hi, 278); x += 5) {
            if (x < 259 || x > 268) put(x, 2, c, wear(x, c) < 125 ? MUD : BROWN);
        }
    }

    private void screening(int c, int y) {
        for (int z = first(c - 12, 8, t.z0 - 4); z <= Math.min(c + 12, t.z1 + 4); z += 8) {
            int roll = wear(306 + y, z);
            // Three clear lanes through each arch and a parallel tray scanner.
            box(305, y + 1, z - 2, 306, y + 4, z - 2, WHITE);
            box(305, y + 1, z + 2, 306, y + 4, z + 2, WHITE);
            box(305, y + 5, z - 2, 306, y + 5, z + 2, STEEL);
            put(305, y + 4, z - 2, roll < 94 ? TINT : BLUE_LAMP);
            box(298, y, z - 1, 315, y, z + 1, LIGHT);
            box(298, y + 1, z + 3, 314, y + 1, z + 4, GRATE);
            box(304, y + 2, z + 3, 308, y + 3, z + 4, METAL);
            box(304, y + 2, z + 3, 308, y + 2, z + 3, NIGHT);
            if (roll > 44) put(311, y + 2, z + 4, AQUA);
            if (roll < 70) put(300, y + 2, z + 3, MUD);
            box(297, y + 1, z - 2, 299, y + 1, z - 2, PALE);
            put(298, y + 2, z - 2, TINT);
        }
    }

    // Clear-span, double-deck galleries. All trusses stay above the apron, even at the ends.
    private void link(int c, int r) {
        if (!near(back, c - r - 1, 466, c + r + 1)) return;
        int a = back + 1, b = 465;
        for (int y = 6; y <= 12; y += 6) {
            box(a, y, c - r, b, y, c + r, SMOOTH);
            box(a, y, c - 2, b, y, c + 2, LIGHT);
            for (int end = back; end <= 466; end += 466 - back) {
                box(end, y + 1, c - r + 2, end, y + 4, c + r - 2, AIR);
                box(end, y, c - r + 1, end, y, c + r - 1, LIGHT);
                box(end, y + 5, c - r + 1, end, y + 5, c + r - 1, WHITE);
                put(end, y + 5, c, BLUE_LAMP);
            }
            for (int d = -1; d <= 1; d += 2) {
                int edge = c + d * r;
                box(a, y + 1, edge, b, y + 4, edge, AZURE);
                box(a, y, edge, b, y, edge, WHITE);
                box(a, y + 5, edge, b, y + 5, edge, STEEL);
                box(a, y, c + d * 3, b, y, c + d * 3, accent);
                // Interrupted moving walks leave a central crossover and two window walks.
                for (int left = 360; left <= 420; left += 60) {
                    int z = c + 7 * d;
                    if (!near(left, z - 2, left + 39, z + 2)) continue;
                    box(left, y, z - 2, left + 39, y, z + 2, GRATE);
                    box(left + 2, y, z - 1, left + 37, y, z + 1, STEEL);
                    for (int k = -2; k <= 2; k += 4) {
                        box(left + 1, y + 1, z + k, left + 38, y + 1, z + k, FROST);
                        put(left + 1, y + 1, z + k, METAL);
                        put(left + 38, y + 1, z + k, METAL);
                    }
                }
            }
        }
        for (int x = Math.max(lo, a); x <= Math.min(hi, b); x++) {
            int pitch = Math.abs((x - a) % 20 - 10);
            for (int d = -1; d <= 1; d += 2) {
                int edge = c + d * r;
                box(x, 5, edge - 2 * d, x, 5, edge, METAL);
                box(x, 6 + pitch, edge, x, 7 + pitch, edge, WHITE);
                box(x, 5, edge + d, x, 6, edge + d, WHITE);
                box(x, 17, edge, x, 18, edge, WHITE);
                if (pitch == 0 || pitch == 10) {
                    box(x, 7, edge, x, 17, edge, STEEL);
                    put(x, 11, c + d * 3, wear(x, edge) > 48 ? LAMP : METAL);
                }
            }
            if (pitch == 0 || pitch == 10) box(x, 5, c - r, x, 5, c + r, LIGHT);
            for (int z = Math.max(t.z0, c - r - 1); z <= Math.min(t.z1, c + r + 1); z++) {
                int dz = Math.abs(z - c);
                int h = 22 - 4 * dz * dz / (r * r);
                boolean rib = pitch == 10 || x == b;
                put(x, h, z, rib || dz > r ? WHITE : dz <= 2 ? AZURE : east ? LIGHT : SKY);
                if (rib || dz > 2) put(x, h - 1, z, rib ? METAL : LIGHT);
                if (pitch == 0 && dz == 3) put(x, h - 2, z, LAMP);
            }
        }
    }

    private void pier() {
        if (near(466, tipN, 530, tipS)) {
            // The station builder owns the entire cut, including y=0 and its subgrade.
            if (near(477, -600, 483, -575)) {
                pad(466, tipN, 530, -601);
                pad(466, -574, 530, tipS);
                pad(466, -600, 476, -575);
                pad(484, -600, 530, -575);
            } else {
                pad(466, tipN, 530, tipS);
            }
            box(466, 6, tipN, 530, 6, tipS, SMOOTH);
            box(466, 12, tipN, 502, 12, tipS, SMOOTH);
            box(502, 12, tipN, 502, 12, tipS, WHITE);
            box(502, 13, tipN, 502, 13, tipS, AZURE);
            box(502, 11, tipN, 502, 11, tipS, STEEL);
            promenade(498, 0, tipN, tipS);
            promenade(506, 6, tipN, tipS);
            promenade(498, 12, tipN, tipS);
            box(504, 5, tipN + 1, 504, 5, tipS - 1, ZPIPE);
            box(505, 5, tipN + 1, 505, 5, tipS - 1, STEEL);
            box(486, 11, tipN + 1, 486, 11, tipS - 1, ZPIPE);
            facade(466, tipN, tipS, 18);
            facade(530, tipN, tipS, 18);
            endWall(466, 530, tipN, 18);
            endWall(466, 530, tipS, 18);
            for (int c = first(-1248, 48, t.z0 - 17); c <= Math.min(48, t.z1 + 17); c += 48) {
                pierBay(c);
            }
            if (near(473, -605, 486, -570)) interchange();
            if (near(469, tipN + 1, 527, tipN + 15)) lookout(tipN, 1);
            if (near(469, tipS - 15, 527, tipS - 1)) lookout(tipS, -1);
        }
        pierRoof();
        if (near(505, tipN, 530, tipS)) boarding();
    }

    private void pierBay(int c) {
        if (near(488, c - 9, 494, c + 9)) stairs(491, c, c < CENTER ? -1 : 1);
        if (c != -576 && near(470, c - 15, 482, c + 15)) {
            int zone = Math.floorMod((c + 1248) / 48 + side, 5);
            serviceRoom(470, 0, c, zone == 2 ? 0 : 2);
            serviceRoom(470, 6, c, zone == 0 ? 1 : zone == 3 ? 3 : 0);
            serviceRoom(470, 12, c, zone == 1 ? 0 : 3);
        }
        if (near(497, c - 16, 501, c + 16)) {
            box(497, 6, c - 16, 501, 6, c + 16, GRATE);
            box(498, 6, c - 14, 500, 6, c + 14, STEEL);
            for (int x = 497; x <= 501; x += 4) {
                // Keep both rails open across the five-block stair landing.
                for (int d = -1; d <= 1; d += 2) {
                    box(x, 7, c + 3 * d, x, 7, c + 15 * d, FROST);
                    put(x, 7, c + 3 * d, METAL);
                    put(x, 7, c + 15 * d, METAL);
                }
            }
        }
        if (near(502, c - 16, 529, c + 16)) {
            for (int z = c - 16; z <= c + 16; z += 32) {
                box(502, 5, z, 529, 5, z, XPIPE);
                box(512, 5, z, 518, 5, z, FROST);
                put(515, 5, z, wear(515, z) < 64 ? STEEL : LAMP);
            }
        }
        if (near(509, c - 16, 527, c + 16)) {
            if (wear(517, c) < 112) {
                serviceRoom(512, 0, c, 2);
            } else {
                tug(c);
                rack(525, c - 10);
                rack(525, c + 10);
            }
        }
    }

    private void interchange() {
        // The well is offset south of the centreline so the upper east gallery still crosses it.
        for (int y = 6; y <= 12; y += 6) {
            box(474, y, -592, 484, y, -577, STEEL);
            box(475, y, -591, 483, y, -578, AIR);
            for (int x = 474; x <= 484; x += 10) {
                box(x, y + 1, -592, x, y + 1, -577, AZURE);
            }
            box(474, y + 1, -592, 484, y + 1, -592, FROST);
            box(474, y + 1, -577, 484, y + 1, -577, FROST);
        }
        for (int z = -604; z <= -571; z += 33) {
            box(474, 5, z, 485, 5, z, WHITE);
            box(478, 5, z, 481, 5, z, AQUA);
            for (int x = 474; x <= 485; x += 11) {
                box(x, 1, z, x, 4, z, STEEL);
                put(x, 4, z, BLUE_LAMP);
            }
        }
        for (int x = 475; x <= 485; x += 10) {
            box(x, 0, -603, x, 0, -572, accent);
            for (int z = first(-600, 8, t.z0); z <= Math.min(t.z1, -576); z += 8) put(x, 0, z, BLUE_LAMP);
        }
    }

    private void pierRoof() {
        for (int z = Math.max(t.z0, tipN - 4); z <= Math.min(t.z1, tipS + 4); z++) {
            int swell = east ? wave(z) / 3 : 0;
            boolean frame = Math.floorMod(z - CENTER, 24) == 12;
            boolean end = z == tipN || z == tipS;
            boolean inside = z >= tipN && z <= tipS;
            boolean rim = z <= tipN - 3 || z >= tipS + 3;
            int scarZ = Math.floorMod(z + 1128 + 204, 408) - 204;
            for (int x = Math.max(lo, 466); x <= Math.min(hi, 530); x++) {
                int dx = x - 498;
                int h = 26 + swell - (dx * dx + 100) / 200;
                boolean edge = x == 466 || x == 530;
                boolean light = Math.abs(x - 490) <= 2 || Math.abs(x - 514) <= 1;
                if (end || (edge && inside)) {
                    boolean post = end ? (x - 466) % 6 == 0 : (z - tipN) % 6 == 0;
                    box(x, 19, z, x, h - 1, z, post ? WHITE : TINT);
                }
                if (frame && inside) {
                    box(x, h - 3, z, x, h - 1, z, WHITE);
                    if (x == 502) {
                        box(x, 1, z, x, h - 3, z, METAL);
                        box(x, 10, z, x, 12, z, WHITE);
                        put(x, 13, z, accent);
                    }
                    int lampX = x < 502 ? 490 : 514;
                    if (Math.abs(x - lampX) <= 2) {
                        int y = (lampX == 490 ? 19 : 18) + swell;
                        if (x == lampX) box(x, y + 1, z, x, h - 4, z, BAR);
                        put(x, y, z, x != lampX ? FROST : wear(x, z) < 72 ? METAL : LAMP);
                    }
                }
                // Small, ragged impact holes between the intact ribs, above the window seats.
                if (Math.abs(scarZ) < 9 && x >= 509 && x <= 525) {
                    int r = (x - 517) * (x - 517) + scarZ * scarZ + wear(x, z) % 11;
                    if (r < 22) continue;
                    if (r < 53) {
                        put(x, h, z, r % 4 == 0 ? RUST : ROCK);
                        box(x, h - (r % 5 == 0 ? 4 : 1), z, x, h - 1, z, STEEL);
                        continue;
                    }
                }
                boolean rib = frame || rim || edge;
                put(x, h - 1, z, rib ? METAL : light ? GLASS : LIGHT);
                put(x, h, z, rib ? WHITE : light ? AZURE : dx % 12 == 0 ? stripe : east ? WHITE : SKY);
                if (rib && rim) put(x, h - 2, z, accent);
            }
        }
    }

    private void boarding() {
        int start = east ? -1277 : -1248;
        int pitch = east ? 33 : 48;
        int last = start + pitch * ((east ? 42 : 28) - 1);
        for (int g = first(start, pitch, t.z0 - 9); g <= Math.min(last, t.z1 + 9); g += pitch) {
            gate(g);
        }
        int mid = start + pitch / 2;
        for (int c = first(mid, pitch, t.z0 - 9); c <= Math.min(last, t.z1 + 9); c += pitch) {
            if (!near(509, c - 9, 526, c + 9)) continue;
            for (int z = c - (east ? 0 : 5); z <= c + (east ? 0 : 5); z += 10) {
                seats(511, 6, z, 1, true);
                seats(515, 6, z, -1, true);
                seats(519, 6, z, 1, true);
                seats(524, 6, z, 1, true);
            }
        }
    }

    private void gate(int z) {
        // No part of a gate, including the hood, projects past x=530.
        box(505, 6, z - 2, 530, 6, z + 2, LIGHT);
        box(519, 6, z, 530, 6, z, stripe);
        box(528, 6, z - 2, 530, 6, z + 2, GRATE);
        box(530, 7, z - 2, 530, 10, z + 2, AIR);
        box(526, 11, z - 4, 530, 11, z + 4, WHITE);
        box(526, 11, z - 3, 526, 11, z + 3, accent);
        box(528, 12, z - 3, 530, 12, z + 3, STEEL);
        for (int d = -1; d <= 1; d += 2) {
            int edge = z + 3 * d;
            box(527, 7, edge, 530, 10, edge, METAL);
            box(527, 8, edge, 529, 9, edge, TINT);
            put(526, 10, edge, AMBER);
            box(515, 6, edge, 526, 6, edge, accent);
            box(518, 7, z + 4 * d, 520, 7, z + 8 * d, WHITE);
            box(518, 7, z + 5 * d, 518, 7, z + 8 * d, WOOD);
            put(519, 8, z + d * 5, wear(519, edge) < 85 ? TINT : AQUA);
            box(523, 7, z + 5 * d, 523, 10, z + 5 * d, PIPE);
            box(521, 10, z + 5 * d, 523, 10, z + 7 * d, NIGHT);
            box(522, 11, z + 5 * d, 523, 11, z + 7 * d, METAL);
            if (wear(523, edge) < 40) put(515, 7, z + 6 * d, MUD);
        }
    }

    // A 13 by 29 m concession has doors on both long sides. It is also a shortcut.
    // The centre aisle stays open through the cafe, play area, bonded store and quiet lounge.
    private void serviceRoom(int x, int y, int c, int kind) {
        PortBlock fascia = kind == 0 ? WOOD : kind == 1 ? SKY : kind == 2 ? STEEL : PALE;
        box(x, y, c - 14, x + 12, y, c + 14, kind == 2 ? TILE : LIGHT);
        box(x, y + 5, c - 14, x + 12, y + 5, c + 14, WHITE);
        box(x + 3, y + 5, c - 12, x + 9, y + 5, c + 12, kind == 2 ? GRATE : LIGHT);
        for (int d = -1; d <= 1; d += 2) {
            int z = c + 14 * d;
            box(x, y + 1, z, x + 12, y + 4, z, METAL);
            box(x + 2, y + 2, z, x + 10, y + 3, z, kind == 2 ? TINT : FROST);
            box(x, y + 1, c + d * 4, x, y + 4, z, kind == 2 ? METAL : AZURE);
            box(x + 12, y + 1, c + d * 4, x + 12, y + 3, z, GLASS);
            box(x + 12, y + 4, c + d * 4, x + 12, y + 4, z, fascia);
            for (int p = x; p <= x + 12; p += 12) {
                box(p, y + 1, c + d * 4, p, y + 4, c + d * 4, WHITE);
                box(p, y + 1, c + d * 4, p, y + 1, z, fascia);
                box(p, y + 1, z, p, y + 4, z, STEEL);
            }
            box(x + 4, y + 5, c + 8 * d, x + 8, y + 5, c + 8 * d, FROST);
            put(x + 6, y + 5, c + 8 * d, wear(x + y, z) < 46 ? TINT : LAMP);
            if (kind == 0) {
                cafe(x, y, c, d);
            } else if (kind == 1) {
                playArea(x, y, c, d);
            } else if (kind == 2) {
                rack(x + 3, c + d * 8);
                rack(x + 9, c + d * 8);
            } else {
                seats(x + 2, y, c + d * 8, 1, false);
                seats(x + 9, y, c + d * 8, -1, false);
                box(x + 5, y + 1, c + d * 7, x + 6, y + 1, c + d * 9, OAK);
                box(x + 1, y + 1, c + d * 13, x + 11, y + 1, c + d * 13, WOOD);
                box(x + 4, y + 2, c + d * 13, x + 7, y + 3, c + d * 13, NIGHT);
            }
        }
        box(x + 12, y + 4, c - 3, x + 12, y + 4, c + 3, fascia);
    }

    private void cafe(int x, int y, int c, int d) {
        if (d < 0) {
            box(x + 1, y + 1, c - 13, x + 11, y + 1, c - 12, STEEL);
            box(x + 2, y + 2, c - 13, x + 3, y + 3, c - 12, METAL);
            box(x + 6, y + 2, c - 13, x + 9, y + 2, c - 13, TINT);
            box(x + 2, y + 1, c - 8, x + 8, y + 1, c - 7, WOOD);
            box(x + 2, y + 2, c - 8, x + 5, y + 2, c - 8, GLASS);
            put(x + 8, y + 2, c - 8, NIGHT);
            box(x + 2, y + 4, c - 8, x + 8, y + 4, c - 8, PALE);
            return;
        }
        for (int p = x + 3; p <= x + 9; p += 6) {
            box(p - 1, y + 1, c + 8, p + 1, y + 1, c + 8, OAK);
            box(p - 1, y + 1, c + 6, p + 1, y + 1, c + 6, UP_N);
            box(p - 1, y + 1, c + 10, p + 1, y + 1, c + 10, UP_S);
            if (wear(p, c) < 64) put(p + 1, y + 1, c + 10, SLAB);
        }
    }

    private void playArea(int x, int y, int c, int d) {
        int z = c + d * 8;
        box(x + 2, y, z - 4, x + 10, y, z + 4, d > 0 ? SKY : PALE);
        if (d < 0) {
            // A low model of a moon rover on the coloured mat.
            box(x + 4, y + 1, z - 1, x + 8, y + 1, z + 1, WHITE);
            for (int p = x + 4; p <= x + 8; p += 4) {
                put(p, y + 1, z - 2, DARK);
                put(p, y + 1, z + 2, DARK);
            }
            box(x + 5, y + 2, z - 1, x + 6, y + 2, z + 1, AQUA);
            put(x + 7, y + 2, z, UP_N);
        } else {
            for (int p = -3; p <= 3; p++) {
                int h = 3 - Math.abs(p) * 2 / 3;
                box(x + 5, y + h, z + p, x + 7, y + h, z + p, p == 0 ? PALE : WHITE);
                if (Math.abs(p) == 2) {
                    box(x + 5, y + 1, z + p, x + 7, y + 1, z + p, accent);
                    box(x + 5, y + 3, z + p, x + 7, y + 3, z + p, WHITE);
                }
            }
            put(x + 2, y + 1, z - 2, SLAB);
            put(x + 9, y + 1, z + 3, SLAB);
        }
    }

    private void seats(int x, int y, int c, int facing, boolean exposed) {
        if (lo > x || hi < x || c + 3 < t.z0 || c - 3 > t.z1) return;
        PortBlock seat = facing * side == 1 ? UP_W : UP_E;
        int damage = exposed ? 38 : 15;
        for (int z = Math.max(t.z0, c - 3); z <= Math.min(t.z1, c + 3); z++) {
            int w = wear(x + y, z);
            put(x, y, z, w < damage ? GRATE : TILE);
            if (w >= damage) put(x, y + 1, z, z == c ? STEEL : seat);
            else if (w < 8) put(x, y + 1, z, SLAB);
        }
    }

    private void kiosks(int x, int y, int c) {
        for (int z = c - 3; z <= c + 3; z += 3) {
            box(x, y + 1, z, x, y + 2, z + 1, WHITE);
            box(x + 1, y + 1, z, x + 1, y + 1, z + 1, SLAB);
            put(x, y + 2, z, wear(x + y, z) < 125 ? TINT : AQUA);
            put(x, y + 3, z + 1, METAL);
        }
    }

    private void rack(int x, int c) {
        if (!near(x - 1, c - 4, x + 1, c + 4)) return;
        for (int z = c - 4; z <= c + 4; z += 4) {
            box(x - 1, 1, z, x - 1, 4, z, PIPE);
            box(x + 1, 1, z, x + 1, 4, z, PIPE);
        }
        for (int h = 1; h <= 3; h += 2) {
            box(x - 1, h, c - 4, x + 1, h, c + 4, GRATE);
            for (int z = c - 3; z <= c + 3; z += 2) {
                int roll = wear(x + h, z);
                if (roll > 96) box(x, h + 1, z, x + 1, h + 1, z, roll > 208 ? CRATE : MUD);
            }
        }
    }

    private void tug(int c) {
        // Abandoned electric tractor and empty baggage dollies in a ground handling bay.
        for (int x = 509; x <= 521; x += 12) box(x, 0, c - 15, x, 0, c + 15, WHITE);
        box(513, 1, c - 12, 517, 1, c - 6, ORANGE);
        box(514, 2, c - 10, 516, 3, c - 8, TINT);
        box(513, 4, c - 10, 517, 4, c - 8, METAL);
        box(514, 2, c - 7, 516, 2, c - 6, GRATE);
        box(515, 1, c - 5, 515, 1, c + 11, ZPIPE);
        for (int x = 513; x <= 517; x += 4) {
            put(x, 1, c - 11, BLACK);
            put(x, 1, c - 7, BLACK);
            box(x, 2, c - 9, x, 3, c - 9, STEEL);
        }
        for (int z = c; z <= c + 9; z += 9) {
            box(513, 1, z - 3, 517, 1, z + 3, METAL);
            box(513, 2, z - 3, 517, 2, z - 3, STEEL);
            for (int x = 513; x <= 517; x += 4) {
                put(x, 1, z - 2, BLACK);
                put(x, 1, z + 2, BLACK);
                put(x, 3, z - 3, BAR);
            }
            if (wear(515, z) < 65) put(515, 2, z, MUD);
        }
    }

    private void lookout(int end, int dir) {
        int z = end + 8 * dir;
        for (int y = 0; y <= 12; y += 6) {
            seats(473, y, z, 1, false);
            seats(484, y, z, -1, false);
            box(476, y + 1, z - 2, 480, y + 1, z + 2, WOOD);
            box(477, y + 1, z - 1, 479, y + 1, z + 1, PALE);
        }
        // Sight along the apron through the cracked housing of a long-range viewer.
        box(514, 7, z - 1, 516, 7, z + 1, SLATE);
        box(515, 8, z, 515, 9, z, PIPE);
        box(514, 9, z - 3 * dir, 516, 10, z + dir, METAL);
        box(515, 10, z - 5 * dir, 515, 10, z + 2 * dir, ZPIPE);
        put(515, 10, z - 6 * dir, AQUA);
        put(515, 10, z + 3 * dir, NIGHT);
        seats(509, 6, z, 1, false);
        seats(524, 6, z, -1, false);
        rack(512, z);
        rack(525, z);
    }
}
