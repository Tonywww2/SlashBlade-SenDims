package com.tonywww.slashblade_sendims.worldgen.mega.airport;

import static com.tonywww.slashblade_sendims.worldgen.mega.airport.PortBlock.*;

/** Airframe works, flight line and bonded freight districts. All dimensions are in metres. */
final class MoonIndustry {
    private final PortTile t;
    private final int x0, x1, z0, z1;

    private MoonIndustry(PortTile t) {
        this.t = t;
        x0 = t.x0;
        x1 = t.x1;
        z0 = t.z0;
        z1 = t.z1;
    }

    static void build(PortTile t) {
        if (t.near(2000, -1770, 2960, 1590)) new MoonIndustry(t).east();
        else if (t.near(-2220, -1200, -1940, 1300)) new MoonIndustry(t).west();
    }

    private boolean near(int a, int n, int b, int s) {
        return t.near(a, n, b, s);
    }

    private void b(int a, int y, int n, int end, int top, int s, PortBlock m) {
        t.box(a, y, n, end, top, s, m);
    }

    private void deck(int a, int n, int end, int s, int y, PortBlock m) {
        t.box(a, y, n, end, y, s, m);
    }

    private void p(int x, int y, int z, PortBlock m) {
        t.set(x, y, z, m);
    }

    private void apron(int a, int n, int end, int s) {
        if (near(a, n, end, s)) t.pad(a, n, end, s, TILE);
    }

    private static int first(int start, int pitch, int low) {
        return low <= start ? start : low + Math.floorMod(start - low, pitch);
    }

    private int patina(int x, int z) {
        long k = t.seed + x * 341873128712L + z * 132897987541L;
        k = (k ^ (k >>> 27)) * 0x94d049bb133111ebL;
        return (int)(k ^ (k >>> 31)) & 255;
    }

    private static final int FRAME = 0, FITTING = 1, OVERHAUL = 2, PROPULSION = 3, LINE = 4;

    private void east() {
        // Two parallel towing spines. The cross-field link splits landside dispatch from flight test.
        apron(2052, -1616, 2656, -768);
        apron(2714, -1624, 2874, -1320);
        apron(2657, -1320, 2916, -1034);
        apron(2672, -1034, 2888, -800);
        apron(2064, -768, 2576, 628);
        apron(2577, -720, 2936, 628);
        apron(2072, 629, 2928, 1264);
        apron(2072, 1265, 2928, 1464);
        apron(2192, 1465, 2824, 1528);
        eastRoads();

        if (near(2230, -1580, 2624, -820)) {
            // Three bays share a transfer gallery. Aircraft roll west, work parties enter from the east.
            hall(2320, -1444, 288, 120, 48, false, FRAME);
            hall(2320, -1200, 288, 120, 48, false, FITTING);
            hall(2320, -956, 288, 120, 48, false, OVERHAUL);
            transfer(-1322);
            transfer(-1078);
        }
        if (near(2650, -1640, 2936, -762)) {
            tankFarm(2794, -1468);
            depot(2700, 2804, -1184, 108, -1, 0);
            yard(2850, -1258, 5, 6, false);
            firingCell(2780, -934);
        }
        if (near(2224, -720, 2810, 452)) {
            hall(2312, -576, 192, 96, 44, false, OVERHAUL);
            hall(2312, -344, 192, 96, 39, false, PROPULSION);
            hall(2592, -472, 176, 88, 37, true, LINE);
            hall(2592, -248, 176, 88, 37, true, PROPULSION);
            testStand(2392, 64);
            firingCell(2696, 146);
            depot(2296, 2440, 356, 72, -1, 1);
        }

        if (near(2200, 632, 2824, 1536)) {
            depot(2272, 2392, 850, 180, -1, 2);
            depot(2656, 2760, 898, 144, 1, 3);
            yard(2452, 696, 5, 10, true);
            yard(2560, 842, 5, 11, true);
            yard(2452, 938, 5, 7, false);
            depot(2272, 2400, 1400, 84, -1, 1);
            depot(2632, 2744, 1400, 96, 1, 0);
            tankFarm(2520, 1412);
        }

        stripeZ(2136, -1444, 1400);
        stripeZ(2864, -472, 1400);
        taxi(2000, 2136, -1200);
        taxi(2000, 2864, 1200);
        taxi(2136, 2960, 550);
        // Crossings have just received their horizontal paving. Restore the longitudinal paint.
        deck(2136, -1444, 2136, 1400, 0, YELLOW);
        deck(2864, -472, 2864, 1400, 0, YELLOW);
        for (int side = -1; side <= 1; side += 2) {
            bend(2136, -1200, -1, side, 48);
            bend(2136, 1200, -1, side, 48);
            bend(2136, 1200, 1, side, 40);
            bend(2864, 1200, -1, side, 40);
            bend(2864, 550, 1, side, 44);
            bend(2864, 550, -1, side, 40);
            bend(2136, 550, 1, side, 40);
        }
        if (near(2120, -1570, 2320, 1530)) {
            lead(2136, 2320, -1444, false, true);
            lead(2136, 2320, -1200, true, true);
            lead(2136, 2320, -956, true, true);
            lead(2136, 2312, -576, true, true);
            lead(2136, 2312, -344, true, true);
            lead(2136, 2276, 64, true, true);
            lead(2136, 2240, 850, true, true);
            lead(2136, 2240, 1400, true, false);
        }
        if (near(2712, -584, 2880, 1460)) {
            lead(2864, 2768, -472, false, true);
            lead(2864, 2768, -248, true, true);
            lead(2864, 2792, 898, true, true);
            lead(2864, 2776, 1400, true, false);
        }
    }

    private void west() {
        apron(-2208, -1112, -1952, -238);
        apron(-2208, -237, -1972, 322);
        apron(-2208, 323, -1952, 1194);
        roadZ(-2198, -1152, 1226);
        roadX(-2198, -2054, -1090);
        roadX(-2198, -1996, -238);
        roadX(-2198, -1996, 316);
        roadX(-2198, -2054, 1170);
        roadZ(-1996, -238, 316);
        fenceZ(-2212, -1152, 1226);
        fenceX(-2212, -1952, -1152);
        fenceX(-2212, -1952, 1226);
        fenceZ(-1952, -1152, -1000);
        fenceZ(-1952, -800, 858);
        fenceZ(-1952, 1062, 1226);
        masts(-2184, -1060, 1140, 92);
        masts(-1980, -204, 280, 72);

        if (near(-2188, -1112, -1996, -238)) {
            depot(-2140, -2072, -900, 156, 1, 2);
            depot(-2140, -2072, -498, 168, 1, 3);
            yard(-2164, -304, 6, 3, false);
        }
        if (near(-2204, -224, -1988, 300)) {
            yard(-2164, -190, 5, 12, true);
            yard(-2078, -168, 5, 8, true);
            roadZ(-2094, -208, 300);
            roadX(-2198, -1996, 54);
            yard(-2164, 94, 5, 9, false);
            depot(-2064, -2024, 174, 84, -1, 1);
        }
        if (near(-2184, 328, -2000, 1170)) {
            hall(-2168, 466, 120, 72, 30, true, LINE);
            hall(-2168, 638, 120, 72, 30, true, PROPULSION);
            depot(-2140, -2072, 960, 156, 1, 2);
        }
        stripeZ(-1988, -900, -498);
        stripeZ(-1988, 466, 960);
        taxi(-2040, -1940, -900);
        taxi(-2040, -1940, 960);
        deck(-1988, -900, -1988, -888, 0, YELLOW);
        deck(-1988, 948, -1988, 960, 0, YELLOW);
        bend(-1988, -900, 1, 1, 32);
        bend(-1988, 960, 1, -1, 32);
        lead(-1988, -2040, -498, true, false);
        lead(-1988, -2048, 466, false, true);
        lead(-1988, -2048, 638, true, true);
    }

    private void eastRoads() {
        if (near(2000, -1770, 2960, -750)) {
            roadZ(2640, -1672, -800);
            roadX(2040, 2916, -1672);
            roadX(2232, 2916, -800);
            roadZ(2916, -1672, -800);
            roadX(2640, 2916, -1320);
            roadX(2640, 2916, -1034);
            roadZ(2834, -1320, -1034);
            roadZ(2794, -1672, -1575);
            roadZ(2794, -1361, -1320);
            roadZ(2040, -1672, -1304);
            fenceX(2012, 2944, -1700);
            fenceZ(2944, -1700, -772);
            masts(2624, -1544, -838, 112);
            masts(2932, -1580, -820, 100);
        }
        roadZ(2552, -800, 496);
        roadX(2250, 2808, -112);
        roadX(2232, 2792, 472);
        roadZ(2536, 614, 1138);
        roadX(2240, 2760, 632);
        roadX(2256, 2760, 1122);
        roadZ(2418, 632, 1122);
        roadZ(2628, 632, 1122);
        roadX(2232, 2808, 1552);
        roadZ(2426, 1284, 1552);
        roadZ(2606, 1284, 1552);
        roadX(2426, 2606, 1292);

        fenceZ(2012, -1700, -1304);
        fenceZ(2012, -1096, 1096);
        fenceZ(2012, 1304, 1576);
        fenceZ(2944, -772, 448);
        fenceZ(2944, 652, 1576);
        fenceX(2012, 2944, 1576);
        masts(2048, -1064, 1064, 128);
        masts(2536, -698, 430, 126);
        masts(2232, 670, 1094, 120);
        masts(2800, 732, 1094, 112);
        masts(2546, 652, 1080, 88);
    }

    private void taxi(int a, int end, int z) {
        if (!near(a, z - 12, end, z + 12)) return;
        t.pad(a, z - 12, end, z + 12, TILE);
        deck(a, z, end, z, 0, YELLOW);
    }

    private void stripeZ(int x, int n, int s) {
        if (!near(x - 12, n, x + 12, s)) return;
        t.pad(x - 12, n, x + 12, s, TILE);
        deck(x, n, x, s, 0, YELLOW);
    }

    private void lead(int spine, int gate, int z, boolean north, boolean south) {
        if (!near(spine, z - 40, gate, z + 40)) return;
        int dir = gate < spine ? -1 : 1;
        deck(spine, z, gate, z, 0, YELLOW);
        if (north) bend(spine, z, dir, -1, 36);
        if (south) bend(spine, z, dir, 1, 36);
    }

    // Sample each octant along its major axis to keep the paint one block wide.
    private void bend(int x, int z, int dx, int dz, int r) {
        if (!near(x, z, x + dx*r, z + dz*r)) return;
        int a = x + dx*r, c = z + dz*r;
        for (int u = Math.max(x0, a - r); u <= Math.min(x1, a + r); u++) {
            int d = (a - u)*dx;
            if (d >= 0 && 2*d*d <= r*r)
                p(u, 0, c - dz*(int)Math.round(Math.sqrt(r*r - d*d)), YELLOW);
        }
        for (int v = Math.max(z0, c - r); v <= Math.min(z1, c + r); v++) {
            int d = (c - v)*dz;
            if (d >= 0 && 2*d*d <= r*r)
                p(a - dx*(int)Math.round(Math.sqrt(r*r - d*d)), 0, v, YELLOW);
        }
    }

    private void roadZ(int x, int n, int s) {
        if (!near(x - 6, n, x + 6, s)) return;
        t.pad(x - 6, n, x + 6, s, GRAY);
        deck(x - 5, n, x - 5, s, 0, LIGHT);
        deck(x + 5, n, x + 5, s, 0, LIGHT);
        for (int z = first(n, 10, z0 - 3); z <= Math.min(s, z1); z += 10)
            deck(x, z, x, Math.min(s, z + 3), 0, WHITE);
    }

    private void roadX(int a, int end, int z) {
        if (!near(a, z - 6, end, z + 6)) return;
        t.pad(a, z - 6, end, z + 6, GRAY);
        deck(a, z - 5, end, z - 5, 0, LIGHT);
        deck(a, z + 5, end, z + 5, 0, LIGHT);
        for (int x = first(a, 10, x0 - 3); x <= Math.min(end, x1); x += 10)
            deck(x, z, Math.min(end, x + 3), z, 0, WHITE);
    }

    private void fenceZ(int x, int n, int s) {
        if (!near(x - 1, n, x + 1, s)) return;
        t.pad(x - 1, n, x + 1, s, ROCK);
        deck(x, n, x, s, 1, BRICK);
        deck(x, n, x, s, 3, ZPIPE);
        for (int z = first(n, 2, z0); z <= Math.min(z1, s); z += 2)
            b(x, 2, z, x, (z - n)%12 == 0 ? 4 : 2, z, (z - n)%12 == 0 ? STEEL : BAR);
    }

    private void fenceX(int a, int end, int z) {
        if (!near(a, z - 1, end, z + 1)) return;
        t.pad(a, z - 1, end, z + 1, ROCK);
        deck(a, z, end, z, 1, BRICK);
        deck(a, z, end, z, 3, XPIPE);
        for (int x = first(a, 2, x0); x <= Math.min(x1, end); x += 2)
            b(x, 2, z, x, (x - a)%12 == 0 ? 4 : 2, z, (x - a)%12 == 0 ? STEEL : BAR);
    }

    private void masts(int x, int n, int s, int pitch) {
        if (!near(x - 3, n - 3, x + 3, s + 3)) return;
        for (int z = first(n, pitch, z0 - 3); z <= Math.min(z1 + 3, s); z += pitch) {
            int h = patina(x, z) < 26 ? 11 : 22;
            t.pad(x - 2, z - 2, x + 2, z + 2, TILE);
            b(x - 1, 1, z - 1, x + 1, 2, z + 1, BRICK);
            b(x, 3, z, x, h, z, PIPE);
            if (h < 22) {
                p(x, h, z, RUST);
                continue;
            }
            deck(x - 2, z - 1, x + 2, z + 1, h, STEEL);
            for (int d = -1; d <= 1; d += 2) {
                deck(x - 2, z + d*2, x + 2, z + d*2, h, GRATE);
                deck(x - 1, z + d*2, x + 1, z + d*2, h - 1,
                        patina(x, z + d) < 138 ? FROST : LAMP);
            }
            p(x, h + 1, z, RED);
        }
    }

    // Airframe sheds. North and south eaves carry crane rails. The high centre is column free.
    private void hall(int a, int c, int length, int r, int h, boolean facesEast, int use) {
        int end = a + length, n = c - r, s = c + r;
        if (!near(a - 8, n - 2, end + 8, s + 2)) return;
        int door = facesEast ? end : a, back = facesEast ? a : end;
        int mid = a + length/2;
        PortBlock band = use == FRAME ? ICE : use == PROPULSION ? BLUE : CYAN;
        t.pad(a, n, end, s, SMOOTH);
        deck(door, c, mid, c, 0, YELLOW);
        barrel(a, end, c, r, h);
        for (int d = -1; d <= 1; d += 2) {
            int z = c + d*r;
            if (near(a - 1, z - 10, end + 1, z + 10)) {
                b(a, 1, z, end, h, z, LIGHT);
                b(a, 1, z, end, 4, z, BRICK);
                b(a, 7, z, end, 10, z, TINT);
                b(a, 14, z, end, 15, z, band);
                b(a, h - 10, z, end, h - 6, z, AZURE);
                deck(a, z + d, end, z + d, h - 5, STEEL);
                deck(a, z - d*6, end, z - d*6, h - 5, STEEL);
                deck(a, z - d*6, end, z - d*6, h - 4, XPIPE);
                for (int x = first(a, 8, x0 - 2); x <= Math.min(end, x1 + 2); x += 8) {
                    boolean main = (x - a)%16 == 0;
                    b(x, 1, z, x, h, z, main ? STEEL : WHITE);
                    if (main) {
                        b(x, 1, z - d, x, h, z - d*2, STEEL);
                        b(x, 1, z + d, x, h - 3, z + d, METAL);
                        b(x - 1, 1, z - d*2, x + 1, 3, z, ROCK);
                        deck(x - 1, z, x + 1, z - d*7, h - 6, STEEL);
                        for (int i = 2; i <= 6; i++)
                            b(x, h - 13 + i, z - i*d, x, h - 12 + i, z - i*d, GRAY);
                    } else if (x < end && patina(x, z) < 64) {
                        b(x + 1, h - 9, z, x + 2, h - 7, z, AIR);
                        b(x, 11, z, x, 13, z, MUD);
                    }
                }
                for (int x = a + 24; x < end; x += 48) {
                    if (near(x - 4, z - 2, x + 4, z + 2)) {
                        b(x - 3, 1, z, x + 3, 6, z, STEEL);
                        b(x - 2, 1, z, x + 2, 5, z, AIR);
                        deck(x - 3, z, x + 3, z + d*2, 6, METAL);
                        p(x, 6, z + d, BLUE_LAMP);
                    }
                }
            }
            int line = c + d*(r - 27);
            deck(a + 4, line, end - 4, line, 0, ORANGE);
            deck(a + 4, line + 3*d, end - 4, line + 3*d, 0, GRATE);
        }
        shutter(door, facesEast ? 1 : -1, c, r, h, band, true);
        shutter(back, facesEast ? -1 : 1, c, r, h, band, false);
        lunette(door, facesEast ? 1 : -1, c, r, h);
        fallenTruss(a, end, c, r);

        int beam = mid + (use == FRAME ? -24 : 24);
        bridgeCrane(beam, c, r, h, use == FRAME ? 0 : r/2, use == FRAME ? 33 : 19);
        if (length > 200) bridgeCrane(end - 48, c, r, h, -50, 16);

        if (length >= 192 && use <= OVERHAUL) {
            int nose = mid - 76;
            airframe(nose, c, use);
            serviceDeck(a, end, c, r, nose + 44);
            dockTower(nose + 88, c + 72, 24, -1);
            if (length > 200) bellRack(end - 44, c + 34, 2);
            else bellRack(a + 48, c + 40, 2);
            tug(a + 14, c + 22, 1, ORANGE, false);
            tug(a + 56, c - 38, -1, WHITE, true);
        } else {
            serviceDeck(a, end, c, r, -1);
            workshop(a, end, c, r, use);
        }
    }

    private void transfer(int z) {
        if (!near(2318, z - 2, 2610, z + 2)) return;
        // Enclosed sleeves connect matching personnel doors between the three vaults.
        for (int x = first(2344, 48, x0 - 4); x <= Math.min(2608, x1 + 4); x += 48) {
            t.pad(x - 3, z - 2, x + 3, z + 2, SMOOTH);
            b(x - 3, 1, z - 1, x - 3, 5, z + 1, AZURE);
            b(x + 3, 1, z - 1, x + 3, 5, z + 1, AZURE);
            deck(x - 3, z - 1, x + 3, z + 1, 6, WHITE);
        }
    }

    private static int crown(int h, int r, int offset) {
        return h + (r*r - offset*offset)/(6*r);
    }

    // The fanlight sits inside the parabola of the roof. Its stepped reveals are visible on approach.
    private void lunette(int x, int d, int c, int r, int h) {
        int w = r/3, rise = r/6 - 2;
        if (!near(x, c - w, x + 3*d, c + w)) return;
        for (int z = Math.max(z0, c - w); z <= Math.min(z1, c + w); z++) {
            int v = Math.abs(z - c), top = h + section(w, rise, v);
            b(x, h, z, x, top, z, v%8 == 0 ? STEEL : v < w/2 ? AZURE : TINT);
            b(x + d, top - 1, z, x + d, top + 1, z, WHITE);
            b(x + 2*d, top, z, x + 2*d, top + 1, z, METAL);
            if (top > h + 5) {
                p(x + d, top - 3, z, CYAN);
                if (v%8 == 0) b(x + d, h, z, x + d, top - 2, z, STEEL);
            }
        }
        deck(x, c - w, x + d*3, c + w, h, WHITE);
        b(x + d, h, c, x + 2*d, h + rise, c, GRAY);
        p(x + 2*d, h + rise, c, BLUE_LAMP);
    }

    private int breach(int a, int end, int c) {
        // Keep damaged bays clear of the boarding bridge, including in the shorter overhaul shop.
        return end - 28 - patina(a, c)%17;
    }

    private void fallenTruss(int a, int end, int c, int r) {
        int x = breach(a, end, c), z = c - r/2;
        if (!near(x - 20, z - 10, x + 20, z + 10)) return;
        for (int u = Math.max(x0, x - 19); u <= Math.min(x1, x + 19); u++) {
            int k = u - x;
            int v = z + k/4, wear = patina(u, v);
            if (wear < 154) deck(u, v - 4, u, v + 2, 0, ROCK);
            if (wear < 80) p(u, 1, v - 5, SLAB);
            if (Math.abs(k) > 12) continue;
            int y = 1 + Math.max(0, (k - 2)/2);
            b(u, y, v, u, y + 1, v, wear < 64 ? MUD : STEEL);
            if (k < 7) p(u, 1, v + 3, METAL);
            if (k%3 == 0) deck(u, v, u, v + 3, y, GRATE);
        }
        b(x + 11, 1, z + 3, x + 13, 5, z + 4, GRAY);
        p(x + 13, 6, z + 3, RUST);
    }

    private void barrel(int a, int end, int c, int r, int h) {
        if (!near(a - 2, c - r, end + 2, c + r)) return;
        int split = breach(a, end, c);
        for (int z = Math.max(z0, c - r); z <= Math.min(z1, c + r); z++) {
            int d = Math.abs(z - c), y = crown(h, r, d);
            int rib = Math.abs(d - r/2);
            boolean glass = rib < 4 || d <= 2;
            PortBlock roof = glass ? FROST : rib == 4 || d == 3 || d > r - 3 ? GRAY :
                    d%12 == 0 ? SMOOTH : LIGHT;
            deck(a - 2, z, end + 2, z, y, roof);
            if (d == 4 || rib == 5) deck(a, z, end, z, y + 1, WHITE);
            if (d%24 == 0) deck(a, z, end, z, y - 7, XPIPE);
            // Shattered north light with exposed ribs and a torn line of deck plates.
            if (z < c && rib < 6 && near(split - 15, z, split + 13, z)) {
                int notch = patina(split, z)%8;
                deck(split - 12 + notch, z, split + 11 - notch/2, z, y, AIR);
                deck(split - 14 + notch, z, split - 13 + notch, z, y, MUD);
                if (rib == 5) deck(split - 12 + notch, z, split + 11 - notch/2, z, y + 1, AIR);
            }
            // Deep curved Warren frames. Both chords follow the cladding in one-metre sections.
            for (int x = first(a, 16, x0 - 2); x <= Math.min(end, x1 + 2); x += 16) {
                int web = Math.abs((z - c + r)%12 - 6);
                b(x, y - 1, z, x, y + 1, z, STEEL);
                b(x - 1, y - 7, z, x + 1, y - 6, z, GRAY);
                b(x, y - 7 + web, z, x, y - 6 + web, z, METAL);
                if (d%24 == 0) {
                    b(x, y - 9, z, x, y - 8, z, PIPE);
                    deck(x - 2, z, x + 2, z, y - 10, STEEL);
                    deck(x - 1, z, x + 1, z, y - 11, patina(x, z) < 104 ? LAMP : FROST);
                }
            }
            if (near(a - 2, z, a, z)) b(a, h - 1, z, a, y, z, d%12 == 0 ? STEEL : d < r/2 ? AZURE : WHITE);
            if (near(end, z, end + 2, z)) b(end, h - 1, z, end, y, z, d%12 == 0 ? STEEL : LIGHT);
        }
    }

    private void shutter(int x, int out, int c, int r, int h, PortBlock band, boolean front) {
        if (!near(x - 7, c - r, x + 7, c + r)) return;
        int open = front ? r - 28 : 12;
        int top = front ? h - 9 : 10;
        b(x, top + 1, c - r, x, h - 1, c + r, LIGHT);
        b(x, h - 8, c - r, x + out*2, h - 6, c + r, STEEL);
        b(x + out, h - 4, c - r, x + out, h - 3, c + r, band);
        deck(x, c - r, x + out*5, c + r, h - 1, WHITE);
        for (int z = first(c - r, 12, z0); z <= Math.min(z1, c + r); z += 12)
            b(x + out*3, h - 8, z, x + out*3, h - 1, z, METAL);
        for (int d = -1; d <= 1; d += 2) {
            int edge = c + d*r, lip = c + d*open;
            if (!near(x - 7, edge, x + 7, lip)) continue;
            b(x, 1, lip, x, top, edge, LIGHT);
            b(x, 1, lip, x, 3, edge, GRAY);
            b(x, 6, lip, x, 8, edge, TINT);
            b(x, 11, lip, x, 12, edge, band);
            for (int z = first(Math.min(lip, edge), 6, z0); z <= Math.min(z1, Math.max(lip, edge)); z += 6) {
                b(x + out, 1, z, x + out, h - 9, z, METAL);
                if (front) b(x + out*2, 1, z, x + out*3, h - 9, z, STEEL);
            }
            b(x, 1, lip, x + out*3, top, lip + d, STEEL);
            for (int y = 2; y <= top - 1; y += 4)
                b(x + out*3, y, lip, x + out*3, y + 1, lip + d, WHITE);
            p(x + out*3, top, lip, AMBER);
            b(x - out, 1, edge - d, x + out*2, h, edge, STEEL);
        }
    }

    private void bridgeCrane(int x, int c, int r, int h, int travel, int drop) {
        int half = r - 6, z = c + travel, y = h - 12;
        if (!near(x - 7, c - half - 2, x + 7, c + half + 2)) return;
        for (int d = -1; d <= 1; d += 2) {
            int end = c + d*half;
            b(x - 6, y, end - 1, x + 6, h - 4, end + 1, STEEL);
            deck(x - 6, end - 1, x + 6, end + 1, y + 1, YELLOW);
            int u = x + d*4;
            deck(u - 1, c - half, u + 1, c + half, y, RUST);
            deck(u - 1, c - half, u + 1, c + half, y + 4, METAL);
            for (int v = Math.max(z0, c - half); v <= Math.min(z1, c + half); v++) {
                int k = Math.abs((v - c + half)%8 - 4);
                b(u, y + k - 1, v, u, y + k, v, ORANGE);
            }
        }
        if (!near(x - 7, z - 6, x + 7, z + 6)) return;
        b(x - 5, y - 1, z - 4, x + 5, y + 1, z + 4, STEEL);
        b(x - 2, y + 2, z - 3, x + 2, y + 3, z + 3, YELLOW);
        b(x - 7, y - 4, z - 3, x - 4, y - 1, z + 1, TINT);
        deck(x - 7, z - 3, x - 4, z + 1, y - 5, METAL);
        int hook = Math.min(y - 7, drop);
        for (int d = -1; d <= 1; d += 2) {
            b(x + d*2, hook, z - 2, x + d*2, y - 2, z - 2, BAR);
            b(x + d*2, hook, z + 2, x + d*2, y - 2, z + 2, BAR);
        }
        b(x - 2, hook - 1, z - 2, x + 2, hook, z + 2, YELLOW);
        b(x, hook - 4, z, x, hook - 2, z, STEEL);
        p(x + 1, hook - 4, z, STEEL);
        p(x + 2, hook - 3, z, GRAY);
    }

    // Stairs run outside the slab footprints. Each six metres of rise ends at a full landing.
    private void flight(int x, int y, int z, int dir, int count) {
        if (!near(x, z, x + dir*(count - 1), z + 4)) return;
        for (int i = 0; i < count; i++) {
            int u = x + i*dir, level = y + i + 1;
            deck(u, z, u, z + 3, level, dir > 0 ? UP_E : UP_W);
            if (level > 1) deck(u, z, u, z + 3, level - 1, GRAY);
            b(u, level, z + 4, u, level + 1, z + 4, STEEL);
            if (i == count - 1) b(u, 1, z + 4, u, level, z + 4, STEEL);
        }
    }

    private void serviceDeck(int a, int end, int c, int r, int hatch) {
        int n = c - r, m = (a + end)/2;
        if (!near(a, n, end, c - 10)) return;
        if (near(a, n + 5, end, n + 28)) {
            deck(a + 6, n + 6, end - 6, n + 16, 6, GRATE);
            deck(a + 6, n + 6, end - 6, n + 22, 12, SMOOTH);
            for (int x = first(a + 8, 16, x0 - 1); x <= Math.min(x1 + 1, end - 8); x += 16) {
                b(x, 1, n + 6, x, 12, n + 7, STEEL);
                b(x, 1, n + 16, x, 11, n + 16, PIPE);
                deck(x, n + 6, x, n + 22, 11, METAL);
                p(x, 11, n + 12, LAMP);
                b(x, 1, n + 19, x, 3, n + 19, patina(x, n) < 60 ? RUST : GRAY);
                deck(x, n + 19, x + 1, n + 19, 4, CYAN);
            }
            for (int level = 6; level <= 12; level += 6) {
                int edge = level == 6 ? n + 16 : n + 22;
                deck(a + 6, n + 6, end - 6, n + 6, level + 1, STEEL);
                deck(a + 6, edge, end - 6, edge, level + 1, TINT);
                deck(a + 6, n + 6, a + 6, edge, level + 1, METAL);
                deck(end - 6, n + 6, end - 6, edge, level + 1, METAL);
            }
            for (int dir = -1; dir <= 1; dir += 2) {
                int x = dir == 1 ? a + 12 : end - 12;
                for (int i = 0; i < 2; i++) {
                    int start = x + dir*i*11, y = i*6, land = start + dir*6;
                    flight(start, y, n + 24, dir, 6);
                    deck(land, n + 15, land + dir*4, n + 27, y + 6, GRATE);
                    deck(land, n + 28, land + dir*4, n + 28, y + 7, METAL);
                    deck(land, n + (i == 0 ? 16 : 22), land + dir*4,
                            n + (i == 0 ? 16 : 22), y + 7, AIR);
                }
            }
            control(m, n + 7, 12, 17, 9);
            for (int x = first(a + 16, 24, x0 - 6); x <= Math.min(x1, end - 24); x += 24) {
                deck(x, n + 8, x + 6, n + 9, 7, WOOD);
                b(x + 2, 8, n + 8, x + 3, 8, n + 8, TINT);
                p(x + 5, 7, n + 11, SLAB);
                p(x + 1, 7, n + 11, SLAB);
            }
        }
        if (hatch < 0 || !near(hatch - 5, n + 21, hatch + 5, c - 10)) return;
        deck(hatch - 4, n + 22, hatch + 4, c - 12, 12, GRATE);
        deck(hatch - 3, n + 22, hatch + 3, n + 22, 13, AIR);
        for (int dir = -1; dir <= 1; dir += 2) {
            int x = hatch + dir*4;
            deck(x, n + 22, x, c - 15, 13, YELLOW);
            for (int z = first(n + 32, 18, z0 - 1); z <= Math.min(z1 + 1, c - 17); z += 18) {
                b(x, 1, z, x, 11, z, STEEL);
                deck(x - 1, z - 1, x + 1, z + 1, 1, DARK);
                p(x, 14, z, BAR);
                p(x, 15, z, AMBER);
            }
        }
    }

    private void control(int x, int n, int y, int w, int depth) {
        if (!near(x - w - 1, n - 1, x + w + 1, n + depth + 1)) return;
        int s = n + depth;
        deck(x - w - 1, n - 1, x + w + 1, s + 1, y + 6, WHITE);
        for (int d = -1; d <= 1; d += 2) {
            int z = d < 0 ? n : s;
            b(x - w, y + 1, z, x + w, y + 5, z, d < 0 ? TINT : AZURE);
            deck(x - w, z, x + w, z, y + 1, CYAN);
            b(x + d*w, y + 1, n, x + d*w, y + 5, s, METAL);
            b(x + d*w, y + 1, n + 3, x + d*w, y + 4, n + 6, AIR);
        }
        b(x - 2, y + 1, s, x + 2, y + 4, s, AIR);
        for (int u = first(x - w + 2, 6, x0 - 3); u <= Math.min(x1, x + w - 4); u += 6) {
            b(u, y + 1, n, u, y + 5, n, STEEL);
            if (Math.abs(u - x) < 6) continue;
            b(u, y + 1, s - 2, u + 3, y + 1, s - 2, WOOD);
            p(u + 1, y + 2, s - 2, NIGHT);
            p(u + 2, y + 2, s - 2, AQUA);
            p(u + 1, y + 1, s - 4, SLAB);
            p(u, y + 5, n + 3, LAMP);
        }
    }

    // A 154 m lifting body on assembly jigs. The deck remains intact even where only hoops survive.
    private void airframe(int nose, int c, int stage) {
        if (!near(nose - 2, c - 68, nose + 156, c + 68)) return;
        if (near(nose, c - 16, nose + 128, c + 16)) {
            for (int x = Math.max(x0, nose); x <= Math.min(x1, nose + 128); x++) {
                int u = x - nose;
                int w = u < 32 ? 2 + (int)Math.round(12*Math.sqrt(1 - Math.pow(1 - u/32.0, 2))) :
                        u > 108 ? 14 - (u - 108)/5 : 14;
                int ry = Math.max(2, w*4/5);
                boolean ring = u%8 == 0;
                for (int z = Math.max(z0, c - w); z <= Math.min(z1, c + w); z++) {
                    int v = Math.abs(z - c);
                    int span = section(w, ry, v);
                    int inner = v == w ? 0 : Math.min(span, section(w, ry, v + 1) + 1);
                    int top = 16 + span, base = 16 - span;
                    boolean bare = u > 24 && (stage == FRAME ||
                            stage == FITTING && z > c && u > 58 ||
                            stage == OVERHAUL && u > 78 && u < 112 && z < c);
                    boolean longeron = v <= 1 || v == w || v == 8 && u > 31;
                    if (!bare || ring || longeron) {
                        PortBlock skin = bare ? ring ? METAL : GRAY :
                                u == 34 || u == 35 || u >= 118 ? CYAN : u%16 == 0 ? LIGHT : WHITE;
                        b(x, base, z, x, 16 - inner, z, bare ? STEEL : DARK);
                        b(x, 16 + inner, z, x, top, z, skin);
                        if (v == w) b(x, 15, z, x, 17, z, ring ? METAL : bare ? GRAY : TINT);
                        if (u > 6 && u < 24 && (v >= w - 2 || u < 12))
                            b(x, 16 + inner, z, x, top, z, u == 15 || z == c ? STEEL : AZURE);
                    }
                    if (u < 7 || u == 121 || u == 128)
                        b(x, base, z, x, top, z, u < 7 ? LIGHT : STEEL);
                    if (u >= 10 && u < 121 && v <= w - 2)
                        p(x, 12, z, v == 4 ? YELLOW : v < 4 ? GRATE : METAL);
                    if (u >= 20 && u < 122 && v == 0)
                        p(x, top - 1, z, u%16 == 0 ? LAMP : XPIPE);
                }
            }
            cockpit(nose, c, stage);
        }
        for (int d = -1; d <= 1; d += 2) {
            deltaWing(nose, c, d, stage);
            if (near(nose + 110, c + d*7, nose + 155, c + d*26)) {
                boolean removed = stage == FRAME || stage == OVERHAUL && d < 0;
                engine(nose + 116, 15, c + d*15, removed);
                if (!removed) fin(nose + 111, c, d);
            }
        }
        for (int u = 24; u <= 120; u += 32) cradle(nose + u, c);
        hatches(nose, c);
    }

    private static int section(int w, int h, int v) {
        return (int)Math.round(h*Math.sqrt((double)(w*w - v*v)/(w*w)));
    }

    private void cockpit(int x, int z, int stage) {
        if (near(x + 10, z - 10, x + 28, z + 10)) {
            for (int d = -1; d <= 1; d += 2) {
                int v = z + 4*d;
                b(x + 13, 13, v - 1, x + 14, 14, v + 1, STEEL);
                b(x + 14, 15, v - 1, x + 14, 15, v + 1, AQUA);
                deck(x + 17, v - 1, x + 19, v + 1, 13, GRAY);
                b(x + 19, 14, v - 1, x + 19, 15, v + 1, BROWN);
                b(x + 24, 13, z + 4*d, x + 24, 20, z + 10*d, METAL);
                deck(x + 24, z, x + 24, z + 4*d, 20, STEEL);
            }
        }
        if (!near(x + 48, z - 12, x + 120, z + 12)) return;
        for (int u = first(x + 52, 12, x0 - 7); u <= Math.min(x1, x + 112); u += 12) {
            for (int d = -1; d <= 1; d += 2) {
                int v = z + d*10;
                b(u, 13, v, u, 21, v, PIPE);
                deck(u, v, u, z + d*7, 21, METAL);
                if (stage == FRAME) {
                    deck(u, v, u + 7, v, 14, XPIPE);
                } else if (patina(u, v) < 158) {
                    deck(u + 2, v, u + 6, v - 3*d, 13, DARK);
                    b(u + 3, 14, v - d, u + 5, 16, v - 3*d, stage == FITTING ? GRATE : CRATE);
                } else {
                    deck(u + 1, v, u + 6, v - 2*d, 13, WOOD);
                    b(u + 2, 14, v, u + 4, 14, v, TINT);
                }
            }
        }
    }

    private void hatches(int nose, int c) {
        int x = nose + 44;
        if (near(x - 5, c - 16, x + 5, c - 9)) {
            b(x - 4, 12, c - 14, x + 4, 19, c - 13, STEEL);
            b(x - 3, 13, c - 14, x + 3, 18, c - 12, AIR);
            deck(x - 3, c - 14, x + 3, c - 11, 12, GRATE);
            p(x, 19, c - 14, BLUE_LAMP);
        }
        x = nose + 32;
        if (!near(x - 18, c + 10, x + 6, c + 24)) return;
        b(x - 4, 12, c + 12, x + 4, 19, c + 14, STEEL);
        b(x - 3, 13, c + 11, x + 3, 18, c + 14, AIR);
        deck(x - 4, c + 10, x + 4, c + 21, 12, GRATE);
        deck(x - 4, c + 22, x + 4, c + 22, 13, YELLOW);
        b(x + 4, 1, c + 15, x + 4, 13, c + 15, PIPE);
        b(x + 4, 1, c + 21, x + 4, 13, c + 21, PIPE);
        flight(x - 16, 0, c + 17, 1, 12);
    }

    private void deltaWing(int nose, int c, int d, int stage) {
        if (!near(nose + 46, c + d*10, nose + 137, c + d*68)) return;
        for (int z = Math.max(z0, c - 68); z <= Math.min(z1, c + 68); z++) {
            int span = (z - c)*d - 10;
            if (span < 0) continue;
            int lead = nose + 46 + span*5/4, trail = nose + 122 + span/4;
            int y = 10 + span/16;
            boolean exposed = stage == FRAME || stage == FITTING && d > 0;
            if (stage == OVERHAUL && d < 0 && span > 36) {
                if (span > 42) continue;
                lead += (span - 36)*3;
                trail -= span - 36;
            }
            if (!exposed || span%8 == 0) {
                deck(lead, z, trail, z, y, exposed ? GRAY : WHITE);
                if (span < 32) deck(lead + 2, z, trail - 4, z, y - 1, exposed ? METAL : DARK);
                if (!exposed) {
                    deck(trail - 5, z, trail - 2, z, y, span%12 == 0 ? GRAY : LIGHT);
                    deck(lead + 4, z, lead + 6, z, y, span > 40 ? CYAN : LIGHT);
                }
            }
            deck(lead, z, lead + 1, z, y, STEEL);
            deck(trail - 1, z, trail, z, y, STEEL);
            deck((lead + trail)/2, z, (lead + trail)/2 + 1, z, y, exposed ? METAL : SMOOTH);
            if (span > 54) {
                b(lead, y, z, trail, y + (span - 54)*2, z, span == 58 ? CYAN : LIGHT);
                if (span == 58) p(lead, y + 8, z, d < 0 ? RED : GREEN);
            }
        }
    }

    private void fin(int x, int c, int d) {
        if (!near(x, c + d*13, x + 34, c + d*26)) return;
        for (int y = 20; y <= 37; y++) {
            int z = c + d*(14 + (y - 20)/2);
            int a = x + (y - 20)*4/3, end = x + 26 + (y - 20)/3;
            deck(a, z, end, z + d, y, y > 33 ? CYAN : WHITE);
            deck(a, z, a + 1, z + d, y, STEEL);
            deck(end - 2, z, end, z + d, y, LIGHT);
        }
    }

    // Annular bells are hollow. Stripped motors end at the bolted coupling on the thrust frame.
    private void engine(int x, int y, int c, boolean stripped) {
        int run = stripped ? 17 : 36;
        if (!near(x, c - 8, x + run, c + 8)) return;
        for (int u = Math.max(x0, x); u <= Math.min(x1, x + run); u++) {
            int k = u - x;
            int r = k < 7 ? 3 + k/2 : k <= 17 ? 7 : k < 24 ? 6 - (k - 18)/2 : 4 + (k - 24)/3;
            for (int z = Math.max(z0, c - r); z <= Math.min(z1, c + r); z++) {
                int d = Math.abs(z - c), span = section(r, r, d);
                int wall = d == r ? 0 : Math.min(span, section(r, r, d + 1) + 1);
                PortBlock skin = k == 17 || k == 36 || k == 24 ? METAL :
                        k > 18 ? k%4 == 0 ? GRAY : DARK : stripped ? GRATE : k%7 == 0 ? CYAN : WHITE;
                b(u, y - span, z, u, y - wall, z, skin);
                b(u, y + wall, z, u, y + span, z, skin);
                if (k == 1 || k == 14) b(u, y - span, z, u, y + span, z, GRATE);
                if (d == 0 && k < 22) b(u, y - 1, z, u, y + 1, z, XPIPE);
                if (k == 17 && (d == 0 || d == 6)) b(u, y - span, z, u, y + span, z, STEEL);
            }
        }
    }

    private void cradle(int x, int c) {
        if (!near(x - 3, c - 16, x + 3, c + 16)) return;
        deck(x - 3, c - 16, x + 3, c + 16, 0, DARK);
        b(x - 2, 1, c - 15, x + 2, 2, c + 15, STEEL);
        deck(x - 2, c - 15, x + 2, c + 15, 3, RUST);
        for (int d = -1; d <= 1; d += 2) {
            for (int v = 5; v <= 14; v++) {
                int top = 4 + (v - 5)*(v - 5)/10;
                int z = c + d*v;
                b(x - 1, 3, z, x + 1, top, z, GRAY);
                deck(x - 2, z, x + 2, z, top, METAL);
            }
            b(x, 4, c + d*15, x, 10, c + d*15, PIPE);
            p(x, 11, c + d*15, YELLOW);
        }
    }

    private void bellRack(int x, int c, int count) {
        if (!near(x - 8, c - 9, x + 32, c + 22*count - 12)) return;
        for (int i = 0; i < count; i++) {
            int z = c + 22*i;
            if (!near(x - 8, z - 9, x + 32, z + 9)) continue;
            engine(x - 6, 11, z, i%2 == 1);
            for (int u = x; u <= x + (i%2 == 1 ? 8 : 24); u += 8) {
                b(u - 1, 1, z - 7, u + 1, 2, z + 7, STEEL);
                for (int d = -1; d <= 1; d += 2) {
                    b(u, 3, z + d*6, u, 8, z + d*6, RUST);
                    deck(u - 1, z + d*6, u + 1, z + d*3, 8, METAL);
                }
            }
        }
    }

    // Freestanding triangulated hoist with a cantilever, counterweight and suspended grab.
    private void dockTower(int x, int c, int high, int dir) {
        if (!near(x - 7, c - 24, x + 7, c + 24)) return;
        int tip = c + dir*22, weight = c - dir*10;
        if (near(x - 7, c - 7, x + 7, c + 7)) {
            deck(x - 7, c - 7, x + 7, c + 7, 0, DARK);
            for (int d = -1; d <= 1; d += 2) {
                int v = c + 4*d;
                for (int j = -1; j <= 1; j += 2) {
                    int u = x + j*4;
                    b(u - 1, 1, v - 1, u + 1, 3, v + 1, BRICK);
                    b(u, 4, v, u, high + 6, v, STEEL);
                }
                for (int y = 4; y <= high; y++) {
                    int k = Math.abs((y - 4)%16 - 8) - 4;
                    b(x + k, y, v, x + k, y + 1, v, LIGHT);
                    b(x + d*4, y, c + k, x + d*4, y + 1, c + k, METAL);
                }
            }
            b(x - 5, high + 5, c - 5, x + 5, high + 6, c + 5, GRAY);
            b(x, high + 7, c, x, high + 11, c, PIPE);
            p(x, high + 12, c, AMBER);
        }
        b(x - 2, high, weight, x + 2, high + 1, tip, STEEL);
        b(x - 3, high - 4, weight, x + 3, high, weight + dir*4, ROCK);
        deck(x - 1, weight, x + 1, tip, high + 4, YELLOW);
        for (int z = Math.max(z0, Math.min(weight, tip)); z <= Math.min(z1, Math.max(weight, tip)); z++) {
            int y = high + 1 + Math.abs(Math.abs(z - weight)%6 - 3);
            b(x, y - 1, z, x, y, z, RUST);
        }
        for (int d = -1; d <= 1; d += 2)
            b(x + d, high - 10, tip, x + d, high - 1, tip, BAR);
        b(x - 2, high - 11, tip - 1, x + 2, high - 10, tip + 1, YELLOW);
        b(x, high - 13, tip, x, high - 12, tip, STEEL);
    }

    private void workshop(int a, int end, int c, int r, int use) {
        int mid = (a + end)/2;
        if (use == PROPULSION) {
            bellRack(a + 22, c - 26, 2);
            bellRack(mid + 8, c + 14, 2);
            dockTower(a + 24, c + 32, 21, -1);
            serviceTrain(end - 28, c - 27);
        } else {
            // Open wheel shop. Two parallel rails pass between dismounted struts.
            for (int d = -1; d <= 1; d += 2) {
                int z = c + d*27;
                deck(a + 10, z - 4, end - 10, z - 4, 0, STEEL);
                deck(a + 10, z + 4, end - 10, z + 4, 0, STEEL);
                for (int x = first(a + 18, 26, x0 - 8); x <= Math.min(x1 + 8, end - 22); x += 26) {
                    if (!near(x - 8, z - 8, x + 8, z + 8)) continue;
                    deck(x - 7, z - 6, x + 7, z + 6, 1, METAL);
                    b(x - 1, 2, z - 1, x + 1, 10, z + 1, STEEL);
                    b(x, 11, z, x, 15, z, PIPE);
                    deck(x - 5, z, x + 5, z, 11, GRATE);
                    for (int j = -1; j <= 1; j += 2) {
                        b(x - 5, 3, z + 3*j, x + 5, 3, z + 3*j, XPIPE);
                        for (int k = -1; k <= 1; k += 2) {
                            int u = x + 4*k;
                            b(u - 1, 2, z + j*4, u + 1, 6, z + j*5, BLACK);
                            b(u - 2, 3, z + j*4, u + 2, 5, z + j*5, BLACK);
                            p(u, 4, z + j*5, LIGHT);
                        }
                    }
                    b(x, 3, z - 3, x, 3, z + 3, ZPIPE);
                }
            }
            tug(mid, c + 3, 1, ORANGE, false);
            serviceTrain(a + 28, c - 8);
        }
        for (int x = first(a + 18, 28, x0 - 11); x <= Math.min(x1, end - 24); x += 28) {
            int z = c + r - 14;
            b(x, 1, z, x + 10, 1, z + 3, WOOD);
            b(x, 2, z + 2, x + 6, 3, z + 2, patina(x, z) < 140 ? GRATE : METAL);
            p(x + 8, 2, z + 1, AQUA);
            b(x, 1, z + 5, x + 10, 4, z + 5, STEEL);
            deck(x, z + 5, x + 10, z + 5, 5, CYAN);
        }
    }

    // Outside the hangars a captive test article is still tied into two servicing masts.
    private void testStand(int x, int c) {
        if (!near(x - 144, c - 146, x + 144, c + 146)) return;
        apron(x - 144, c - 146, x + 144, c + 146);
        for (int u = Math.max(x0, x - 138); u <= Math.min(x1, x + 138); u++) {
            for (int z = Math.max(z0, c - 138); z <= Math.min(z1, c + 138); z++) {
                int dx = Math.abs(u - x), dz = Math.abs(z - c), q = dx*dx + dz*dz;
                if (q > 138*138) continue;
                PortBlock m = q < 38*38 ? SLATE : q < 84*84 ? ROCK : SMOOTH;
                if (q >= 135*135 || q >= 83*83 && q < 85*85) m = GRAY;
                if (q >= 116*116 && q < 118*118 || q >= 47*47 && q < 48*48) m = WHITE;
                if (q > 108*108 && (dx < 2 || dz < 2 || Math.abs(dx - dz) <= 2)) m = ORANGE;
                if (q < 36*36 && dx < 11) m = GRATE;
                p(u, 0, z, m);
            }
        }
        if (near(x - 26, c - 26, x + 26, c + 26)) {
            for (int z = Math.max(z0, c - 16); z <= Math.min(z1, c + 16); z++) {
                int d = Math.abs(z - c);
                int span = section(16, 16, d);
                b(x - span, 1, z, x + span, 3, z, BRICK);
                deck(x - span, z, x + span, z, 4, STEEL);
                if (d <= 11) {
                    int w = section(11, 11, d);
                    deck(x - w, z, x + w, z, 4, GRATE);
                }
            }
            for (int y = 9; y <= 81; y++) {
                int r = y < 20 ? 9 : y < 49 ? 10 : y < 60 ? 8 :
                        Math.max(1, 8 - (y - 60)*(y - 55)/70);
                for (int z = Math.max(z0, c - r); z <= Math.min(z1, c + r); z++) {
                    int v = Math.abs(z - c);
                    int w = section(r, r, v);
                    int inner = v == r ? 0 : Math.min(w, section(r, r, v + 1) + 1);
                    PortBlock m = y < 13 || y > 77 ? DARK : y%16 < 2 ? CYAN : y > 59 ? PALE : WHITE;
                    if (y >= 55 && y <= 58 && v < 7) m = NIGHT;
                    if (y == 9 || y == 49 || y == 60 || y == 81) deck(x - w, z, x + w, z, y, METAL);
                    if (y > 25 && y < 40 && v > 3 && v < 9 && y%5 != 0) {
                        deck(x - w, z, x - inner, z, y, GRATE);
                    } else {
                        deck(x - w, z, x - inner, z, y, m);
                    }
                    deck(x + inner, z, x + w, z, y, v == 0 ? METAL : m);
                }
            }
            for (int d = -1; d <= 1; d += 2) {
                for (int j = -1; j <= 1; j += 2) {
                    int a = x + d*5, z = c + j*5;
                    b(a - 2, 5, z - 2, a + 2, 6, z + 2, DARK);
                    b(a - 1, 7, z - 1, a + 1, 9, z + 1, GRAY);
                }
                for (int y = 6; y <= 32; y++) {
                    int v = 9 + (32 - y)/2;
                    deck(x + d*8, c - 1, x + d*v, c + 1, y, y < 10 ? STEEL : LIGHT);
                    deck(x - 1, c + d*8, x + 1, c + d*v, y, y < 10 ? STEEL : WHITE);
                }
                b(x + d*16, 1, c - 2, x + d*19, 5, c + 2, STEEL);
                b(x - 2, 1, c + d*16, x + 2, 5, c + d*19, STEEL);
            }
        }
        for (int d = -1; d <= 1; d += 2) {
            int z = c + d*39;
            dockTower(x, z, d == -1 ? 70 : 56, -d);
            if (near(x - 4, c, x + 4, z)) {
                for (int y = 24; y <= (d < 0 ? 65 : 48); y += 20) {
                    deck(x - 1, c + d*9, x + 1, z, y, STEEL);
                    deck(x, c + d*9, x, z, y + 1, ZPIPE);
                    b(x, y - 2, c + d*9, x, y + 2, c + d*9, METAL);
                }
            }
            masts(x + d*104, c - 76, c + 76, 152);
            for (int j = -1; j <= 1; j += 2) {
                int anchor = x + d*50, v = c + j*50;
                if (!near(anchor - 7, v - 7, anchor + 7, v + 7)) continue;
                b(anchor - 6, 1, v - 6, anchor + 6, 2, v + 6, BRICK);
                b(anchor - 4, 3, v - 4, anchor + 4, 4, v + 4, GRAY);
                deck(anchor - 3, v - 3, anchor + 3, v + 3, 5, GRATE);
                b(anchor, 6, v, anchor, 9, v, PIPE);
                p(anchor, 10, v, AMBER);
            }
        }
        // Blast shelter overlooks the pad. Its outer roof projects over the full stair landing.
        int front = c + 108;
        if (near(x + 14, front - 6, x + 88, front + 24)) {
            b(x + 31, 1, front, x + 83, 8, front + 19, ROCK);
            b(x + 34, 1, front, x + 80, 5, front + 19, AIR);
            deck(x + 30, front - 3, x + 84, front + 21, 8, METAL);
            for (int u = x + 38; u < x + 82; u += 10)
                b(u, 1, front + 2, u + 1, 5, front + 3, BRICK);
            control(x + 57, front + 2, 8, 20, 14);
            flight(x + 22, 0, front + 8, 1, 8);
            serviceTrain(x + 56, front + 11);
        }
    }

    private void firingCell(int x, int c) {
        if (!near(x - 108, c - 78, x + 108, c + 78)) return;
        apron(x - 108, c - 78, x + 108, c + 78);
        deck(x - 54, c - 18, x + 96, c + 18, 0, SLATE);
        deck(x - 12, c - 10, x + 90, c + 10, 0, GRATE);
        for (int d = -1; d <= 1; d += 2) {
            int z = c + 28*d;
            if (near(x - 80, z, x + 101, z + 18*d)) {
                for (int j = 0; j <= 7; j++) {
                    int v = z + j*d;
                    b(x - 56 + 4*j, 1, v, x + 94, 24 - j*3, v, j%2 == 0 ? ROCK : STONE);
                }
                deck(x - 56, z, x + 94, z, 25, LIGHT);
                for (int u = first(x - 48, 16, x0 - 2); u <= Math.min(x1 + 2, x + 90); u += 16)
                    b(u - 1, 1, z + 8*d, u + 1, 10, z + 9*d, BRICK);
            }
            deck(x - 88, c + d*9, x + 6, c + d*9, 0, STEEL);
        }
        if (near(x + 66, c - 26, x + 98, c + 26)) {
            for (int u = Math.max(x0, x + 66); u <= Math.min(x1, x + 98); u++) {
                int top = 2 + (u - x - 66)*(u - x - 66)/32;
                b(u, 1, c - 26, u, top, c + 26, ROCK);
                deck(u, c - 26, u, c + 26, top, top%6 == 0 ? STEEL : GRAY);
                deck(u, c - 12, u, c + 12, top, DARK);
            }
        }
        bellRack(x - 30, c, 1);
        dockTower(x - 18, c + 21, 34, -1);
        if (near(x - 104, c - 66, x - 46, c + 32)) {
            b(x - 97, 1, c - 56, x - 53, 2, c - 34, BRICK);
            control(x - 75, c - 54, 2, 18, 17);
            flight(x - 99, 0, c - 49, 1, 2);
            for (int d = -1; d <= 1; d += 2) {
                b(x - 68, 1, c + d*14, x - 65, 14, c + d*17, STEEL);
                b(x - 65, 10, c + d*15, x - 48, 10, c + d*15, XPIPE);
                b(x - 48, 1, c + d*15, x - 48, 10, c + d*15, PIPE);
            }
            deck(x - 68, c - 14, x - 65, c + 14, 14, GRAY);
        }
        tug(x - 82, c + 38, 1, LIGHT, true);
    }

    private void tankFarm(int x, int c) {
        if (!near(x - 80, c - 106, x + 80, c + 106)) return;
        apron(x - 80, c - 106, x + 80, c + 106);
        for (int d = -1; d <= 1; d += 2) {
            int u = x + 40*d;
            vessel(u, c - 60, 22, d > 0 ? 54 : 46);
            vessel(u, c, 19, 36);
            vessel(u, c + 56, 15, d > 0 ? 27 : 32);
            if (near(x - 6, c - 88, x + 6, c + 86)) {
                deck(x + d*3, c - 85, x + d*3, c + 84, 9, ZPIPE);
                deck(x + d*4, c - 85, x + d*4, c + 84, 10, d < 0 ? CYAN : LIGHT);
                b(x + d*3, 1, c - 85, x + d*3, 9, c - 85, PIPE);
                b(x + d*3, 1, c + 84, x + d*3, 9, c + 84, PIPE);
                for (int v = first(c - 84, 14, z0); v <= Math.min(z1, c + 84); v += 14) {
                    b(x + d*5, 1, v, x + d*5, 8, v, STEEL);
                    deck(x, v, x + d*5, v, 8, METAL);
                }
            }
            for (int i = -1; i <= 1; i++) {
                int z = c + (i < 0 ? -60 : i*56);
                if (!near(x, z - 2, u, z + 2)) continue;
                deck(x + d*3, z, u - 15*d, z, 9, XPIPE);
                deck(x + d*4, z + 2, u - 15*d, z + 2, 10, METAL);
                b(x + 12*d, 1, z, x + 12*d, 10, z, PIPE);
                p(x + 12*d, 11, z, RED);
            }
        }
        serviceTrain(x - 10, c + 94);
    }

    // Dry shells only, with rolled seams, footings and a vent at the crown.
    private void vessel(int x, int c, int r, int h) {
        if (!near(x - r - 4, c - r - 4, x + r + 4, c + r + 4)) return;
        for (int z = Math.max(z0, c - r - 3); z <= Math.min(z1, c + r + 3); z++) {
            int v = Math.abs(z - c), base = section(r + 3, r + 3, v);
            deck(x - base, z, x + base, z, 0, SLATE);
            if (v > r) continue;
            int w = section(r, r, v), inner = v == r ? 0 : Math.min(w, section(r, r, v + 1) + 1);
            for (int d = -1; d <= 1; d += 2) {
                int out = x + w*d, in = x + inner*d;
                b(out, 1, z, in, h, z, LIGHT);
                b(out, 1, z, in, 3, z, BRICK);
                b(out, h - 10, z, in, h - 8, z, CYAN);
                for (int y = 7; y <= h; y += 10) deck(out, z, in, z, y, GRAY);
                if (v == 0 || v == r/2)
                    b(out + d, 1, z, out + d, h, z, PIPE);
            }
            for (int u = Math.max(x0, x - w); u <= Math.min(x1, x + w); u++) {
                int q = (u - x)*(u - x) + v*v;
                int top = h + Math.max(0, (r*r - q)/(3*r));
                p(u, top, z, top == h ? METAL : WHITE);
            }
        }
        b(x - 2, h + r/3, c - 2, x + 2, h + r/3 + 1, c + 2, GRATE);
        b(x, h + r/3 + 2, c, x, h + r/3 + 6, c, PIPE);
        p(x, h + r/3 + 7, c, RED);
    }

    // Through-freight sheds. The apron face accepts dollies, the road face backs onto the truck court.
    private void depot(int a, int end, int c, int half, int air, int kind) {
        int n = c - half, s = c + half, mid = (a + end)/2;
        if (!near(a - 32, n - 5, end + 32, s + 5)) return;
        int apronFace = air > 0 ? end : a, roadFace = air > 0 ? a : end;
        PortBlock band = kind == 0 ? ICE : kind == 1 ? GRAY : kind == 2 ? CYAN : BLUE;
        t.pad(a - 21, n - 4, end + 21, s + 4, TILE);
        t.pad(a, n, end, s, SMOOTH);
        deck(mid - 6, n, mid - 6, s, 0, YELLOW);
        deck(mid + 6, n, mid + 6, s, 0, YELLOW);
        if (near(a - 2, n - 2, end + 2, s + 2)) {
            // Asymmetrical sawtooth roof with glazed risers and exposed triangular end walls.
            for (int x = Math.max(x0, a - 2); x <= Math.min(x1, end + 2); x++) {
                int step = (Math.min(end, Math.max(a, x)) - a)%20, y = 21 + step/4;
                deck(x, n - 2, x, s + 2, y, step == 19 ? STEEL : step%5 == 0 ? WHITE : LIGHT);
                if (step == 0 && x > a && x <= end) {
                    b(x, 21, n, x, 25, s, AZURE);
                    deck(x, n, x, s, 25, METAL);
                }
                if (x == a || x == end) b(x, 20, n, x, y, s, WHITE);
                if (x < a || x > end) continue;
                b(x, 1, n, x, y, n, LIGHT);
                b(x, 1, s, x, y, s, LIGHT);
                b(x, 14, n, x, 17, n, step%5 == 0 ? WHITE : TINT);
                b(x, 10, s, x, 13, s, step%5 == 0 ? WHITE : AZURE);
                if (step == 2) deck(x, n, x, s, 20, ZPIPE);
            }
            for (int z = first(n, 24, z0 - 1); z <= Math.min(s, z1 + 1); z += 24) {
                deck(a, z, end, z, 19, STEEL);
                for (int u = first(a + 10, 20, x0 - 2); u <= Math.min(x1 + 2, end - 3); u += 20) {
                    b(u, 19, z, u, 22, z, GRAY);
                    deck(u - 2, z, u + 2, z, 18, patina(u, z) < 80 ? LAMP : GRATE);
                }
            }
            deck(a, n - 1, end, n - 1, 7, band);
            deck(a, s + 1, end, s + 1, 7, band);
            b(mid - 4, 1, n, mid + 4, 5, n, AIR);
            b(mid - 4, 1, s, mid + 4, 6, s, AIR);
            gallery(a, end, n);
        }

        for (int d = -1; d <= 1; d += 2) {
            int x = d == air ? apronFace : roadFace;
            if (!near(x - 28, n, x + 28, s)) continue;
            b(x, 1, n, x, 20, s, LIGHT);
            b(x, 1, n, x, 3, s, BRICK);
            b(x, 10, n, x, 11, s, band);
            b(x, 14, n, x, 17, s, TINT);
            deck(x + d, n, x + d, s, 18, METAL);
            deck(x, n + 6, x + d*7, s - 6, 9, WHITE);
            deck(x + d*7, n + 6, x + d*7, s - 6, 9, band);
            for (int z = first(c - 24*((half - 12)/24) - 12, 24, z0 - 1); z <= Math.min(z1 + 1, s); z += 24) {
                b(x + d, 1, z, x + d, 19, z, METAL);
                b(x, 1, z, x, 20, z, WHITE);
                deck(x, z, x + d*6, z, 8, GRAY);
            }
            for (int z = first(c - 24*((half - 36)/24), 24, z0 - 9); z <= Math.min(z1 + 9, s - 12); z += 24) {
                int ready = patina(x, z);
                b(x, 1, z - 5, x, 8, z + 5, STEEL);
                b(x, 1, z - 4, x, 7, z + 4, ready < 52 && z != c ? GRATE : AIR);
                deck(x, z - 5, x + d*19, z - 5, 0, WHITE);
                deck(x, z + 5, x + d*19, z + 5, 0, WHITE);
                deck(x, z - 4, x, z + 4, 0, DARK);
                p(x + d, 8, z, ready < 52 ? RED : AMBER);
                if (z == c && kind != 1 || ready < 52) continue;
                if (d != air && ready < 190) tug(x + d*3, z, d, ready < 118 ? RED : LIGHT, true);
                if (d == air && ready > 150) serviceTrain(x + d*14, z);
            }
        }
        if (!near(a, n + 26, end, s)) return;
        if (end - a < 60) {
            vehicleBays(a, end, c, n, s);
            return;
        }
        // Preserve both the central longitudinal aisle and each transverse doorway.
        for (int z = first(c - 24*((half - 36)/24) + 12, 24, z0 - 6); z <= Math.min(z1 + 6, s - 9); z += 24) {
            for (int d = -1; d <= 1; d += 2) {
                int x = mid + d*10, far = d == 1 ? end - 9 : a + 9;
                if (!near(x, z - 6, far, z + 6)) continue;
                if (kind == 1) {
                    deck(x, z - 3, far, z + 3, 0, GRAY);
                    if (Math.abs(far - x) >= 20) {
                        tug(x + d*2, z, d, patina(x, z) < 160 ? ORANGE : LIGHT, false);
                        b(x + d*14, 1, z + 4, far, 2, z + 5, METAL);
                        deck(x + d*14, z + 4, far, z + 5, 3, OAK);
                        b(x + d*15, 4, z + 5, far, 4, z + 5, GRATE);
                    }
                } else if (kind == 0 || (z - c + 12)%72 == 0) {
                    rollers(Math.min(x, far), Math.max(x, far), z, kind);
                } else {
                    for (int u = first(Math.min(x, far), 12, x0 - 9); u <= Math.min(x1, Math.max(x, far) - 9); u += 12)
                        shelving(u, z, kind == 3 ? 3 : 2);
                }
            }
        }
    }

    private void vehicleBays(int a, int end, int c, int n, int s) {
        int m = (a + end)/2;
        for (int z = first(c - 36, 24, z0 - 5); z <= Math.min(z1 + 5, s - 10); z += 24) {
            if (z < n + 32) continue;
            for (int d = -1; d <= 1; d += 2) {
                int u = m + d*14;
                if (!near(u - 5, z - 5, u + 5, z + 5)) continue;
                deck(u - 4, z - 3, u + 4, z + 3, 0, DARK);
                deck(u - 4, z, u + 4, z, 0, GRATE);
                if (patina(u, z) > 88) tug(u - d*4, z, d, ORANGE, false);
                for (int j = -1; j <= 1; j += 2) {
                    b(u, 1, z + j*4, u, 6, z + j*4, CYAN);
                    deck(u - 2, z + j*4, u + 2, z + j*3, 2, STEEL);
                    p(u, 7, z + j*4, METAL);
                }
                deck(u, z - 4, u, z + 4, 7, GRAY);
                p(u, 6, z, LAMP);
            }
        }
    }

    private void gallery(int a, int end, int n) {
        if (!near(a, n, end, n + 24)) return;
        int m = (a + end)/2;
        for (int x = first(a + 3, 14, x0); x <= Math.min(x1, end - 3); x += 14) {
            if (Math.abs(x - m) > 5) {
                b(x, 1, n + 2, x, 12, n + 2, STEEL);
                b(x, 1, n + 13, x, 12, n + 13, STEEL);
            }
            deck(x, n + 2, x, n + 15, 5, METAL);
        }
        for (int i = 0; i < 2; i++) {
            int y = 6*(i + 1), start = a + 5 + 12*i, land = start + 6;
            deck(a + 2, n + 1, end - 2, n + 15, y, SMOOTH);
            deck(a + 2, n + 15, end - 2, n + 15, y + 1, AZURE);
            deck(a + 2, n + 1, a + 2, n + 15, y + 1, STEEL);
            deck(end - 2, n + 1, end - 2, n + 15, y + 1, STEEL);
            flight(start, y - 6, n + 17, 1, 6);
            deck(land, n + 15, land + 5, n + 20, y, METAL);
            deck(land, n + 21, land + 5, n + 21, y + 1, GRAY);
            deck(land, n + 15, land + 5, n + 15, y + 1, AIR);
        }
        control(m, n + 2, 12, Math.min(26, (end - a)/2 - 7), 9);
        for (int x = first(a + 6, 14, x0 - 7); x <= Math.min(x1, end - 12); x += 14) {
            deck(x, n + 4, x + 7, n + 5, 7, OAK);
            b(x + 4, 8, n + 4, x + 6, 8, n + 4, NIGHT);
            p(x + 2, 7, n + 7, SLAB);
            p(x + 6, 7, n + 7, SLAB);
            p(x, 11, n + 9, LAMP);
        }
    }

    private void rollers(int a, int end, int z, int kind) {
        if (!near(a, z - 5, end, z + 5)) return;
        deck(a, z - 3, end, z + 3, 1, STEEL);
        for (int x = first(a, 2, x0); x <= Math.min(x1, end); x += 2)
            deck(x, z - 2, x, z + 2, 2, ZPIPE);
        for (int x = first(a + 4, 14, x0 - 6); x <= Math.min(x1, end - 6); x += 14) {
            b(x, 1, z - 4, x + 1, 7, z - 4, METAL);
            b(x, 1, z + 4, x + 1, 7, z + 4, METAL);
            deck(x, z - 4, x + 1, z + 4, 8, WHITE);
            p(x, 7, z, BLUE_LAMP);
            if (patina(x, z) < 152) {
                b(x + 2, 3, z - 2, x + 5, 5, z + 2, kind == 0 ? GRATE : LIGHT);
                deck(x + 2, z - 1, x + 5, z + 1, 6, kind == 0 ? XPIPE : METAL);
            }
        }
    }

    private void shelving(int x, int z, int levels) {
        if (!near(x, z - 4, x + 9, z + 4)) return;
        for (int d = -1; d <= 1; d += 2) {
            b(x, 1, z + d*4, x, levels*5, z + d*4, STEEL);
            b(x + 9, 1, z + d*4, x + 9, levels*5, z + d*4, STEEL);
        }
        for (int i = 0; i < levels; i++) {
            int y = 1 + 5*i;
            deck(x, z - 4, x + 9, z + 4, y, GRATE);
            for (int d = -1; d <= 1; d += 2) {
                int mode = patina(x + i, z + d*3);
                if (mode < 80) continue;
                deck(x + 1, z + d, x + 8, z + d*3, y + 1, WOOD);
                b(x + 2, y + 2, z + d, x + 7, y + 3, z + d*3, mode < 128 ? CRATE : PALE);
                b(x + 4, y + 2, z + d*3, x + 4, y + 3, z + d*3, GRAY);
            }
        }
    }

    // Road trailers are parked rear-first. x is the loading end of the vehicle.
    private void tug(int x, int z, int d, PortBlock paint, boolean trailer) {
        int cab = x + d*(trailer ? 14 : 4);
        if (!near(x, z - 2, cab + d*4, z + 2)) return;
        deck(x, z - 1, cab + d*4, z + 1, 2, DARK);
        if (trailer) {
            b(x, 3, z - 1, x + 11*d, 5, z + 1, LIGHT);
            deck(x, z - 1, x + 11*d, z + 1, 6, WHITE);
            b(x, 3, z - 1, x, 5, z + 1, GRATE);
            b(x + 11*d, 3, z - 1, x + 11*d, 5, z + 1, paint);
            p(x + 12*d, 3, z, STEEL);
            p(x + 13*d, 3, z, XPIPE);
        } else {
            b(x, 2, z - 2, x + 3*d, 3, z + 2, paint);
            deck(x, z - 1, x + 2*d, z + 1, 4, GRATE);
        }
        b(cab, 2, z - 2, cab + d*3, 3, z + 2, paint);
        b(cab, 4, z - 1, cab + d*2, 4, z + 1, TINT);
        deck(cab, z - 1, cab + d*2, z + 1, 5, paint);
        p(cab, 6, z, ORANGE);
        for (int side = -1; side <= 1; side += 2) {
            int v = z + side*2;
            b(x + d, 1, v, x + d*2, 2, v, BLACK);
            b(cab + d, 1, v, cab + d*2, 2, v, BLACK);
            if (trailer) b(x + d*9, 1, v, x + d*10, 2, v, BLACK);
            p(cab + d*3, 3, z + side, FROST);
            p(x, 2, z + side, RED);
        }
    }

    private void serviceTrain(int x, int z) {
        if (!near(x - 12, z - 2, x + 12, z + 2)) return;
        tug(x + 4, z, 1, ORANGE, false);
        for (int a = x - 12; a < x + 4; a += 8) {
            deck(a, z - 1, a + 5, z + 1, 2, STEEL);
            deck(a + 6, z, a + 7, z, 2, XPIPE);
            for (int d = -1; d <= 1; d += 2) {
                p(a + 1, 1, z + d, BLACK);
                p(a + 4, 1, z + d, BLACK);
            }
            if (patina(a, z) < 172) {
                b(a + 1, 3, z - 1, a + 4, 4, z + 1, LIGHT);
                deck(a + 1, z, a + 4, z, 5, METAL);
            }
        }
    }

    private void yard(int x, int n, int columns, int rows, boolean railCrane) {
        int last = x + (columns - 1)*12 + 4, s = n + 18*rows - 1;
        if (!near(x - 9, n - 5, last + 9, s + 3)) return;
        t.pad(x - 8, n - 5, last + 8, s + 3, TILE);
        for (int a = first(x, 12, x0 - 5); a <= Math.min(x1 + 1, last); a += 12) {
            deck(a - 1, n, a - 1, s, 0, LIGHT);
            deck(a + 5, n, a + 5, s, 0, LIGHT);
            for (int z = first(n, 18, z0 - 13); z <= Math.min(z1, s); z += 18) {
                int k = patina(a, z);
                deck(a, z + 13, a + 4, z + 13, 0, WHITE);
                if (k < 48 || (z - n)/18 == rows/2) continue;
                int height = k < 142 ? 1 : k < 225 ? 2 : 3;
                for (int i = 0; i < height; i++)
                    container(a, 1 + i*4, z, k > 244 && i == 0);
            }
        }
        if (railCrane) {
            int c = n + (rows/2)*18 + 6;
            for (int d = -1; d <= 1; d += 2) {
                int a = d < 0 ? x - 5 : last + 5;
                deck(a, n - 4, a, s, 0, STEEL);
                deck(a + d*2, n - 4, a + d*2, s, 0, ORANGE);
            }
            portal(x - 5, last + 5, c);
        }
    }

    private void container(int x, int y, int z, boolean open) {
        int k = patina(x + y, z + y)%8;
        PortBlock paint = switch (k) {
            case 0 -> CYAN;
            case 1 -> RUST;
            case 2 -> BLUE;
            case 3 -> WHITE;
            case 4 -> MUD;
            case 5 -> ICE;
            default -> LIGHT;
        };
        deck(x, z, x + 4, z + 11, y, STEEL);
        deck(x, z, x + 4, z + 11, y + 3, paint);
        b(x, y + 1, z, x + 4, y + 2, z, GRATE);
        if (!open) b(x, y + 1, z + 11, x + 4, y + 2, z + 11, METAL);
        else deck(x + 1, z + 11, x + 3, z + 11, y, UP_N);
        for (int a = x; a <= x + 4; a += 4) {
            b(a, y + 1, z, a, y + 2, z + 11, paint);
            for (int v = z; v <= z + 11; v += 5)
                b(a, y + 1, v, a, y + 2, v, k == 1 ? BROWN : GRAY);
        }
    }

    private void portal(int a, int end, int z) {
        if (!near(a - 3, z - 10, end + 3, z + 10)) return;
        int load = a + 19;
        for (int d = -1; d <= 1; d += 2) {
            int x = d < 0 ? a : end;
            b(x - 1, 1, z - 9, x + 1, 2, z + 9, STEEL);
            for (int j = -1; j <= 1; j += 2) {
                for (int y = 3; y <= 22; y++) {
                    int v = z + j*(9 - y/4);
                    b(x - 1, y, v - 1, x + 1, y, v + 1, y%6 == 0 ? LIGHT : CYAN);
                }
            }
            int v = z + d*4;
            deck(a - 2, v - 1, end + 2, v + 1, 22, STEEL);
            deck(a - 2, v - 1, end + 2, v + 1, 26, CYAN);
            for (int u = Math.max(x0, a); u <= Math.min(x1, end); u++) {
                int level = 22 + Math.abs((u - a)%8 - 4);
                b(u, level - 1, v, u, level, v, METAL);
            }
            b(load - 2, 13, z + d*5, load - 2, 23, z + d*5, BAR);
            b(load + 2, 13, z + d*5, load + 2, 23, z + d*5, BAR);
        }
        b(load - 3, 23, z - 5, load + 3, 25, z + 5, GRAY);
        b(load - 1, 26, z - 3, load + 1, 27, z + 3, YELLOW);
        deck(load - 2, z - 6, load + 2, z + 5, 13, YELLOW);
        container(load - 2, 9, z - 6, false);
    }
}
