package com.tonywww.slashblade_sendims.worldgen.mega.airport;

import static com.tonywww.slashblade_sendims.worldgen.mega.airport.PortBlock.*;

/** Nose-in stands. Local u runs from the terminal towards the taxiway, v across the ship.
 * The gate is at (0,-11), the nose gear runs on v=0. Both axes may be reflected. */
final class MoonApron {
    private static final int END = 178;
    private static final int GATE = -11;

    private enum Hull {
        REGIONAL(56, 4, 13, 19),
        CLIPPER(82, 6, 17, 39),
        IMPERIAL(108, 7, 20, 54),
        DELTA(78, 4, 21, 28),
        SURVEY(62, 5, 14, 24);

        final int length, radius, door, span;

        Hull(int length, int radius, int door, int span) {
            this.length = length;
            this.radius = radius;
            this.door = door;
            this.span = span; // half span, including tip lights
        }
    }

    private enum Access { CLOSED, BRIDGE, THROUGH }
    private enum Wear { CLEAN, SCARRED, STRIPPED }
    private record Flight(int gate, Hull hull, int nose, PortBlock trim, Wear wear, Access access) {}

    // Indexed once, including the empty positions. A wide stand borrows exactly one pitch on each side.
    private static Flight[] row(int count, Flight... ships) {
        Flight[] slots = new Flight[count];
        for (Flight ship : ships) slots[ship.gate] = ship;
        return slots;
    }

    private static final Flight[] T1 = row(28,
        new Flight(2, Hull.REGIONAL, 38, SKY, Wear.CLEAN, Access.CLOSED),
        new Flight(11, Hull.IMPERIAL, 46, BLUE, Wear.CLEAN, Access.THROUGH),
        new Flight(16, Hull.CLIPPER, 42, CYAN, Wear.STRIPPED, Access.BRIDGE),
        new Flight(24, Hull.DELTA, 48, ICE, Wear.SCARRED, Access.THROUGH));
    private static final Flight[] T2 = row(42,
        new Flight(4, Hull.CLIPPER, 44, SKY, Wear.CLEAN, Access.BRIDGE),
        new Flight(13, Hull.SURVEY, 38, RED, Wear.SCARRED, Access.CLOSED),
        new Flight(21, Hull.CLIPPER, 48, BLUE, Wear.STRIPPED, Access.THROUGH),
        new Flight(30, Hull.DELTA, 41, CYAN, Wear.CLEAN, Access.BRIDGE),
        new Flight(38, Hull.REGIONAL, 39, ICE, Wear.SCARRED, Access.CLOSED));
    private static final Flight[] S1 = row(19,
        new Flight(3, Hull.DELTA, 44, BLUE, Wear.STRIPPED, Access.BRIDGE),
        new Flight(12, Hull.IMPERIAL, 42, CYAN, Wear.SCARRED, Access.THROUGH));
    private static final Flight[] S2 = row(19,
        new Flight(7, Hull.SURVEY, 42, SKY, Wear.CLEAN, Access.THROUGH),
        new Flight(16, Hull.CLIPPER, 45, ICE, Wear.SCARRED, Access.CLOSED));
    private static final Flight[] NW = row(6,
        new Flight(2, Hull.CLIPPER, 43, BLUE, Wear.CLEAN, Access.THROUGH));
    private static final Flight[] NE = row(6,
        new Flight(3, Hull.REGIONAL, 36, CYAN, Wear.STRIPPED, Access.BRIDGE));
    private static final Flight[] SW = row(6);
    private static final Flight[] SE = row(6,
        new Flight(2, Hull.IMPERIAL, 45, ICE, Wear.CLEAN, Access.THROUGH));

    static void build(PortTile t) {
        if (!t.near(-714, -1368, 714, 1650)) return;
        if (t.z0 <= 110) {
            bank(t, -530, -1, -1, -1248, 48, T1);
            bank(t,  530,  1,  1, -1277, 33, T2);
        }
        if (t.z1 < 790) return;
        bank(t, -535, -1, -1, 829, 40, S1);
        bank(t,  535,  1,  1, 829, 40, S2);
        if (t.z0 <= 1094) {
            bank(t, -400,  1, -1, 834, 48, NW);
            bank(t,  400, -1, -1, 834, 48, NE);
        }
        if (t.z1 >= 1286) {
            bank(t, -400,  1,  1, 1310, 48, SW);
            bank(t,  400, -1,  1, 1310, 48, SE);
        }
    }

    private static void bank(PortTile t, int wall, int dx, int dz, int first, int pitch, Flight[] slots) {
        int start = first - dz * GATE;
        int reach = (pitch - 1) / 2;
        if (!t.near(wall + dx, start - reach, wall + dx * END, start + (slots.length - 1) * pitch + reach)) return;
        // Invert the gate spacing, allowing an extra neighbour for the borrowed wing area.
        int left = Math.max(0, -Math.floorDiv(start + reach - t.z0, pitch) - 1);
        int right = Math.min(slots.length - 1, Math.floorDiv(t.z1 + reach - start, pitch) + 1);
        for (int i = left; i <= right; i++) {
            int z = start + i * pitch;
            boolean folded = (i > 0 && wide(slots[i - 1], reach))
                    || (i + 1 < slots.length && wide(slots[i + 1], reach));
            int limit = wide(slots[i], reach) ? reach + pitch : reach;
            if (!t.near(wall + dx, z - limit, wall + dx * (folded ? 29 : END), z + limit)) continue;
            MoonApron bay = new MoonApron(t, wall, dx, dz, z, slots[i]);
            bay.stand(folded, reach, limit);
        }
    }

    private static boolean wide(Flight f, int half) {
        return f != null && f.hull.span + 3 > half;
    }

    private final PortTile t;
    private final int wall, dx, dz, center, u0, u1, v0, v1, pattern;
    private final Flight flight;
    private final PortBlock stripe;

    private MoonApron(PortTile t, int wall, int dx, int dz, int center, Flight flight) {
        this.t = t;
        this.wall = wall;
        this.dx = dx;
        this.dz = dz;
        this.center = center;
        this.flight = flight;
        u0 = dx > 0 ? t.x0 - wall : wall - t.x1;
        u1 = u0 + (t.x1 - t.x0);
        v0 = dz > 0 ? t.z0 - center : center - t.z1;
        v1 = v0 + (t.z1 - t.z0);
        stripe = wall > 0 ? CYAN : BLUE;
        long h = t.seed ^ (wall * 341873128712L) ^ (center * 132897987541L);
        h = (h ^ (h >>> 30)) * 0xbf58476d1ce4e5b9L;
        pattern = (int) (h ^ (h >>> 32)) & Integer.MAX_VALUE;
    }

    private boolean near(int a, int b, int c, int d) {
        return t.near(wall + dx * a, center + dz * b, wall + dx * c, center + dz * d);
    }

    private void box(int a, int y, int b, int c, int h, int d, PortBlock block) {
        t.box(wall + dx * a, y, center + dz * b, wall + dx * c, h, center + dz * d, block);
    }

    private void put(int u, int y, int v, PortBlock block) {
        t.set(wall + dx * u, y, center + dz * v, block);
    }

    private void paint(int a, int b, int c, int d, PortBlock block) {
        t.pad(wall + dx * a, center + dz * b, wall + dx * c, center + dz * d, block);
    }

    private void stand(boolean folded, int half, int limit) {
        if (near(1, -half, 29, half)) serviceLane(half, folded);
        if (!folded && near(21, -limit, END, limit)) markings(limit);
        boolean linked = flight != null && flight.access != Access.CLOSED;
        int cab = linked ? flight.nose + flight.hull.door
                : folded ? 22 : flight != null ? 29 : 24 + (pattern % 6) * 5;
        int swing = linked || folded ? 0 : Math.min((cab - 20) / 2, ((pattern >>> 6) % 7) - 2);
        if (near(1, -16, cab + 3, 2)) bridge(cab, swing, linked);
        if (folded) return;
        if (flight == null) {
            if (near(20, -6, 64, 15)) parkedEquipment();
        } else {
            Hull h = flight.hull;
            int n = flight.nose;
            if (near(n, -h.span, n + h.length + 3, h.span)) aircraft(h, n);
            if (near(n - 16, -5, n + h.length, 24)) turnaround(h, n);
        }
    }

    private void serviceLane(int half, boolean folded) {
        paint(2, -half, 2, half, LIGHT);
        paint(8, -half, 8, half, WHITE);
        for (int v = Math.max(-half, v0); v <= Math.min(half, v1); v++) {
            if (Math.floorMod(center + v * dz, 8) < 4) put(5, 0, v, WHITE);
        }
        for (int v = 2; v <= 6; v += 2) paint(3, v, 7, v, WHITE);
        paint(10, 3, 17, 3, ORANGE);
        paint(17, 3, 17, 9, WHITE);
        paint(9, -15, 16, -15, YELLOW);
        if (folded) {
            for (int k = 0; k < 8; k++) {
                put(21 + k, 0, k - 4, YELLOW);
                put(21 + k, 0, 3 - k, YELLOW);
            }
        }
    }

    // The first seven metres carry the tunnel over a clear service road. The fixed
    // rotunda always has a separate stair, including on the folded and sealed gates.
    private void bridge(int cab, int swing, boolean linked) {
        if (near(1, -14, 7, -8)) {
            box(1, 6, -14, 7, 6, -8, SMOOTH);
            box(1, 6, -11, 7, 6, -11, stripe);
            box(1, 11, -14, 7, 11, -8, WHITE);
            for (int v = -14; v <= -8; v += 6) {
                box(1, 7, v, 7, 10, v, AZURE);
                box(1, 5, v, 7, 5, v, STEEL);
                box(1, 7, v, 1, 10, v, METAL);
                box(5, 7, v, 5, 10, v, LIGHT);
            }
            box(2, 11, -12, 6, 11, -10, FROST);
        }
        if (near(8, -15, 16, 0)) rotunda();
        if (near(17, -15, cab - 4, -5)) {
            int coupling = (cab + 13) / 2;
            for (int u = Math.max(17, u0); u <= Math.min(cab - 4, u1); u++) {
                int centerV = swivel(u, swing);
                int nextV = swivel(u + 1, swing);
                int low = Math.min(centerV, nextV) - 2;
                int high = Math.max(centerV, nextV) + 2;
                boolean joint = u == 17 || Math.abs(u - coupling) <= 1 || u == cab - 4;
                boolean post = joint || (u - 17) % 5 == 0;
                boolean missing = (pattern & 7) == 2 && u > coupling + 1 && u < coupling + 6;
                box(u, 6, low, u, 6, high, joint ? GRATE : LIGHT);
                put(u, 6, centerV, joint ? STEEL : stripe);
                box(u, 11, low, u, 11, high, joint ? STEEL : WHITE);
                if (!post) put(u, 11, centerV, FROST);
                if (u == coupling && linked) put(u, 11, centerV, LAMP);
                for (int s = -1; s <= 1; s += 2) {
                    int v = s < 0 ? low : high;
                    put(u, 5, v, joint ? STEEL : XPIPE);
                    put(u, 7, v, post ? STEEL : LIGHT);
                    if (post || !missing || s > 0)
                        box(u, 8, v, u, 10, v, post ? METAL : u < coupling ? AZURE : GLASS);
                    if (joint) put(u, 12, v, SLAB);
                }
            }
            if (cab >= 46 && near(coupling, -15, coupling, -5)) {
                int c = swivel(coupling, swing);
                box(coupling, 1, c - 2, coupling, 1, c + 2, STEEL);
                box(coupling, 2, c - 1, coupling, 4, c + 1, METAL);
                box(coupling, 5, c - 2, coupling, 5, c + 2, STEEL);
                put(coupling, 2, c - 1, YELLOW);
            }
        }
        int c = GATE + swing;
        if (near(cab - 3, c - 3, cab + 3, linked ? -flight.hull.radius - 1 : c + 5))
            bridgeHead(cab, c, linked);
    }

    private static int swivel(int u, int swing) {
        return GATE + Integer.signum(swing) * Math.min(Math.abs(swing), (u - 17) / 2);
    }

    private void rotunda() {
        box(10, 1, -13, 14, 1, -9, STEEL);
        box(11, 2, -12, 13, 4, -10, METAL);
        box(10, 5, -13, 14, 5, -9, STEEL);
        box(11, 3, -12, 13, 3, -12, stripe);
        for (int u = Math.max(8, u0); u <= Math.min(16, u1); u++) {
            int r = 4 - Math.max(0, Math.abs(12 - u) - 2);
            box(u, 6, GATE - r, u, 6, GATE + r, SMOOTH);
            box(u, 11, GATE - r, u, 11, GATE + r, WHITE);
            box(u, 12, GATE - r + 1, u, 12, GATE + r - 1, SLAB);
            for (int s = -1; s <= 1; s += 2) {
                int edge = GATE + s * r;
                if (s > 0 && Math.abs(u - 12) <= 1) continue;
                if (u == 8) {
                    box(u, 7, GATE + s * 3, u, 10, GATE + s * 3, LIGHT);
                    continue;
                }
                box(u, 7, edge, u, 10, edge, r == 4 ? AZURE : STEEL);
                put(u, 7, edge, stripe);
            }
        }
        box(8, 6, -11, 16, 6, -11, GRATE);
        box(11, 11, -12, 13, 12, -10, FROST);
        if ((pattern & 3) == 0) put(12, 11, -11, LAMP);
        box(10, 6, -6, 14, 6, -6, GRATE);
        for (int k = 0; k < 6; k++) {
            int v = k - 5, y = 6 - k;
            box(11, y, v, 13, y, v, dz > 0 ? UP_N : UP_S);
            for (int u = 10; u <= 14; u += 4) {
                put(u, y, v, STEEL);
                put(u, y + 1, v, k == 0 ? YELLOW : BAR);
                if (k == 2) box(u, 1, v, u, y - 1, v, PIPE);
            }
        }
        for (int u = 10; u <= 14; u += 4) put(u, 7, -6, YELLOW);
    }

    private void bridgeHead(int u, int c, boolean linked) {
        // Steerable twin tyres, paired hydraulic jacks and a short crossbeam.
        for (int v = c - 2; v <= c + 2; v += 4) {
            box(u - 1, 1, v, u + 1, 1, v, BLACK);
            box(u, 2, v, u, 4, v, PIPE);
            put(u, 3, v, YELLOW);
        }
        box(u, 2, c - 1, u, 2, c + 1, ZPIPE);
        box(u - 2, 5, c - 2, u + 2, 5, c + 2, STEEL);
        box(u - 3, 6, c - 3, u + 3, 6, c + 3, METAL);
        box(u - 3, 11, c - 3, u + 3, 11, c + 3, WHITE);
        box(u - 2, 12, c - 2, u + 2, 12, c + 2, SLAB);
        box(u - 1, 12, c - 1, u + 1, 12, c + 1, GRATE);
        box(u - 3, 7, c - 3, u + 3, 10, c - 3, AZURE);
        box(u + 3, 7, c - 2, u + 3, 10, c + 2, TINT);
        box(u + 2, 7, c - 2, u + 2, 7, c, STEEL);
        put(u + 2, 8, c - 2, AQUA);
        for (int s = -1; s <= 1; s += 2) {
            int x = u + 3 * s;
            box(x, 7, c - 3, x, 10, c - 3, LIGHT);
            box(x, 7, c + 3, x, 10, c + 3, LIGHT);
            box(u - 3, 7, c + s * 2, u - 3, 10, c + s * 2, METAL);
        }
        int lip = linked ? -flight.hull.radius - 1 : c + 5;
        for (int v = c + 3; v <= lip; v++) {
            PortBlock fold = (v & 1) == 0 ? STEEL : BLACK;
            box(u - 2, 6, v, u + 2, 6, v, GRATE);
            box(u - 2, 11, v, u + 2, 11, v, fold);
            for (int x = u - 2; x <= u + 2; x += 4) box(x, 7, v, x, 10, v, fold);
        }
        if (!linked) {
            box(u - 1, 7, lip, u + 1, 10, lip, TINT);
            box(u - 1, 7, lip, u + 1, 7, lip, YELLOW);
        } else {
            put(u, 11, c + 1, BLUE_LAMP);
        }
    }

    private void markings(int limit) {
        int width = flight == null ? limit - 1 : Math.min(limit - 1, flight.hull.span + 6);
        int back = flight != null ? Math.max(126, flight.nose + flight.hull.length + 11)
                : 110 + (pattern >>> 10) % 4 * 10;
        int gear = flight != null ? flight.nose + flight.hull.door - 5 : 43 + (pattern >>> 8) % 4 * 4;
        if (near(21, -7, END, 7)) {
            paint(23, -6, 23, 6, RED);
            paint(gear - 6, 0, END, 0, YELLOW);
            for (int k = -1; k <= 1; k++) {
                int u = gear + k * 6;
                int bar = 4 + k;
                paint(u, -bar, u, bar, YELLOW);
                put(u + 1, 0, -bar, BLACK);
                put(u + 1, 0, bar, BLACK);
            }
            for (int u = Math.max(back, u0); u <= Math.min(END, u1); u++) {
                if ((u & 31) == 0) put(u, 0, 0, flight == null ? PALE : AMBER);
            }
        }
        for (int s = -1; s <= 1; s += 2) {
            if (near(23, s * 6, 67, s * width)) {
                // Chamfered equipment restraint line. Include the last riser at each step.
                int run = Math.min(44, width - 6);
                for (int u = Math.max(23, u0); u <= Math.min(23 + run, u1); u++) {
                    int a = 6 + (u - 23) * (width - 6) / run;
                    int b = 6 + Math.min(run, u - 22) * (width - 6) / run;
                    paint(u, s * a, u, s * b, RED);
                }
            }
            if (near(23, s * (width - 3), back, s * width)) {
                int shoulder = 23 + Math.min(44, width - 6);
                paint(shoulder, s * width, back, s * width, RED);
                for (int u = Math.max(shoulder, u0); u <= Math.min(back, u1); u++) {
                    if ((u + (pattern & 7)) % 12 < 4) put(u, 0, s * (width - 1), WHITE);
                    if ((u & 31) == 0) paint(u, s * (width - 3), u, s * (width - 1), ORANGE);
                }
            }
            if (near(back, s * 4, END, s * width)) {
                paint(back, s * 5, back, s * width, RED);
                paint(back + 1, s * 5, back + 1, s * 8, WHITE);
                for (int v = Math.max(9, s > 0 ? v0 : -v1); v <= Math.min(width, s > 0 ? v1 : -v0); v++) {
                    if ((v & 7) < 4) put(back + 1, 0, s * v, WHITE);
                }
            }
        }
        if (near(171, -limit, 174, limit)) {
            for (int v = Math.max(-limit, v0); v <= Math.min(limit, v1); v++) {
                if (Math.abs(v) < 4) continue;
                put(171, 0, v, WHITE);
                if (Math.floorMod(center + v * dz, 6) < 3) put(173, 0, v, LIGHT);
            }
        }
    }

    private void aircraft(Hull h, int n) {
        int r = h.radius;
        if (near(n, -r, n + h.length, r)) {
            fuselage(h, n);
            if (near(n + 3, -r, n + h.length - 8, r)) cabin(h, n);
            if (near(n + h.door - 2, -r, n + h.door + 2, r)) {
                hatch(n + h.door, -r, flight.access != Access.CLOSED);
                hatch(n + h.door, r, flight.access == Access.THROUGH);
            }
            if (hasLoader(h) && near(n + h.door + 4, r, n + h.door + 6, r))
                box(n + h.door + 4, 5, r, n + h.door + 6, 6, r, STEEL);
        }
        if (near(n + h.door - 7, -2, n + h.door - 3, 2))
            bogie(n + h.door - 5, 0, false);
        for (int s = -1; s <= 1; s += 2) {
            int gear = n + h.length * 11 / 20;
            int track = s * (r + 1);
            if (near(gear - 3, track - 2, gear + 3, track + 2)) bogie(gear, track, true);
            if (near(n + h.door + 3, s * (r - 1), n + h.length, s * h.span)) {
                if ((h == Hull.IMPERIAL && flight.trim == BLUE) || (h == Hull.DELTA && flight.trim == CYAN))
                    canard(h, n, s);
                wing(h, n, s);
                powerplants(h, n, s);
            }
        }
        if (near(n + h.length / 2, -h.span, n + h.length + 3, h.span)) empennage(h, n);
        if (h == Hull.SURVEY && near(n + 17, -4, n + 31, 4)) {
            if (flight.wear == Wear.CLEAN) observatory(n + 24);
            else sensorCradle(n + 24);
        }
    }

    private static int radius(Hull h, int i) {
        int tip = h.door - 3;
        int aft = h.length * 3 / 4;
        if (i < tip) {
            double f = (double) i / tip;
            if (h != Hull.DELTA) f *= 2 - f;
            return 1 + (int) Math.round((h.radius - 1) * f);
        }
        if (i > aft)
            return h.radius - (h.radius - 2) * (i - aft) / (h.length - aft);
        return h.radius;
    }

    private static int rise(int w, int d) {
        return Math.max(Math.min(w, 2), (int) Math.round(Math.sqrt(w * w - d * d)));
    }

    private static int cockpit(Hull h) {
        return h == Hull.DELTA ? 14 : h.door / 2;
    }

    // Only sample the columns of the current slice. The next, narrower ring tells
    // us when to turn the skin down a block to close the shoulder of the pressure hull.
    private void fuselage(Hull h, int n) {
        int pit = cockpit(h);
        for (int u = Math.max(n, u0); u <= Math.min(n + h.length, u1); u++) {
            int i = u - n;
            int w = radius(h, i);
            int next = radius(h, i < h.door ? Math.max(0, i - 1) : Math.min(h.length, i + 1));
            int axis = 8 + Math.max(0, i - h.length + 10) / 5;
            boolean visor = i >= pit - 3 && i <= pit + 1;
            boolean rib = (i - h.door) % 5 == 0;
            boolean wreck = flight.wear == Wear.STRIPPED && i > h.door + 7 && i < h.length - 10;
            boolean scar = flight.wear == Wear.SCARRED && Math.abs(i - h.length * 2 / 3) <= 5;
            for (int v = Math.max(-w, v0); v <= Math.min(w, v1); v++) {
                int d = Math.abs(v);
                int arch = rise(w, d);
                int top = axis + arch;
                int bottom = Math.max(3, axis - arch);
                boolean edge = d == w;
                boolean exposed = (wreck || scar && v > 0 && i + d >= h.length * 2 / 3 - 1) && !rib;
                PortBlock shell = wreck ? STEEL : scar ? (rib ? METAL : MUD)
                        : i % 17 == 0 ? LIGHT : WHITE;
                PortBlock tile = (i + d) % 9 == 0 ? SLATE : DARK;
                if (i == 0 || i == h.length) {
                    box(u, bottom, v, u, top, v, i == 0 ? GRAY : STEEL);
                    continue;
                }
                if (edge) {
                    if (!exposed) {
                        box(u, bottom, v, u, top, v, shell);
                        if (w >= 3 && axis == 8) {
                            put(u, 6, v, wreck ? METAL : LIGHT);
                            put(u, 7, v, wreck ? STEEL : flight.trim);
                            if (visor) {
                                box(u, 8, v, u, 10, v, i == pit ? NIGHT : TINT);
                            } else if (i > h.door + 2 && i < h.length * 3 / 4 && !wreck) {
                                boolean window = h == Hull.SURVEY ? i % 4 != 0 : (i - h.door) % 3 != 0;
                                put(u, 9, v, window ? AZURE : METAL);
                                if (window) put(u, 8, v, h == Hull.DELTA ? TINT : AQUA);
                            }
                        }
                    } else {
                        put(u, bottom, v, STEEL);
                        if (v < 0 || i % 4 == 0) put(u, bottom + 1, v, XPIPE);
                    }
                } else {
                    int step = Math.min(rise(w, d + 1), rise(next, d));
                    int inner = axis + step;
                    // Lift the little clerestory one course above the outer stair stringer.
                    if (h == Hull.IMPERIAL && w == 7) {
                        if (d == 4) inner = 14;
                        if (d == 5) top = 14;
                    }
                    int lower = Math.max(bottom, axis - step);
                    box(u, bottom, v, u, lower, v, d >= w - 2 ? GRAY : tile);
                    if (!exposed || d == 0) {
                        PortBlock panel = shell;
                        if (visor && (i < pit - 1 || d >= w - 1))
                            panel = (v == 0 || i == pit - 3) ? NIGHT : AZURE;
                        else if (wreck) panel = d == 0 ? XPIPE : METAL;
                        else if (i > h.length * 2 / 3 && d == w - 2) panel = flight.trim;
                        else if (h == Hull.IMPERIAL && d == 5 && i >= h.door && i < h.length - 28)
                            panel = i % 3 == 0 ? WHITE : AZURE;
                        else if (h == Hull.DELTA && d <= 1 && i > pit + 2 && i < h.door + 14)
                            panel = TINT;
                        box(u, Math.min(inner, top), v, u, top, v, panel);
                    }
                }
                if (w >= 3 && !edge && i <= h.length - 10) {
                    PortBlock floor = d < 2 ? (d == 0 ? flight.trim : LIGHT) : SMOOTH;
                    if (wreck && d > 1) floor = rib ? METAL : GRATE;
                    put(u, 6, v, floor);
                }
            }
        }
    }

    private void hatch(int u, int v, boolean open) {
        box(u - 2, 6, v, u + 2, 6, v, GRATE);
        box(u - 2, 11, v, u + 2, 11, v, METAL);
        for (int x = u - 2; x <= u + 2; x += 4) {
            box(x, 7, v, x, 10, v, STEEL);
            put(x, 8, v, flight.trim);
        }
        if (open) {
            box(u - 1, 7, v, u + 1, 10, v - Integer.signum(v), AIR);
        } else {
            box(u - 1, 7, v, u + 1, 10, v, LIGHT);
            box(u, 8, v, u, 9, v, NIGHT);
        }
    }

    private void cabin(Hull h, int n) {
        int door = h.door, r = h.radius;
        int pit = n + cockpit(h);
        if (near(pit - 2, -2, pit + 3, 2)) {
            box(pit - 1, 7, -2, pit - 1, 7, 2, STEEL);
            for (int v = -1; v <= 1; v += 2) {
                put(pit - 1, 8, v, AQUA);
                put(pit + 1, 7, v, dx > 0 ? UP_E : UP_W);
                put(pit + 2, 7, v, GRAY);
                put(pit + 2, 8, v, NIGHT);
            }
            put(pit, 7, 0, METAL);
        }
        if (near(n + door - 4, -r, n + door + 3, r)) {
            for (int s = -1; s <= 1; s += 2) {
                box(n + door - 3, 7, s * 2, n + door - 3, 10, s * (r - 1), LIGHT);
                put(n + door - 3, 9, s * 2, TINT);
                int cabinet = h == Hull.IMPERIAL && s < 0 ? 5 : 2;
                box(n + door + 3, 7, s * (r - 1), n + door + 3, 8, s * cabinet, METAL);
                put(n + door + 3, 9, s * (r - 1), AQUA);
            }
            box(n + door - 1, 6, 1 - r, n + door + 1, 6, r - 1, SMOOTH);
            box(n + door, 6, 1 - r, n + door, 6, r - 1, flight.trim);
            box(n + door, 11, 1 - r, n + door, 11, r - 1, LIGHT);
            put(n + door, 11, 0, LAMP);
        }

        int aft = h.length * 3 / 4;
        if (near(n + door + 3, -r, n + aft + 1, r)) {
            // Seat backs and survey consoles project one column beyond the row.
            for (int u = Math.max(u0 - 1, n + door + 4); u <= Math.min(u1 + 1, n + aft); u++) {
                int i = u - n;
                boolean open = flight.wear == Wear.STRIPPED && i > door + 7;
                boolean bulkhead = i == aft || (i == door + 17 && h != Hull.REGIONAL);
                boolean row = (i - door) % (h == Hull.SURVEY ? 4 : 3) == 0;
                for (int s = -1; s <= 1; s += 2) {
                    if (h == Hull.IMPERIAL && s < 0 && (i <= door + 10 || i >= aft - 13)) continue;
                    if (open) {
                        if ((i - door) % 5 == 0) box(u, 7, s * (r - 1), u, 10, s * (r - 1), PIPE);
                        if ((i + s) % 7 == 0) put(u, 7, s * (r - 2), SLAB);
                        continue;
                    }
                    if (bulkhead) {
                        box(u, 7, s * 2, u, 10, s * (r - 1), METAL);
                        box(u, 8, s * 2, u, 9, s * 2, FROST);
                    } else {
                        put(u, 10, s * (r - 1), (i % 4 == 0) ? METAL : TOP);
                        if (!row || (flight.wear == Wear.SCARRED && (i + s) % 5 == 0)) continue;
                        if (h == Hull.SURVEY) {
                            box(u, 7, s * 2, u, 7, s * 4, STEEL);
                            put(u, 8, s * 4, AQUA);
                            put(u - 1, 7, s * 2, dx > 0 ? UP_W : UP_E);
                        } else {
                            int last = r == 7 ? 5 : r - 1;
                            for (int d = 2; d <= last; d++) {
                                if (r >= 6 && d == 4) continue;
                                put(u, 7, s * d, dx > 0 ? UP_E : UP_W);
                                put(u + 1, 7, s * d, GRAY);
                                put(u + 1, 8, s * d, d == 2 ? flight.trim : ICE);
                            }
                        }
                    }
                }
                if (!open && h != Hull.IMPERIAL && i % 12 == 0) {
                    box(u, 11, 0, u, 8 + r - 1, 0, LIGHT);
                    put(u, 11, 0, BLUE_LAMP);
                }
            }
        }
        if (h == Hull.IMPERIAL && near(n + door - 2, -6, n + aft, 6)) upperSaloon(n, door, aft);
        if (near(n + aft + 1, -3, n + h.length - 11, 3)) {
            // A narrow rear equipment bay behind the last partition.
            box(n + aft + 1, 7, -2, n + h.length - 12, 7, -2, XPIPE);
            for (int u = Math.max(u0, n + aft + 2); u <= Math.min(u1, n + h.length - 12); u++) {
                if ((u & 3) == 1) box(u, 7, 2, u, 8, 2, METAL);
                if ((u & 3) == 2) put(u, 7, 2, GRATE);
            }
        }
    }

    private void upperSaloon(int n, int door, int aft) {
        // Two stairs share the port side. Leave the entire flight open up to the roof.
        for (int u = Math.max(u0, n + door - 2); u <= Math.min(u1, n + aft); u++) {
            int i = u - n;
            boolean forward = i >= door + 4 && i <= door + 8;
            boolean rear = i >= aft - 11 && i <= aft - 7;
            box(u, 11, -6, u, 11, 6, LIGHT);
            put(u, 11, 0, i % 12 == 0 || i == door ? LAMP : flight.trim);
            if (forward || rear) {
                int y = forward ? 7 + i - door - 4 : 7 + aft - 7 - i;
                if (y < 11) box(u, 11, -4, u, 11, -2, AIR);
                box(u, y - 1, -4, u, y - 1, -2, METAL);
                box(u, y, -4, u, y, -2, (dx > 0) == forward ? UP_E : UP_W);
                put(u, 12, -1, AZURE);
                put(u, 12, -5, STEEL);
            }
            if (i == door - 2 || i == aft) {
                box(u, 12, -4, u, 14, 4, TINT);
                box(u, 12, -1, u, 14, 1, AZURE);
            } else if (i > door + 11 && i < aft - 14) {
                for (int s = -1; s <= 1; s += 2) {
                    if (i % 6 == 0 || i % 6 == 4)
                        box(u, 12, 2 * s, u, 12, 4 * s, (i % 6 == 0) == (dx > 0) ? UP_W : UP_E);
                    if (i % 6 == 2) {
                        put(u, 12, s * 3, METAL);
                        box(u, 13, s * 2, u, 13, s * 4, SLAB);
                    }
                }
            } else if (i % 3 != 0) {
                box(u, 12, 3, u, 12, 4, ICE);
            }
        }
    }

    private void observatory(int u) {
        for (int x = Math.max(u - 7, u0); x <= Math.min(u + 7, u1); x++) {
            int r = Math.min(4, 8 - Math.abs(x - u));
            int y = 14 + r;
            int inset = Math.max(1, r - 1);
            box(x, 12, -r, x, 13, r, METAL);
            for (int s = -1; s <= 1; s += 2) {
                box(x, 14, s * r, x, y - 1, s * r, x % 4 == 0 ? STEEL : TINT);
                put(x, y, s * inset, AZURE);
            }
            box(x, y - 1, -inset, x, y, inset, x == u ? WHITE : AQUA);
            if (Math.abs(x - u) < 4) put(x, y + 1, 0, XPIPE);
        }
        box(u, 19, -2, u, 19, 2, ZPIPE);
        box(u, 20, 0, u, 21, 0, BAR);
        put(u, 22, 0, RED);
    }

    // The other survey vessel has lost its dome. Only the two rails, drive and
    // uneven stands for the radome ribs remain, with the sensor folded flat.
    private void sensorCradle(int u) {
        box(u - 7, 12, -3, u + 7, 13, 3, STEEL);
        for (int v = -3; v <= 3; v += 6) {
            box(u - 6, 14, v, u + 6, 14, v, XPIPE);
            for (int k = -5; k <= 5; k += 5) {
                int top = k == 0 ? 17 : k * v > 0 ? 16 : 15;
                box(u + k, 15, v, u + k, top, v, METAL);
                put(u + k, top, v, k == 0 ? flight.trim : GRATE);
            }
        }
        box(u - 4, 14, -1, u + 3, 14, 1, GRATE);
        box(u - 2, 15, 0, u + 1, 15, 0, TINT);
        box(u + 4, 14, -2, u + 5, 15, 2, LIGHT);
        put(u + 4, 16, 0, PIPE);
    }

    private void bogie(int u, int v, boolean main) {
        int reach = main ? 2 : 1;
        box(u, 2, v, u, main ? 5 : 3, v, PIPE);
        box(u - 1, main ? 5 : 3, v, u + 1, main ? 5 : 3, v, METAL);
        for (int s = -1; s <= 1; s += 2) {
            int z = v + s;
            box(u - reach, 1, z, u + reach, 1, z, BLACK);
            if (main) {
                box(u - 2, 2, z, u + 2, 2, z, DARK);
                put(u - 1, 2, z, METAL);
                put(u + 1, 2, z, METAL);
                put(u + 3, 1, z, YELLOW);
            } else {
                put(u, 2, z, STEEL);
                put(u + 2, 1, z, YELLOW);
            }
        }
        box(u, 2, v - 1, u, 2, v + 1, ZPIPE);
    }

    private static int wingRoot(Hull h) {
        return h.door + (h == Hull.DELTA ? 6 : 9);
    }

    private static int leadingEdge(Hull h, int d) {
        int p = d - h.radius;
        int span = h.span - h.radius;
        return wingRoot(h) + switch (h) {
            case REGIONAL -> 12 * p / span;
            case CLIPPER -> 24 * p / span;
            case IMPERIAL -> 35 * p / span;
            case SURVEY -> 7 * p / span;
            case DELTA -> p <= 8 ? 2 * p : 16 + (p - 8) * 18 / (span - 8);
        };
    }

    private static int trailingEdge(Hull h, int d) {
        int p = d - h.radius;
        int span = h.span - h.radius;
        return switch (h) {
            case REGIONAL -> 41 - p * 3 / span;
            case CLIPPER -> 56 - p * 2 / span;
            case IMPERIAL -> 75 - p * 5 / span;
            case SURVEY -> 47 - p * 10 / span;
            case DELTA -> 70 - p * 4 / span;
        };
    }

    private static int wingHeight(Hull h, int d) {
        return 6 + (d - h.radius) * (h == Hull.DELTA ? 1 : 4) / (h.span - h.radius);
    }

    private void canard(Hull h, int n, int s) {
        int root = n + h.door + 4;
        int reach = h == Hull.IMPERIAL ? 13 : 8;
        if (!near(root, s * h.radius, root + reach + 4, s * (h.radius + reach))) return;
        int start = Math.max(0, (s > 0 ? v0 : -v1) - h.radius);
        int stop = Math.min(reach, (s > 0 ? v1 : -v0) - h.radius);
        for (int k = start; k <= stop; k++) {
            int a = root + k / 2, b = a + (k > reach - 3 ? 2 : 4);
            int v = s * (h.radius + k);
            box(a, 10, v, b, 10, v, k >= reach - 1 ? flight.trim : WHITE);
            put(a, 10, v, STEEL);
            if (k < 3) box(a, 9, v, b, 9, v, METAL);
        }
    }

    private void wing(Hull h, int n, int s) {
        int r = h.radius;
        if (!near(n + wingRoot(h), s * r, n + trailingEdge(h, r), s * h.span)) return;
        boolean torn = flight.wear == Wear.STRIPPED && s > 0;
        int snap = r + (h.span - r) / 2;
        int min = Math.max(r, s > 0 ? v0 : -v1);
        int max = Math.min(h.span, s > 0 ? v1 : -v0);
        for (int d = min; d <= max; d++) {
            int v = s * d;
            if (torn && d > snap) {
                if (d > snap + 4) break;
                // Keep the snapped spars straight even where the leading edge sweeps back.
                int a = n + leadingEdge(h, snap) + 1;
                int b = n + trailingEdge(h, snap) - 3;
                int y = wingHeight(h, snap);
                put(b, y, v, STEEL);
                if (d <= snap + 2) put(a, y, v, STEEL);
                if (d <= snap + 3) put((a + b) / 2, y, v, METAL);
                if (d == snap + 1) {
                    box(a, 2, v, a, y - 1, v, PIPE);
                    box(b, 3, v, b, y - 1, v, BAR);
                }
                continue;
            }
            int front = n + leadingEdge(h, d), back = n + trailingEdge(h, d);
            int y = wingHeight(h, d);
            boolean riser = d > r && wingHeight(h, d - 1) < y;
            int chord = back - front;
            int distance = h.span - d;
            boolean burnt = flight.wear == Wear.SCARRED && s < 0 && distance < 8;
            for (int u = Math.max(u0, front); u <= Math.min(u1, back); u++) {
                int a = u - front, b = back - u;
                boolean spar = a == 1 || a == chord / 3 || b == 3;
                if (burnt && distance < 3 && b < 3 - distance) continue;
                PortBlock skin;
                if (torn && d >= snap - 2) skin = spar ? STEEL : RUST;
                else if (burnt) skin = a < 2 ? BLACK : (u + d) % 3 == 0 ? MUD : GRAY;
                else if (a == 0 || b == 0) skin = h == Hull.DELTA ? DARK : STEEL;
                else if (distance < 4 || distance == 6) skin = flight.trim;
                else if (a == 1) skin = LIGHT;
                else if (b <= 2 || d % 9 == 0 && b <= 5) skin = METAL;
                else if (a == chord / 3 && d < r + 9) skin = flight.trim;
                else if (a == chord / 2 && h == Hull.DELTA) skin = GRAY;
                else skin = WHITE;
                put(u, y, v, skin);
                if (riser || chord >= 9 && a > 0 && b > 1 && d < h.span - 4)
                    put(u, y - 1, v, spar ? STEEL : h == Hull.DELTA ? SLATE : LIGHT);
                if (a > 2 && b > 4 && d <= r + 3 && !torn) put(u, y + 1, v, LIGHT);
                if (!torn && !burnt && distance < 2 && h != Hull.DELTA && b > 0) {
                    int height = distance == 0 ? 4 : 1;
                    box(u, y + 1, v, u, y + height, v, a == 0 ? WHITE : flight.trim);
                    if (a == 1 && distance == 0) put(u, y + height, v, s < 0 ? RED : GREEN);
                }
            }
        }
    }

    private static int boom(Hull h) {
        return h == Hull.SURVEY ? 12 : 10;
    }

    private void powerplants(Hull h, int n, int s) {
        boolean stripped = flight.wear == Wear.STRIPPED && s > 0;
        if (h == Hull.SURVEY || h == Hull.DELTA) {
            int v = s * boom(h);
            int a = n + (h == Hull.SURVEY ? 18 : 35);
            int b = n + h.length - 2;
            if (!near(a, v - 3, b, v + 3)) return;
            if (stripped) {
                box(a + 5, 7, v - 1, b, 7, v + 1, STEEL);
                box(a + 8, 8, v, b, 8, v, XPIPE);
                for (int u = Math.max(a + 7, u0); u <= Math.min(b, u1); u++) {
                    if (u % 4 == 0) box(u, 8, v - 1, u, 9, v + 1, GRATE);
                }
            } else {
                nacelle(a, b, v, 9, 3, h == Hull.SURVEY);
            }
        } else {
            int track = h == Hull.IMPERIAL ? 18 : h == Hull.CLIPPER ? 15 : 11;
            if (!stripped) {
                pod(h, n, s, track, h == Hull.REGIONAL ? 2 : 3);
            } else {
                int u = n + leadingEdge(h, track);
                int v = s * track;
                if (near(u - 4, v - 2, u + 9, v + 2)) {
                    box(u - 3, 5, v, u + 6, 6, v, STEEL);
                    box(u + 1, 6, v - 1, u + 5, 7, v + 1, METAL);
                    box(u - 2, 3, v, u - 2, 4, v, PIPE);
                    box(u - 4, 1, v - 2, u + 9, 1, v + 2, GRATE);
                    box(u - 4, 2, v, u + 9, 2, v, XPIPE);
                    for (int x = u; x <= u + 8; x += 4)
                        box(x, 2, v - 2, x, 2, v + 2, STEEL);
                }
            }
            if (h == Hull.IMPERIAL) pod(h, n, s, 34, 2);
        }
    }

    private void pod(Hull h, int n, int s, int track, int r) {
        int edge = n + leadingEdge(h, track);
        int v = s * track;
        int y = r + 2;
        int a = edge - 2 * r - 2, b = edge + 3 * r;
        if (!near(a, v - r, b, v + r)) return;
        box(edge, y + 1, v - 1, edge + 4, wingHeight(h, track), v + 1, METAL);
        nacelle(a, b, v, y, r, false);
    }

    // Recessed black throat, radial stators, stepped cowling and ribbed exhaust.
    private void nacelle(int a, int b, int v, int y, int r, boolean longBoom) {
        for (int u = Math.max(u0, a); u <= Math.min(u1, b); u++) {
            int head = u - a, tail = b - u;
            int radius = tail < 3 || longBoom && head > 13 && tail > 10 ? r - 1 : r;
            for (int z = Math.max(v0, v - radius); z <= Math.min(v1, v + radius); z++) {
                int d = Math.abs(z - v);
                int rise = (int) Math.sqrt(radius * radius + radius - d * d);
                for (int k = -rise; k <= rise; k++) {
                    int rr = k * k + d * d;
                    boolean rim = rr > (radius - 1) * (radius - 1);
                    PortBlock baffle;
                    if (head == 0 || tail == 0) {
                        if (!rim) continue;
                        baffle = head == 0 ? METAL : STEEL;
                    } else if (head == 1 || tail == 1) {
                        baffle = rim ? GRAY : rr == 0 ? (head == 1 ? LIGHT : AQUA)
                                : (k == 0 || d == 0) && head == 1 ? STEEL : BLACK;
                    } else if (!rim) {
                        if (head != 2 && tail != 2 && rr != 0) continue;
                        baffle = STEEL;
                    } else if (tail < 6) baffle = tail % 2 == 0 ? STEEL : GRATE;
                    else if (head == 3 || tail == 7) baffle = flight.trim;
                    else if (k < 0) baffle = GRAY;
                    else baffle = head % 9 == 0 ? METAL : WHITE;
                    put(u, y + k, z, baffle);
                }
            }
        }
    }

    private void empennage(Hull h, int n) {
        int end = n + h.length;
        boolean twin = h == Hull.DELTA || h == Hull.SURVEY;
        int breadth = twin ? boom(h) + 3 : h.span / 2;
        if (!near(end - 27, -breadth, end + 3, breadth)) return;
        if (near(end - 1, -2, end + 3, 2)) {
            box(end, 9, -1, end + 2, 11, 1, BLACK);
            put(end + 2, 10, 0, flight.wear == Wear.CLEAN ? AQUA : GRATE);
            for (int s = -1; s <= 1; s += 2) {
                box(end, 10 + 2 * s, -1, end + 3, 10 + 2 * s, 1, STEEL);
                box(end, 9, 2 * s, end + 3, 11, 2 * s, STEEL);
            }
        }
        for (int s = -1; s <= 1; s += 2) {
            if (h != Hull.DELTA && near(end - 20, 0, end, s * breadth)) {
                for (int d = Math.max(2, s > 0 ? v0 : -v1); d <= Math.min(breadth, s > 0 ? v1 : -v0); d++) {
                    if (flight.wear == Wear.STRIPPED && s > 0 && d > 5) continue;
                    int front = twin ? end - 10 : end - 18 + 12 * d / breadth;
                    int back = twin ? end - 5 : end - 5 + 4 * d / breadth;
                    int y = twin ? 11 : 10 + d * 2 / breadth;
                    int bed = twin ? y : 10 + (d - 1) * 2 / breadth;
                    box(front, bed, d * s, back, y, d * s, d >= breadth - 2 ? flight.trim : LIGHT);
                    put(front, y, d * s, STEEL);
                    put(back, y, d * s, GRAY);
                }
            }
            if (twin) {
                int v = s * boom(h);
                int base = flight.wear == Wear.STRIPPED && s > 0 ? 8 : 10;
                fin(end - 3, v, base, h == Hull.DELTA ? 12 : 10, 15);
            }
        }
        if (!twin) {
            int height = h == Hull.IMPERIAL ? 20 : h == Hull.CLIPPER ? 16 : 12;
            fin(end - 2, 0, 11, height, height + 5);
        }
    }

    private void fin(int end, int v, int base, int height, int chord) {
        if (!near(end - chord, v - 1, end, v + 1)) return;
        boolean broken = flight.wear == Wear.STRIPPED;
        for (int k = 0; k <= height; k++) {
            int front = end - chord + k * (chord - 4) / height;
            int back = end - (height - k) / 4;
            int y = base + k;
            int thick = k < 4 ? 1 : 0;
            if (broken && k > height / 2) break;
            box(front, y, v - thick, back, y, v + thick, flight.trim);
            box(front, y, v - thick, front, y, v + thick, WHITE);
            put(back, y, v, STEEL);
            if (broken && k == height / 2) {
                for (int u = front; u <= back; u += 3) put(u, y + 1, v, METAL);
            } else if (k >= 4 && k < height - 1) {
                // A tapering white crescent cut into the rudder livery.
                int d = Math.abs(k - (height + 3) / 2);
                if (d <= height / 4) {
                    int edge = back - 5 + d * d / (height / 4);
                    box(edge, y, v, edge + (d == 0 ? 2 : 1), y, v, WHITE);
                }
            }
        }
        if (!broken) put(end, base + height, v, RED);
    }

    private boolean hasLoader(Hull h) {
        return h != Hull.SURVEY && flight.wear != Wear.STRIPPED && flight.access != Access.CLOSED;
    }

    private void turnaround(Hull h, int n) {
        int r = h.radius, door = n + h.door;
        boolean derelict = flight.wear == Wear.STRIPPED;
        if (!derelict) tug(n - 14, 0, door - 5);
        if (flight.access == Access.THROUGH)
            mobileStairs(door, r + 1);
        if (flight.access == Access.CLOSED || h == Hull.IMPERIAL)
            shuttle(n - 15, 10, flight.wear != Wear.CLEAN);

        if (hasLoader(h)) {
            if (near(door + 4, r + 1, door + 6, r + 1)) {
                box(door + 4, 6, r + 1, door + 6, 6, r + 1, METAL);
            }
            loader(door + 5, r + 1);
            carts(door - 12, r + 14, h == Hull.IMPERIAL ? 3 : 2);
        } else if (derelict) {
            if (near(n + 3, 6, n + 15, 15)) {
                box(n + 4, 1, 7, n + 8, 1, 8, LIGHT);
                box(n + 7, 2, 8, n + 8, 2, 8, METAL);
                box(n + 11, 1, 12, n + 14, 1, 12, XPIPE);
                put(n + 9, 1, 10, GRATE);
                put(n + 3, 1, 15, SLAB);
            }
        }
        if ((h == Hull.CLIPPER || h == Hull.REGIONAL || h == Hull.IMPERIAL)
                && flight.wear != Wear.CLEAN) lift(n + h.length - 10, r + 4);
    }

    private void parkedEquipment() {
        // Most vacant stands have no vehicles. Stage small groups off the guide line.
        switch ((pattern >>> 14) % 19) {
            case 0 -> tug(27, 9, 0);
            case 1 -> {
                tug(24, 10, 0);
                carts(35, 10, 3);
            }
            case 2 -> {
                shuttle(23, 11, true);
                mobileStairs(43, 4);
            }
            case 3 -> shuttle(27, 8, false);
            case 4 -> lift(31, 9);
            case 5 -> {
                loader(33, 5);
                carts(38, 11, 2);
            }
            case 6 -> mobileStairs(27, 4);
            case 7 -> {
                lift(48, 9);
                tug(25, 6, 0);
            }
            default -> { return; }
        }
        paint(21, 4, 21, 14, LIGHT);
        paint(21, 14, 56, 14, LIGHT);
        paint(56, 4, 56, 14, LIGHT);
        put(22, 1, 4, ORANGE);
        put(22, 1, 14, ORANGE);
    }

    private void axle(int u, int v, int width) {
        box(u, 1, v - width, u, 1, v + width, BLACK);
        put(u, 1, v, STEEL);
    }

    private void tug(int u, int v, int tow) {
        if (!near(u, v - 2, Math.max(u + 9, tow), v + 2)) return;
        if (tow > 0) {
            box(u + 9, 1, v, tow, 1, v, XPIPE);
            put(u + 10, 1, v, YELLOW);
            put(tow, 1, v, METAL);
        }
        if (!near(u, v - 2, u + 9, v + 2)) return;
        box(u, 1, v - 1, u + 8, 1, v + 1, STEEL);
        box(u, 2, v - 2, u + 8, 2, v + 2, ORANGE);
        axle(u + 1, v, 2);
        axle(u + 6, v, 2);
        axle(u + 7, v, 2);
        box(u + 1, 3, v - 1, u + 3, 3, v + 1, TINT);
        box(u + 1, 4, v - 1, u + 3, 4, v + 1, SLAB);
        box(u + 5, 3, v - 1, u + 7, 3, v + 1, GRATE);
        for (int s = -1; s <= 1; s += 2) {
            put(u, 2, v + s, FROST);
            put(u + 8, 2, v + s, RED);
            put(u + 3, 3, v + s, WHITE);
        }
        put(u + 3, 4, v, GOLD);
        put(u + 9, 1, v, STEEL);
    }

    private void shuttle(int u, int v, boolean worn) {
        if (!near(u, v - 2, u + 13, v + 2)) return;
        box(u, 1, v - 2, u + 13, 1, v + 2, WHITE);
        axle(u + 2, v, 2);
        axle(u + 10, v, 2);
        axle(u + 11, v, 2);
        box(u, 2, v - 2, u, 3, v + 2, NIGHT);
        box(u + 13, 2, v - 2, u + 13, 3, v + 2, LIGHT);
        box(u + 13, 3, v - 1, u + 13, 3, v + 1, GRATE);
        box(u, 4, v - 2, u + 13, 4, v + 2, SLAB);
        box(u + 3, 4, v - 1, u + 5, 4, v + 1, METAL);
        box(u + 9, 4, v - 1, u + 11, 4, v + 1, GRATE);
        put(u + 1, 2, v + 1, STEEL);
        for (int s = -1; s <= 1; s += 2) {
            int side = v + s * 2;
            put(u, 1, v + s, FROST);
            put(u + 13, 1, v + s, RED);
            for (int x = Math.max(u0, u + 1); x <= Math.min(u1, u + 12); x++) {
                int a = x - u;
                if (s < 0 && (a == 3 || a == 4 || a == 9 || a == 10)) {
                    put(x, 1, side, YELLOW);
                    continue;
                }
                put(x, 2, side, worn && a > 9 ? GRAY : stripe);
                if (!worn || s > 0 || a != 7)
                    put(x, 3, side, a % 4 == 1 ? LIGHT : AZURE);
                if (a > 4 && a < 9) put(x, 2, v + s, s * dz > 0 ? UP_S : UP_N);
            }
        }
    }

    private void mobileStairs(int u, int v) {
        if (!near(u - 2, v, u + 2, v + 10)) return;
        box(u - 2, 6, v, u + 2, 6, v + 2, GRATE);
        box(u - 1, 1, v + 1, u + 1, 1, v + 6, STEEL);
        box(u - 2, 1, v + 8, u - 2, 1, v + 10, ZPIPE);
        for (int x = u - 2; x <= u + 2; x += 4) {
            box(x, 1, v + 1, x, 1, v + 2, BLACK);
            put(x, 1, v + 7, BLACK);
            box(x, 2, v + 2, x, 5, v + 2, PIPE);
            box(x, 7, v, x, 7, v + 2, ORANGE);
            put(x, 8, v, BAR);
        }
        for (int i = 0; i < 6; i++) {
            int y = 6 - i, z = v + 3 + i;
            box(u - 1, y, z, u + 1, y, z, dz > 0 ? UP_N : UP_S);
            for (int x = u - 2; x <= u + 2; x += 4) {
                put(x, y, z, LIGHT);
                put(x, y + 1, z, i % 3 == 0 ? ORANGE : BAR);
            }
        }
    }

    private void lift(int u, int v) {
        if (!near(u - 4, v - 2, u + 4, v + 2)) return;
        box(u - 4, 1, v - 1, u + 4, 1, v + 1, STEEL);
        axle(u - 3, v, 2);
        axle(u + 3, v, 2);
        box(u - 4, 2, v - 2, u + 4, 2, v + 2, ORANGE);
        box(u - 4, 3, v - 1, u - 3, 3, v + 1, TINT);
        box(u - 4, 4, v - 1, u - 3, 4, v + 1, SLAB);
        for (int z = v - 1; z <= v + 1; z += 2) {
            for (int k = 0; k <= 4; k++) {
                box(u - 2 + k, 3 + k, z, u - 2 + k, 4 + k, z, METAL);
                box(u + 2 - k, 3 + k, z, u + 2 - k, 4 + k, z, STEEL);
            }
        }
        box(u - 3, 8, v - 2, u + 3, 8, v + 2, GRATE);
        for (int x = u - 3; x <= u + 3; x += 6) box(x, 9, v - 2, x, 9, v + 2, YELLOW);
        box(u - 2, 9, v + 2, u + 2, 9, v + 2, BAR);
    }

    private void loader(int u, int v) {
        if (!near(u - 2, v, u + 2, v + 10)) return;
        box(u - 1, 1, v + 3, u + 1, 1, v + 9, METAL);
        for (int s = -1; s <= 1; s += 2) {
            put(u + s * 2, 1, v + 4, BLACK);
            put(u + s * 2, 1, v + 8, BLACK);
            box(u + s, 1, v + 2, u + s, 3, v + 2, PIPE);
        }
        for (int i = 0; i < 10; i++) {
            int y = 5 - i / 2;
            if ((i & 1) != 0 && y > 1) put(u, y - 1, v + i, STEEL);
            put(u, y, v + i, (i & 1) == 0 ? BLACK : GRATE);
            put(u - 1, y, v + i, ORANGE);
            put(u + 1, y, v + i, LIGHT);
        }
        put(u, 1, v + 10, ZPIPE);
        put(u - 2, 2, v + 8, YELLOW);
        put(u - 2, 3, v + 8, TINT);
    }

    private void carts(int u, int v, int count) {
        if (!near(u, v - 1, u + 6 * count - 1, v + 1)) return;
        for (int i = 0; i < count; i++) {
            int a = u + i * 6;
            if (!near(a, v - 1, a + 5, v + 1)) continue;
            box(a, 1, v, a + 5, 1, v, XPIPE);
            axle(a + 1, v, 1);
            axle(a + 4, v, 1);
            box(a + 1, 2, v - 1, a + 4, 2, v + 1, i % 2 == 0 ? LIGHT : GRATE);
            put(a + 1, 2, v, YELLOW);
            if ((pattern >>> (i + 2) & 1) == 0) {
                box(a + 2, 3, v - 1, a + 3, 3, v + 1, METAL);
                box(a + 2, 4, v, a + 3, 4, v, SLAB);
            } else {
                box(a + 1, 3, v - 1, a + 1, 3, v + 1, BAR);
            }
        }
    }
}
