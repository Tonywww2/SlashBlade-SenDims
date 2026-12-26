package com.tonywww.slashblade_sendims.worldgen.mega.airport;

import com.tonywww.slashblade_sendims.worldgen.mega.airport.FlightRoute.Kind;

final class StoresWorks {
    private static final int ROLLERS = 0, GARAGE = 1, FREIGHT = 2, HIGH_BAY = 3;

    private StoresWorks() {}

    static void add(PortStores.Listing out) {
        depot(out, -2140, -2072, -900, 156, FREIGHT);
        depot(out, -2140, -2072, -498, 168, HIGH_BAY);
        yard(out, -2164, -304, 6, 3, false);
        yard(out, -2164, -190, 5, 12, true);
        yard(out, -2078, -168, 5, 8, true);
        yard(out, -2164, 94, 5, 9, false);
        depot(out, -2064, -2024, 174, 84, GARAGE);
        workshop(out, -2168, 466, 120, 72, false);
        workshop(out, -2168, 638, 120, 72, true);
        depot(out, -2140, -2072, 960, 156, FREIGHT);

        airframe(out, 2320, -1444, 288, 120, -1);
        airframe(out, 2320, -1200, 288, 120, 1);
        airframe(out, 2320, -956, 288, 120, 1);
        tankFarm(out, 2794, -1468);
        depot(out, 2700, 2804, -1184, 108, ROLLERS);
        yard(out, 2850, -1258, 5, 6, false);
        firingCell(out, 2780, -934);

        airframe(out, 2312, -576, 192, 96, -1);
        workshop(out, 2312, -344, 192, 96, true);
        workshop(out, 2592, -472, 176, 88, false);
        workshop(out, 2592, -248, 176, 88, true);
        testStand(out, 2392, 64);
        firingCell(out, 2696, 146);
        depot(out, 2296, 2440, 356, 72, GARAGE);

        depot(out, 2272, 2392, 850, 180, FREIGHT);
        depot(out, 2656, 2760, 898, 144, HIGH_BAY);
        yard(out, 2452, 696, 5, 10, true);
        yard(out, 2560, 842, 5, 11, true);
        yard(out, 2452, 938, 5, 7, false);
        depot(out, 2272, 2400, 1400, 84, GARAGE);
        depot(out, 2632, 2744, 1400, 96, ROLLERS);
        tankFarm(out, 2520, 1412);
    }

    private static void depot(PortStores.Listing out, int a, int end, int c, int half, int type) {
        int mid = (a + end) / 2, width = end - a, n = c - half;
        Kind stock = type == GARAGE ? Kind.MAINTENANCE : Kind.CARGO;
        out.cache(a + 5, 6, n + 4, stock, 1);
        out.cache(mid - (width < 60 ? 7 : 14), 12, n + 9, Kind.SECURITY, type == HIGH_BAY ? 3 : 2);
        if (width >= 60) out.cache(a + (width < 100 ? 46 : 32), 0, n + 13, stock, 1);
        if (width >= 100) {
            int lastDesk = a + 6 + 14 * ((width - 18) / 14);
            out.cache(lastDesk - 1, 6, n + 5, Kind.MAINTENANCE, 2);
        }

        // The canopy posts and the internal rows lie halfway between loading doors.
        int first = c - 24 * ((half - 36) / 24) + 12;
        for (int row = 0, z = first; z <= c + half - 9; row++, z += 24) {
            int side = (row % 2 == 0 ? -1 : 1) * (c < 0 ? 1 : -1);
            if (row % 2 == 0) {
                out.cache(row % 4 == 0 ? a - 2 : end + 2, 0, z, stock, 1);
            }
            for (int d = -1; d <= 1; d += 2) {
                if (width < 100 && d != side) continue;
                int edge = row % 4 < 2 ? -d : d;
                int start = d < 0 ? a + 9 : mid + 10;
                if (width < 60) {
                    out.cache(mid + 14 * d, 0, z + 5 * edge, Kind.MAINTENANCE, row % 3 == 1 ? 2 : 1);
                } else if (type == GARAGE) {
                    if (d == side) out.cache(mid + 18 * d, 0, z - 3, Kind.MAINTENANCE, 1);
                    else out.cache(mid + (width / 2 - 12) * d, 0, z + 6, Kind.MAINTENANCE, 2);
                } else if (type == ROLLERS || (z - c + 12) % 72 == 0) {
                    int post = start + 4 + (width >= 100 && d == side ? 14 : 0);
                    out.cache(post, 0, z + 5 * edge, Kind.MAINTENANCE, edge > 0 ? 2 : 1);
                } else {
                    int rack = start + (width >= 100 ? 12 * ((row + 1 + d) % 3) : 0);
                    out.cache(rack + (edge < 0 ? 2 : 7), 0, z + 7 * edge, Kind.CARGO,
                            type == HIGH_BAY || row % 3 == 0 ? 2 : 1);
                }
            }
        }
    }

    private static void yard(PortStores.Listing out, int x, int n, int columns, int rows, boolean crane) {
        for (int row = 0; row < rows; row++) {
            if (row == rows / 2) continue;
            int bay = x + 12 * ((row * (columns - 2) + 2) % columns);
            int z = n + 18 * row;
            out.cache(bay + (row % 2 == 0 ? 4 : -1), 0, z + (row % 3 == 0 ? 3 : 9),
                    Kind.CARGO, row % 4 == 2 ? 2 : 1);
        }
        if (crane) {
            int z = n + 18 * (rows / 2) + 6;
            out.cache(x - 3, 0, z - 7, Kind.MAINTENANCE, 2);
            out.cache(x + 12 * (columns - 1) + 7, 0, z + 7, Kind.SECURITY, 2);
        }
    }

    private static void serviceDeck(PortStores.Listing out, int a, int end, int n) {
        int mid = (a + end) / 2;
        for (int x = a + 8; x <= end - 8; x += 80) {
            out.cache(x + 1, 0, n + 19, Kind.MAINTENANCE, 1);
        }
        for (int x = a + 40; x <= end - 24; x += 72) {
            out.cache(x - 1, 6, n + 9, Kind.MAINTENANCE, x < mid ? 1 : 2);
        }
        out.cache(mid - 11, 12, n + 14, Kind.SECURITY, 2);
        if (end - a > 200) out.cache(mid + 13, 12, n + 14, Kind.SCIENCE, 2);
    }

    private static void airframe(PortStores.Listing out, int a, int c, int length, int r, int side) {
        int end = a + length, n = c - r, nose = a + length / 2 - 76;
        serviceDeck(out, a, end, n);
        out.cache(a + 19, 0, c + 25, Kind.MAINTENANCE, 1);
        out.cache(a + 47, 0, c - 41, Kind.CARGO, 1);

        int hatch = nose + 44;
        out.cache(hatch - 6 * side, 0, n + 32, Kind.MAINTENANCE, 1);
        out.cache(hatch + 3 * side, 12, n + 50, Kind.MAINTENANCE, 2);
        out.cache(hatch + 6 * side, 0, n + 68, Kind.CARGO, 2);

        out.cache(nose + 17, 12, c + 6 * side, Kind.SCIENCE, 2);
        out.cache(nose + 59, 12, c - 8 * side, Kind.MAINTENANCE, 2);
        out.cache(nose + 83, 12, c + 8 * side, Kind.CARGO, 2);
        out.cache(nose + 107, 12, c - 8 * side, Kind.SCIENCE, length > 200 ? 3 : 2);
        for (int u = 24, d = side; u <= 120; u += 32, d = -d) {
            out.cache(nose + u + 3 * d, 0, c + 12 * d, Kind.MAINTENANCE, u == 120 ? 2 : 1);
        }
        out.cache(nose + 82, 0, c + 68, Kind.POWER, 2);
        if (length > 200) bellRacks(out, end - 44, c + 34);
        else bellRacks(out, a + 48, c + 40);
        for (int x = a + 48; x < end; x += 96) {
            out.cache(x, 0, c + r - 3, Kind.CARGO, 1);
        }
    }

    private static void bellRacks(PortStores.Listing out, int x, int z) {
        out.cache(x + 16, 0, z - 8, Kind.POWER, 2);
        out.cache(x + 8, 0, z + 30, Kind.MAINTENANCE, 1);
    }

    private static void workshop(PortStores.Listing out, int a, int c, int length, int r, boolean propulsion) {
        int end = a + length, mid = a + length / 2;
        serviceDeck(out, a, end, c - r);
        if (propulsion) {
            bellRacks(out, a + 22, c - 26);
            bellRacks(out, mid + 8, c + 14);
            out.cache(a + 18, 0, c + 36, Kind.POWER, 2);
            out.cache(end - 18, 0, c - 24, Kind.CARGO, 1);
            out.cache(mid + 34, 0, c + 19, Kind.SCIENCE, length > 120 ? 3 : 2);
        } else {
            for (int x = a + 18, d = -1; x <= end - 22; x += 26, d = -d) {
                out.cache(x + 4 * d, 0, c + (d < 0 ? -20 : 34), Kind.MAINTENANCE, d < 0 ? 1 : 2);
            }
            out.cache(a + 20, 0, c - 10, Kind.CARGO, 1);
            out.cache(mid + 6, 0, c + 6, Kind.MAINTENANCE, 2);
        }
        for (int x = a + 18, d = 1; x <= end - 24; x += 28, d = -d) {
            out.cache(x + (d > 0 ? 11 : -1), 0, c + r - (d > 0 ? 9 : 13), Kind.MAINTENANCE, d > 0 ? 1 : 2);
        }
    }

    private static void testStand(PortStores.Listing out, int x, int c) {
        for (int d = -1; d <= 1; d += 2) {
            out.cache(x + 57 * d, 0, c - 54, Kind.POWER, 1);
            out.cache(x + 43 * d, 0, c + 54, Kind.MAINTENANCE, 2);
            out.cache(x + 6 * d, 0, c + 43 * d, Kind.SCIENCE, 2);
            out.cache(x + 18 * d, 0, c - 3 * d, Kind.POWER, 2);
        }
        int front = c + 108;
        out.cache(x + 40, 0, front + 3, Kind.SECURITY, 1);
        out.cache(x + 77, 0, front + 2, Kind.SECURITY, 2);
        out.cache(x + 48, 0, front + 9, Kind.MAINTENANCE, 1);
        out.cache(x + 43, 8, front + 14, Kind.SCIENCE, 2);
        out.cache(x + 68, 8, front + 14, Kind.SCIENCE, 3);
    }

    private static void firingCell(PortStores.Listing out, int x, int c) {
        out.cache(x - 86, 2, c - 39, Kind.SECURITY, 2);
        out.cache(x - 63, 2, c - 39, Kind.SCIENCE, 3);
        out.cache(x - 69, 0, c - 16, Kind.POWER, 1);
        out.cache(x - 48, 0, c + 16, Kind.POWER, 2);
        out.cache(x - 73, 0, c + 41, Kind.CARGO, 1);
        out.cache(x - 30, 0, c - 8, Kind.MAINTENANCE, 1);
        out.cache(x - 6, 0, c + 8, Kind.POWER, 2);
        out.cache(x - 12, 0, c + 25, Kind.MAINTENANCE, 2);
        out.cache(x + 18, 0, c + 37, Kind.SECURITY, 1);
        out.cache(x + 46, 0, c - 37, Kind.SECURITY, 2);
        out.cache(x + 65, 0, c - 22, Kind.SCIENCE, 2);
        out.cache(x + 65, 0, c + 21, Kind.POWER, 2);
    }

    private static void tankFarm(PortStores.Listing out, int x, int c) {
        for (int d = -1; d <= 1; d += 2) {
            out.cache(x + 61 * d, 0, c - 60 + 11 * d, Kind.POWER, d > 0 ? 3 : 2);
            out.cache(x + 19 * d, 0, c - 60 - 11 * d, Kind.MAINTENANCE, 1);
            out.cache(x + 21 * d, 0, c - 9 * d, Kind.POWER, 2);
            out.cache(x + 55 * d, 0, c + 56 - 7 * d, Kind.POWER, 1);
        }
        out.cache(x - 13, 0, c - 60, Kind.POWER, 2);
        out.cache(x + 13, 0, c, Kind.MAINTENANCE, 1);
        out.cache(x - 12, 0, c + 57, Kind.POWER, 2);
        out.cache(x, 0, c + 97, Kind.CARGO, 1);
    }
}
