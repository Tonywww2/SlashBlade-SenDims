package com.tonywww.slashblade_sendims.worldgen.mega.airport;

import java.util.Arrays;

import static com.tonywww.slashblade_sendims.worldgen.mega.airport.PortBlock.*;

/** Excavations and deposits on the abandoned outdoor hardstands of Wangshu. */
final class MoonWeathering {
    private MoonWeathering() {}

    // The cell containing the tile centre owns every footprint within eight metres.
    // Build once, in painting order. No world, tile, random stream or seed in the index.
    private static final int COLS = (MoonField.EAST - MoonField.WEST + 64) >> 6;
    private static final int ROWS = (MoonField.SOUTH - MoonField.NORTH + 64) >> 6;
    private static final Scene[][] CELLS = new Scene[ROWS * COLS][];

    private static void add(Scene scene) {
        int left = Math.max(0, (scene.west - 8 - MoonField.WEST) >> 6);
        int right = Math.min(COLS - 1, (scene.east + 8 - MoonField.WEST) >> 6);
        int top = Math.max(0, (scene.north - 8 - MoonField.NORTH) >> 6);
        int bottom = Math.min(ROWS - 1, (scene.south + 8 - MoonField.NORTH) >> 6);
        for (int j = top; j <= bottom; j++) for (int i = left; i <= right; i++) {
            int k = i + j * COLS;
            Scene[] old = CELLS[k];
            Scene[] next = old == null ? new Scene[1] : Arrays.copyOf(old, old.length + 1);
            next[next.length - 1] = scene;
            CELLS[k] = next;
        }
    }

    static void draw(PortTile t) {
        int x = t.x0 + 8, z = t.z0 + 8;
        int i = (x - MoonField.WEST) >> 6, j = (z - MoonField.NORTH) >> 6;
        if (i < 0 || i >= COLS || j < 0 || j >= ROWS) return;
        Scene[] local = CELLS[i + j * COLS];
        if (local == null) return;
        FlightRoute.Point[] nearby = FlightRoute.nearby(x, z);
        for (Scene scene : local) {
            if (t.near(scene.west, scene.north, scene.east, scene.south) && scene.active(t))
                scene.draw(t, nearby);
        }
    }

    private static boolean reserved(int x, int z, FlightRoute.Point[] nearby) {
        if (Math.abs(x) <= 145 && z >= -145 && z <= 120) return true;
        // All levels, including the approach to each encounter. 22 + 10 + 8 < lookup range.
        for (FlightRoute.Point point : nearby) {
            FlightRoute.Node p = point.node();
            int r = p.radius() + 10;
            if (Math.abs(x - p.x()) <= r && Math.abs(z - p.z()) <= r) return true;
        }
        return false;
    }

    /** Local u follows the trajectory or points away from the object catching the dust. */
    private abstract static class Scene {
        final int cx, cz, west, north, east, south;
        final double ax, az, start, end, width;

        Scene(int x, int z, int dx, int dz, double start, double end, double width) {
            cx = x;
            cz = z;
            double len = Math.hypot(dx, dz);
            ax = dx / len;
            az = dz / len;
            this.start = start;
            this.end = end;
            this.width = width;
            west = x + (int)Math.floor(Math.min(ax * start, ax * end) - Math.abs(az) * width);
            east = x + (int)Math.ceil(Math.max(ax * start, ax * end) + Math.abs(az) * width);
            north = z + (int)Math.floor(Math.min(az * start, az * end) - Math.abs(ax) * width);
            south = z + (int)Math.ceil(Math.max(az * start, az * end) + Math.abs(ax) * width);
        }

        boolean active(PortTile t) { return true; }

        boolean ground(PortTile t, int col) {
            // Only fully graded bare regolith or a single unmarked pavement block.
            // Even explicit AIR above the deck or an underground lining vetoes the column.
            if (t.low(col) > t.high(col)) return true;
            if (t.low(col) != 0 || t.high(col) != 0) return false;
            PortBlock p = t.at(col, 0);
            return p == TILE || p == STONE || p == ROCK || p == MOON_TILE;
        }

        final void draw(PortTile t, FlightRoute.Point[] nearby) {
            int key = t.pattern(cx, cz);
            int toX = Math.min(east, t.x1), toZ = Math.min(south, t.z1);
            for (int x = Math.max(west, t.x0); x <= toX; x++) {
                for (int z = Math.max(north, t.z0); z <= toZ; z++) {
                    double u = (x - cx) * ax + (z - cz) * az;
                    double v = (z - cz) * ax - (x - cx) * az;
                    if (u < start || u > end || Math.abs(v) > width) continue;
                    int col = PortTile.index(x - t.x0, z - t.z0);
                    if (t.margin(col) != 128 || !ground(t, col) || reserved(x, z, nearby)) continue;
                    paint(t, x, z, u, v, key);
                }
            }
        }

        abstract void paint(PortTile t, int x, int z, double u, double v, int key);
    }

    private static double unit(double d) { return Math.max(0, Math.min(1, d)); }
    private static double sq(double d) { return d * d; }

    // A signed, continuous field in airport coordinates. Long folds break up the lip,
    // shorter ones expose different beds of rock without a per-block confetti texture.
    private static double noise(PortTile t, int x, int z, int shift) {
        int a = x >> shift, b = z >> shift, scale = 1 << shift;
        double u = (x - (a << shift)) / (double)scale;
        double v = (z - (b << shift)) / (double)scale;
        u *= u * (3 - 2 * u);
        v *= v * (3 - 2 * v);
        double n = t.pattern(a, b) * (1 - u) + t.pattern(a + 1, b) * u;
        double s = t.pattern(a, b + 1) * (1 - u) + t.pattern(a + 1, b + 1) * u;
        return (n * (1 - v) + s * v) * 0x1.0p-31;
    }

    private static void relief(PortTile t, int x, int z, int h, PortBlock skin) {
        // A non-null deck cell makes MoonAirport grade this column. Explicit AIR
        // reserves the entire cut against backfill. Hide the road subbase on the scarp.
        t.box(x, Math.min(0, h) - 3, z, x, h - 1, z, RUBBLE);
        t.set(x, h, z, skin);
        if (h < 0) t.box(x, h + 1, z, x, 0, z, AIR);
    }

    private static final class Impact extends Scene {
        final int radius;
        final boolean worn;

        Impact(int x, int z, int radius, int dx, int dz, boolean worn) {
            super(x, z, dx, dz, -2 * radius, 2 * radius, 2 * radius);
            this.radius = radius;
            this.worn = worn;
        }

        @Override void paint(PortTile t, int x, int z, double u, double v, int key) {
            double a = u / radius, b = v / radius;
            double range = a * a + b * b;
            if (range > 3.8) return;
            double skew = (key & 1) == 0 ? .08 : -.08;
            double q = Math.sqrt(sq(a / (worn ? 1.04 : 1.12)) + sq(b + skew * a * a));
            double fold = noise(t, x, z, radius > 22 ? 4 : 3);
            double chip = noise(t, x + 57, z - 39, radius > 15 ? 2 : 1);
            double d = q + Math.min(.86, q) * (.10 * fold + .045 * chip + skew * a * b);
            // Fade the distal lobes before the footprint bound, even at maximum skew.
            d += .6 * Math.max(0, range - 2.9);
            // Slumped uprange saddle, high broken downrange crest and an uneven apron
            // of fallback breccia. Small daughter pits retain only fragments of a rim.
            double saddle = unit(-a * 1.5 - Math.abs(b + .18) * 1.7);
            double lip = (.91 + .26 * a + .47 * fold + .21 * chip) * (1 - .87 * saddle);
            double extent = Math.min(1.59, 1.23 + .13 * a + .19 * fold + .12 * chip + .15 * lip);
            if (d > Math.max(1.04, extent)) return;
            double rise = Math.max(.84, radius * (worn ? .067 : .095)) * Math.max(.04, lip);
            double depth = Math.max(1, radius * (worn ? .224 : .318));
            double h;
            if (d <= 1) {
                double slope = unit((d - (worn ? .24 : .12)) / (worn ? .76 : .88));
                h = (depth + rise) * slope * slope * (2 - slope) - depth;
                // An off-axis fan of wall material has slid partway into the basin.
                double fan = unit(1 - sq((a + .33) * 2.2) - sq((b - .41) * 2.8) + .16 * fold);
                h += depth * (worn ? .23 : .14) * fan;
            } else {
                h = rise * sq(unit(1 - (d - 1) / Math.max(.08, extent - 1)));
            }
            int y = (int)Math.round(h + .23 * chip);
            double rock = .72 * fold + .49 * chip;
            // Dark fused lenses lie off-centre, with a fork extending into the ejecta side.
            double glass = sq((a - .12) * 2.3) + sq((b + .07 + .14 * a) * 3.7) + .57 * rock;
            PortBlock skin;
            if (glass < (worn ? .39 : 1.0))
                skin = glass < .1 ? DARK : chip > .18 ? MUD : GRAY;
            else if (d < .68) skin = rock > .52 ? ROCK : rock < -.54 ? GRAY : RUBBLE;
            else if (d < .93 + .08 * fold) skin = rock > .15 ? STONE : RUBBLE;
            else if (d < 1.1 + .07 * chip && lip > .54)
                skin = rock > .42 ? LIGHT : chip < -.32 ? RUBBLE : ROCK;
            else skin = chip > .31 ? ROCK : fold < -.15 ? RUBBLE : STONE;
            relief(t, x, z, y, skin);
        }
    }

    /** A distal ejecta ray, or the two striations of a low-angle strike. */
    private static final class Trace extends Scene {
        final boolean gouge;

        Trace(int x, int z, int dx, int dz, int root, int spread, boolean gouge) {
            super(x, z, dx, dz, root, Math.hypot(dx, dz), spread);
            this.gouge = gouge;
        }

        @Override void paint(PortTile t, int x, int z, double u, double v, int key) {
            double p = (u - start) / (end - start);
            double grit = noise(t, x - 11, z + 71, 2);
            double field = noise(t, x, z, 3);
            double side = (key & 2) == 0 ? 1 : -1;
            double line = side * v / width + .15 * field + .07 * grit;
            if (gouge) {
                // Measure outwards from the pit. A second score diverges and skips
                // across the older paving. Only the primary furrow cuts the deck.
                double w = .61 * (1 - p) + .09;
                double main = Math.abs(line + .12 * p);
                double split = Math.abs(line - .54 + .18 * p);
                if (p > .91 + .09 * grit || main > w && (split > w * .34 || field < -.29)) return;
                if (main < .21 * w && field + .32 * grit > p - .68)
                    relief(t, x, z, -1, grit > .18 ? MUD : DARK);
                else if (main < .59 * w || split < .19 * w)
                    t.set(x, 0, z, field < -.17 ? RUBBLE : GRAY);
                else if (grit > p - .63)
                    t.set(x, 0, z, grit > .36 ? ROCK : STONE);
            } else {
                // A narrow jet splits off the wider plume. Both lose continuity
                // near their tips. Their bright axes are broken concrete spall.
                double core = Math.abs(line - .14 * p);
                double fork = Math.abs(line + .24 + .33 * p);
                double w = (.49 - .31 * p) * (1 + .58 * grit);
                double dist = Math.min(core, fork * 2.5);
                if (dist > w || p > .87 + .16 * field || field + .33 * grit < p - 1.05) return;
                PortBlock stain = dist < .22 * w ? SMOOTH : dist < .54 * w ? ROCK : RUBBLE;
                if (grit > .5 && field > .14 && p < .64 && dist > .43 * w)
                    relief(t, x, z, 1, grit > .68 ? ROCK : RUBBLE);
                else t.set(x, 0, z, stain);
            }
        }
    }

    /** A bank caught against an obstacle with a short tongue of angular rubble. */
    private static class Bank extends Scene {
        Bank(int x, int z, int dx, int dz, int half) {
            super(x, z, dx, dz, 0, Math.hypot(dx, dz), half);
        }

        @Override boolean ground(PortTile t, int col) {
            // The service trains use smooth concrete between the painted stand edges.
            return super.ground(t, col) || (cz >= 190 && cz <= 212 || cz >= 685 && cz <= 708)
                    && Math.abs(cx) >= 170 && Math.abs(cx) <= 600
                    && t.low(col) == 0 && t.high(col) == 0 && t.at(col, 0) == SMOOTH;
        }

        @Override void paint(PortTile t, int x, int z, double u, double v, int key) {
            double p = u / end;
            double s = (key & 4) == 0 ? v / width : -v / width;
            double fleck = noise(t, x, z, 1);
            double fold = noise(t, x + 27, z - 33, 2);
            double drift = .93 - p * (1.15 + .04 * ((key >>> 8) & 7)) - sq((s + .23 - .39 * p) * 1.44)
                    + .24 * fold + .15 * fleck;
            double lobe = .47 + .08 * ((key >>> 5) & 3) - p * 1.56 - sq((s - .46) * 2.17) + .19 * fold;
            double mass = Math.max(drift, lobe);
            // A split rock partly buried on the flank. Plane cuts give it a
            // different silhouette to the fines lapping against its lower face.
            double a = (p - .31 - .04 * ((key >>> 12) & 3)) * 5.2, b = (s - .3) * 3.5;
            double face = Math.max(Math.max(Math.abs(a), Math.abs(b)), Math.abs(a + b) * .77);
            if ((key & 3) == 0) face *= 1.8;
            double chip = sq((p - .78) * 8) + sq((s - .49) * 6);
            if (mass < -.12 && face > 1 && chip > 1) return;
            t.set(x, 0, z, fold < -.28 ? RUBBLE : fleck > .24 ? ROCK : STONE);
            if (face < .94 || chip < .76 && fleck > -.42) {
                t.set(x, 1, z, face < .72 ? RUBBLE : ROCK);
                if (width >= 4 && face < .63 && a - b < .34) t.set(x, 2, z, fleck > 0 ? STONE : RUBBLE);
            } else if (mass > .28) {
                t.set(x, 1, z, fold > .3 ? STONE : RUBBLE);
                if (width >= 5 && mass > .77) t.set(x, 2, z, fleck > .1 ? ROCK : RUBBLE);
            } else if (mass > .09 && fleck > -.12) {
                t.set(x, 1, z, SLAB);
            }
        }
    }

    private static final class Shutter extends Bank {
        final int wall;

        Shutter(int wall, int z, int out) {
            super(wall + out, z, 6 * out, 0, 4);
            this.wall = wall;
        }

        @Override boolean active(PortTile t) {
            // Same decision as MoonIndustry.depot/patina, including across a chunk
            // boundary. The permanently open centre bay is omitted at registration.
            long k = t.seed + wall * 341873128712L + cz * 132897987541L;
            k = (k ^ (k >>> 27)) * 0x94d049bb133111ebL;
            return ((k ^ (k >>> 31)) & 255) < 52;
        }

        @Override boolean ground(PortTile t, int col) {
            // Only under the known loading canopy, between both white stops.
            if (t.low(col) != 0 || t.high(col) != 9 || t.at(col, 0) != TILE || t.at(col, 9) != WHITE)
                return false;
            for (int y = 1; y <= 7; y++) if (t.at(col, y) != null) return false;
            return true;
        }
    }

    private static void depot(int west, int east, int centre, int half) {
        int first = centre - 24 * ((half - 36) / 24);
        for (int z = first; z <= centre + half - 12; z += 24) {
            if (z == centre) continue;
            add(new Shutter(west, z, -1));
            add(new Shutter(east, z, 1));
        }
    }

    private static void bank(int x, int z, int dx, int dz, int width) {
        add(new Bank(x, z, dx, dz, width));
    }

    private static void ray(int x, int z, int radius, int dx, int dz, int spread) {
        add(new Trace(x, z, dx, dz, radius, spread, false));
    }

    private static void scrape(int x, int z, int radius, int dx, int dz, int spread) {
        add(new Trace(x, z, dx, dz, radius, spread, true));
    }

    private static void impacts() {
        // T1 north: the freshest strike. Two unequal fans of rays diverge across
        // the empty yard. The longest southbound jet ends in a train of pits.
        int x = -319, z = -1112;
        add(new Impact(x, z, 47, 5, 2, false));
        add(new Impact(-289, -1007, 9, 1, 3, false));
        add(new Impact(-284, -982, 5, 1, 4, false));
        add(new Impact(-271, -963, 3, 2, 3, false));
        add(new Impact(-232, -1189, 6, 1, -1, true));
        ray(x, z, 47, 120, -87, 11);
        ray(x, z, 47, 85, -110, 5);
        ray(x, z, 47, 50, -162, 12);
        ray(x, z, 47, 29, -123, 4);
        ray(x, z, 47, -37, -94, 6);
        ray(x, z, 47, -102, 41, 6);
        ray(x, z, 47, -71, 139, 10);
        ray(x, z, 47, -40, 112, 5);
        ray(x, z, 47, 44, 165, 12);
        ray(x, z, 47, 63, 130, 5);
        ray(x, z, 47, 112, 82, 8);
        ray(x, z, 47, 125, 33, 6);
        bank(-355, -1034, -4, 8, 5);
        bank(-249, -1160, 9, -3, 4);
        bank(-322, -1192, -1, -6, 3);

        // The grazes on the other side of the interchange run NW to SE.
        add(new Impact(329, -186, 23, 3, 4, false));
        add(new Impact(375, -121, 7, 2, 3, false));
        add(new Impact(389, -108, 3, 3, 2, false));
        scrape(329, -186, 23, -99, -137, 10);
        ray(329, -186, 23, 65, 92, 8);
        ray(329, -186, 23, 81, 27, 5);
        ray(329, -186, 23, -21, 62, 6);
        bank(358, -144, 6, 5, 4);
        scrape(361, -1122, 0, -89, -36, 6);
        add(new Impact(-365, -270, 9, -3, 1, true));
        scrape(-365, -270, 9, 86, -27, 5);

        // Below the tower's east windows. This field stays between the wing,
        // the end of the pedestrian court and the first remote stand.
        add(new Impact(148, 373, 14, 2, 5, false));
        add(new Impact(160, 406, 4, 1, 3, false));
        scrape(148, 373, 14, -17, -47, 4);
        ray(148, 373, 14, -36, 22, 4);
        ray(148, 373, 14, 17, 50, 5);
        bank(123, 386, -6, 3, 3);

        // Satellite piers: a softened basin and a group of very shallow skips.
        add(new Impact(-128, 927, 30, -2, 3, true));
        add(new Impact(-168, 966, 7, -1, 1, false));
        ray(-128, 927, 30, -63, 58, 6);
        ray(-128, 927, 30, 77, 35, 6);
        bank(-165, 894, -6, -8, 6);
        bank(-171, 882, -3, -3, 3);
        add(new Impact(138, 1420, 8, 3, -1, false));
        add(new Impact(161, 1409, 4, 4, -1, false));
        scrape(138, 1420, 8, -65, 24, 4);
        scrape(-594, 511, 0, -37, 33, 4);

        // Bonded freight north of the inner service road, assembly shop and
        // flame trench. The old basin beyond the blast wall has a younger
        // cluster to its west. Leave both longitudinal towing lanes open.
        add(new Impact(-2021, -293, 15, 3, -2, false));
        add(new Impact(-1989, -316, 4, 3, -2, false));
        ray(-2021, -293, 15, 53, -34, 6);
        ray(-2021, -293, 15, 34, 19, 4);
        scrape(-2021, -293, 15, -41, 22, 5);
        add(new Impact(2188, -1534, 18, -4, 1, true));
        scrape(2188, -1534, 18, 103, -37, 7);
        bank(2160, -1522, -8, 2, 5);
        add(new Impact(2694, 326, 41, -3, 1, true));
        add(new Impact(2622, 352, 12, -3, 2, false));
        add(new Impact(2598, 366, 6, -3, 1, false));
        add(new Impact(2586, 377, 3, -2, 1, false));
        ray(2694, 326, 41, -119, 50, 8);
        ray(2694, 326, 41, -89, -78, 6);
        ray(2694, 326, 41, -31, 112, 8);
        bank(2725, 387, 6, 9, 7);
        bank(2737, 400, 3, 4, 3);
        scrape(2811, -632, 0, -98, -35, 8);
        scrape(2207, 1284, 0, 62, -37, 5);

        // Bare graded regolith at the rescue school and the compass hardstand.
        // No slab extends the plateau into a natural slope.
        add(new Impact(-2124, 2639, 23, 4, 1, true));
        add(new Impact(-2062, 2653, 6, 4, 1, true));
        ray(-2124, 2639, 23, 89, 21, 6);
        bank(-2162, 2623, -8, -2, 5);
        add(new Impact(2403, 2237, 28, 1, -5, false));
        add(new Impact(2420, 2158, 9, 1, -6, true));
        add(new Impact(2411, 2186, 4, 1, -4, false));
        ray(2403, 2237, 28, 22, -105, 8);
        ray(2403, 2237, 28, 47, -55, 6);
        ray(2403, 2237, 28, -41, -77, 5);
        scrape(2403, 2237, 28, -19, 113, 8);
        bank(2380, 2191, -4, -6, 5);
        add(new Impact(-776, 2810, 11, 1, 4, true));
        scrape(-776, 2810, 11, -12, -91, 5);
        add(new Impact(1879, 2621, 13, -3, 1, false));
        ray(1879, 2621, 13, -51, 22, 5);
        ray(1879, 2621, 13, -34, -23, 4);
    }

    private static void passengerCourts() {
        // Outside the atrium bearings, then along the blind faces of both piers.
        bank(-149, -77, -8, 2, 5);
        bank(150, -21, 5, -1, 3);
        scrape(-186, -66, 0, -46, -23, 3);
        bank(-465, -1118, 13, 0, 9);
        bank(-465, -1104, 5, 0, 4);
        bank(-465, -1002, 7, 0, 4);
        bank(465, -1207, -9, 0, 6);
        bank(513, -1307, 0, -8, 4);
        bank(-294, -813, 0, -11, 8);
        bank(-310, -813, 0, -6, 3);
        bank(318, -820, 0, -7, 6);
        bank(-326, -388, 0, 9, 5);
        bank(321, -388, 0, 12, 7);
        bank(333, -388, 0, 4, 3);

        // Off-side of the apron buses, a stripped airframe's loose pipes and
        // parked baggage carts. Keep the nose lines and the passenger side clear.
        bank(-568, -744, 0, -7, 3);
        bank(-587, -754, 0, -6, 4);
        bank(-586, -504, 0, -7, 3);
        bank(-590, -127, 0, -4, 3);
        bank(585, -1112, 0, 5, 3);
        bank(566, -824, 0, 4, 2);
        bank(567, 1, 0, 4, 2);
        bank(-595, 1275, 0, -8, 5);
        bank(571, 1493, 0, 4, 2);
        bank(350, 954, 0, -6, 3);
        bank(337, 1440, 0, 7, 4);
        bank(463, 1580, 0, 11, 7);
        bank(481, 1580, 0, 5, 3);
        bank(-514, 799, 0, -8, 4);
        bank(-279, 1165, 0, -8, 6);

        // Staging pockets, tower wings and the remote convoys. The mounds
        // sit against one wheel or at a trailer end, never across a whole bay.
        bank(616, 133, 0, 5, 4);
        bank(-600, 129, 0, -5, 3);
        bank(-494, 133, 0, 5, 3);
        bank(272, 136, 0, 4, 3);
        bank(-101, 329, -9, 0, 5);
        bank(-101, 319, -5, 0, 3);
        bank(102, 343, 10, 0, 6);
        bank(101, 354, 5, 0, 3);
        bank(241, 200, 5, 0, 4);
        bank(-355, 194, -8, 0, 4);
        bank(597, 209, 5, 0, 3);
        bank(-177, 693, -7, 0, 5);
        bank(237, 702, -8, 0, 5);
        bank(239, 708, 0, 3, 3);
        bank(419, 689, 6, 0, 4);
        bank(593, 704, -9, 0, 5);
    }

    private static void industry() {
        depot(-2140, -2072, -900, 156);
        depot(-2140, -2072, -498, 168);
        depot(-2064, -2024, 174, 84);
        depot(-2140, -2072, 960, 156);
        depot(2700, 2804, -1184, 108);
        depot(2296, 2440, 356, 72);
        depot(2272, 2392, 850, 180);
        depot(2656, 2760, 898, 144);
        depot(2272, 2400, 1400, 84);
        depot(2632, 2744, 1400, 96);

        // Wall returns and shutter stacks outside the actual door apertures.
        bank(-2130, -741, 0, 10, 7);
        bank(-2082, -669, 0, -13, 8);
        bank(-2059, 87, 0, -7, 4);
        bank(-2042, 520, 12, 0, 8);
        bank(-2042, 532, 6, 0, 3);
        bank(-2042, 582, 9, 0, 6);
        bank(-2083, 801, 0, -10, 7);
        bank(-2131, 1119, 0, 9, 5);

        bank(2314, -1549, -13, 0, 8);
        bank(2314, -1538, -6, 0, 3);
        bank(2614, -1391, 8, 0, 6);
        bank(2314, -1095, -8, 0, 6);
        bank(2314, -1064, -12, 0, 8);
        bank(2614, -1001, 10, 0, 6);
        bank(2711, -1295, 0, -8, 5);
        bank(2765, -1552, 3, -9, 5);
        bank(2773, -896, 0, 9, 6);
        bank(2306, -660, -12, 0, 7);
        bank(2510, -605, 9, 0, 6);
        bank(2774, -396, 8, 0, 5);
        bank(2306, -265, -13, 0, 8);
        bank(2774, -173, 9, 0, 5);
        bank(2783, 184, 0, 11, 8);
        bank(2769, 184, 0, 5, 4);
        bank(2307, 431, 0, 11, 7);
        bank(2425, 281, 0, -8, 5);
        bank(2288, 667, 0, -9, 6);
        bank(2380, 1033, 0, 12, 8);
        bank(2749, 751, 0, -8, 6);
        bank(2667, 1045, 0, 8, 4);
        bank(2286, 1487, 0, 10, 7);
        bank(2732, 1301, 0, -12, 8);
    }

    private static void south() {
        // Rescue academy, bus yard, distribution sheds, rail works perimeter,
        // customs and dry dock. Stay outside every siding and the transfer table.
        bank(-2159, 2278, -6, 0, 4);
        bank(-2060, 2237, 0, -9, 5);
        bank(-2099, 2336, -3, 0, 3);
        bank(-799, 2273, -9, 0, 6);
        bank(-799, 2284, -5, 0, 3);
        bank(-700, 2225, 0, -8, 4);
        bank(-434, 2306, -6, 0, 4);
        bank(175, 2326, -9, 0, 6);
        bank(394, 2225, 0, -7, 4);
        bank(799, 2271, 10, 0, 7);
        bank(799, 2283, 4, 0, 3);
        bank(-723, 2761, -13, 0, 8);
        bank(-723, 2775, -5, 0, 4);
        bank(-525, 2870, 10, 0, 5);
        bank(619, 3050, -11, 0, 6);
        bank(793, 3060, 12, 0, 7);
        bank(1945, 2319, -8, 0, 6);
        bank(1956, 2364, 0, 11, 6);
        bank(2227, 2364, 0, 7, 4);
        bank(2239, 2214, 11, 0, 6);

        // Oxygen plant, pressure vessels and the outer corners of the arrays.
        bank(1871, 3010, -10, 0, 6);
        bank(2165, 3061, 13, 0, 8);
        bank(2165, 3074, 6, 0, 4);
        bank(1833, 2745, -10, 1, 5);
        bank(2192, 2732, 7, 2, 4);
        bank(2310, 2692, 0, -7, 5);
        bank(2802, 2888, 0, 7, 5);
        bank(2814, 3148, 0, 8, 6);
        bank(2339, 3148, 0, 6, 4);
    }

    static {
        impacts();
        passengerCourts();
        industry();
        south();
    }
}
