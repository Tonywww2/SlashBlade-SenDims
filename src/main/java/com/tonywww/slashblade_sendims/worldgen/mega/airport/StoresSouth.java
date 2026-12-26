package com.tonywww.slashblade_sendims.worldgen.mega.airport;

import com.tonywww.slashblade_sendims.worldgen.mega.airport.FlightRoute.Kind;

final class StoresSouth {
    private StoresSouth() {}

    static void add(PortStores.Listing out) {
        buses(out);
        logistics(out);
        railWorks(out);
        customs(out);
        academy(out);
        flightLine(out);
        utilities(out);
        solar(out);
    }

    private static void gallery(PortStores.Listing out, int first, int north, int bays, Kind kind) {
        for (int i = 0; i < bays; i++) {
            int x = first + 24 * i;
            switch (i % 4) {
                case 0 -> out.cache(x - 5, 6, north + 7, kind, 2);
                case 1 -> out.cache(x + 5, 0, north + 8, Kind.CARGO, 1);
                case 2 -> out.cache(x + 5, 6, north + 6, kind, 1);
                case 3 -> out.cache(x - 6, 0, north + 7, Kind.MAINTENANCE, 1);
            }
        }
    }

    private static void offices(PortStores.Listing out, int x, int z, int desks, int floors, Kind kind) {
        for (int floor = 0; floor < floors; floor++) {
            int y = 6 * floor;
            for (int side = -1; side <= 1; side += 2) {
                int row = (floor + (side > 0 ? 1 : 0)) % desks;
                int desk = 18 * (row + 1);
                int table = 18 * (desks - row);
                int end = desks == 1 && floor == 1 ? -7 : 7;
                int seat = table == 54 || (desks == 1 && floor == 1) ? 5 : -5;
                out.cache(x + side * (desk + end), y, z - 13 - floor, kind, floor == 0 ? 1 : 2);
                out.cache(x + side * (table + seat), y, z + 14 + side, Kind.PASSENGER, floor == 2 ? 2 : 1);
            }
        }
    }

    private static void buses(PortStores.Listing out) {
        gallery(out, -784, 2228, 11, Kind.PASSENGER);
        for (int i = 0; i < 11; i++) {
            int x = -784 + 24 * i;
            int side = (i & 1) == 0 ? 1 : -1;
            out.cache(x - 7 * side, 0, i % 3 == 1 ? 2297 : 2273, Kind.MAINTENANCE, 1);
            out.cache(x + 7 * side, 0, 2321 + side, Kind.MAINTENANCE, i % 3 == 2 ? 2 : 1);
            out.cache(x - 7 * side, 0, i % 3 == 2 ? 2369 : 2345, Kind.PASSENGER, 1);
        }
        for (int i = 0; i < 15; i++) {
            int post = -430 + 18 * i;
            out.cache(post + 1, 0, (i & 1) == 0 ? 2310 : 2330, Kind.PASSENGER, i % 5 == 3 ? 2 : 1);
        }
    }

    private static void logistics(PortStores.Listing out) {
        for (int cx = 310; cx <= 664; cx += 354) {
            boolean conveyor = cx == 664;
            gallery(out, cx - 120, 2228, 11, Kind.CARGO);
            for (int i = 0; i < 11; i++) {
                int x = cx - 120 + 24 * i;
                for (int row = 0; row < 3; row++) {
                    int z = 2256 + 36 * row;
                    switch ((i + row + (conveyor ? 2 : 0)) % 4) {
                        case 0 -> out.cache(x - 4, 0, z + 4, Kind.CARGO, 1);
                        case 1 -> out.cache(x + 9, 1, z + 10, Kind.CARGO, i == 4 && row == 1 ? 3 : 2);
                        case 2 -> out.cache(x + 4, 0, z + 21, conveyor ? Kind.MAINTENANCE : Kind.CARGO, 1);
                        case 3 -> out.cache(x - 7, 1, z + 17, Kind.CARGO, i == 8 && row == 1 ? 3 : 2);
                    }
                }
            }
        }
    }

    private static void railWorks(PortStores.Listing out) {
        gallery(out, -708, 2720, 8, Kind.MAINTENANCE);
        for (int i = 0; i < 6; i++) {
            int x = -684 + 24 * i;
            int side = (i & 1) == 0 ? 1 : -1;
            out.cache(x - 7 * side, 2, 2772 + 12 * (i % 3), Kind.MAINTENANCE, 1);
            out.cache(x + 7 * side, 2, 2868 - 12 * (i % 2), Kind.MAINTENANCE, i % 3 == 0 ? 1 : 2);
        }
        for (int x = -696; x <= -552; x += 24) {
            out.cache(x + 1, 0, x % 48 == 0 ? 2840 : 2816, Kind.MAINTENANCE, 1);
        }
        for (int z = 2768; z <= 2864; z += 48) {
            out.cache(-719, 0, z, Kind.MAINTENANCE, 1);
            out.cache(-529, 0, z + 1, Kind.SECURITY, 2);
        }

        offices(out, -300, 2800, 3, 3, Kind.MAINTENANCE);
        gallery(out, -398, 2856, 9, Kind.MAINTENANCE);
        for (int i = 0; i < 9; i++) {
            int x = -398 + 24 * i;
            if ((i & 1) == 0) {
                out.cache(x - 3, 0, 2890, Kind.CARGO, 1);
                out.cache(x + 3, 0, 2916, Kind.MAINTENANCE, i == 8 ? 3 : 2);
            } else {
                out.cache(x - 8, 1, 2900, Kind.MAINTENANCE, 2);
                out.cache(x + 6, 0, 2910, Kind.MAINTENANCE, 1);
            }
        }
    }

    private static void customs(PortStores.Listing out) {
        offices(out, 272, 3060, 3, 3, Kind.SECURITY);
        gallery(out, 634, 3012, 7, Kind.SECURITY);
        for (int i = 0; i < 7; i++) {
            int x = 634 + 24 * i;
            if ((i & 1) == 0) {
                out.cache(x - 9, 0, 3045, Kind.CARGO, 1);
                out.cache(x + 6, 0, 3078, Kind.SECURITY, 2);
            } else {
                out.cache(x - 4, 1, 3056, Kind.CARGO, i == 5 ? 3 : 2);
                out.cache(x - 3, 0, 3076, Kind.SECURITY, 1);
            }
        }

        out.cache(409, 1, 3049, Kind.SECURITY, 1);
        for (int i = 1; i < 9; i++) {
            int x = 409 + 18 * i;
            int side = (i & 1) == 0 ? 1 : -1;
            out.cache(x + side, 1, 3057 + side, Kind.SECURITY, i % 3 == 0 ? 2 : 1);
        }
        out.cache(573, 1, 3069, Kind.SECURITY, 1);

        for (int cx = 306; cx <= 674; cx += 368) {
            for (int i = 0; i < 7; i++) {
                int x = cx - 114 + 38 * i;
                int row = (3 * i + (cx == 306 ? 1 : 4)) % 7;
                out.cache(x + (row % 2 == 0 ? 5 : -5), 0, 2792 + 22 * row, Kind.CARGO, row == 5 ? 2 : 1);
            }
        }
        for (int axis : new int[]{234, 378, 746}) {
            int z = axis == 234 ? 2806 : 2894;
            out.cache(axis - 62, 0, z + 5, Kind.MAINTENANCE, 1);
            out.cache(axis + 62, 0, z - 5, Kind.CARGO, 2);
        }
    }

    private static void academy(PortStores.Listing out) {
        gallery(out, -2144, 2240, 7, Kind.SECURITY);
        for (int i = 0; i < 7; i++) {
            int x = -2144 + 24 * i;
            int side = (i & 1) == 0 ? 1 : -1;
            out.cache(x + 7 * side, 0, 2268, Kind.MAINTENANCE, 1);
            if (x == -2096 || x == -2000) {
                out.cache(x - 8 * side, 0, 2281, Kind.SECURITY, 1);
            } else {
                out.cache(x - 3 * side, 0, 2294 + 3 * side, Kind.SECURITY, 2);
            }
        }
        out.cache(-2099, 0, 2331, Kind.MAINTENANCE, 1);
        offices(out, -1876, 2276, 2, 2, Kind.SECURITY);
        for (int x = -1960; x <= -1892; x += 34) {
            int side = x == -1926 ? -1 : 1;
            out.cache(x - 6 * side, 0, 2402, Kind.SECURITY, 1);
            out.cache(x + 6 * side, 0, 2450, Kind.MAINTENANCE, 2);
        }

        out.cache(-1861, 0, 2419, Kind.SECURITY, 1);
        out.cache(-1843, 6, 2401, Kind.MAINTENANCE, 1);
        out.cache(-1843, 12, 2418, Kind.SECURITY, 2);
        out.cache(-1861, 18, 2402, Kind.SECURITY, 2);
        out.cache(-1862, 24, 2414, Kind.MAINTENANCE, 2);
        out.cache(-1863, 30, 2397, Kind.SECURITY, 3);

        watchTower(out, -1824, 2734, Kind.SECURITY);
        out.cache(-2053, 0, 2736, Kind.MAINTENANCE, 1);
        out.cache(-1953, 0, 2744, Kind.SECURITY, 1);
        for (int side = -1; side <= 1; side += 2) {
            out.cache(-2000 + 62 * side, 0, 2798, Kind.SECURITY, 1);
            out.cache(-2000 + 96 * side, 0, 2877, Kind.MAINTENANCE, 1);
            out.cache(-2000 + 61 * side, 0, 2921, Kind.MAINTENANCE, 2);
            out.cache(-2000 + 26 * side, 0, 2954, Kind.SECURITY, 1);
        }
        out.cache(-2023, 0, 2850, Kind.MAINTENANCE, 2);
        fuselage(out, -2000, 2860, Kind.SECURITY);
    }

    private static void watchTower(PortStores.Listing out, int x, int z, Kind kind) {
        out.cache(x + 9, 0, z + 8, Kind.MAINTENANCE, 1);
        out.cache(x - 8, 6, z - 8, kind, 1);
        out.cache(x + 9, 12, z - 8, Kind.MAINTENANCE, 2);
        out.cache(x + 3, 18, z + 9, kind, 2);
        out.cache(x + 11, 24, z - 13, kind, 3);
    }

    private static void fuselage(PortStores.Listing out, int x, int z, Kind kind) {
        out.cache(x + 4, 6, z - 30, kind, 3);
        out.cache(x - 4, 6, z - 5, Kind.PASSENGER, 1);
        out.cache(x + 3, 6, z + 11, Kind.PASSENGER, 2);
        out.cache(x - 3, 6, z + 31, kind, 2);
        out.cache(x + 13, 6, z + 31, Kind.MAINTENANCE, 2);
        out.cache(x - 12, 0, z + 20, Kind.MAINTENANCE, 1);
    }

    private static void flightLine(PortStores.Listing out) {
        offices(out, 1882, 2248, 1, 2, Kind.SCIENCE);
        watchTower(out, 2760, 2440, Kind.SCIENCE);
        gallery(out, 1960, 2168, 12, Kind.MAINTENANCE);
        for (int x = 2020; x <= 2164; x += 144) {
            for (int side = -1; side <= 1; side += 2) {
                int u = x + 64 * side;
                for (int row = 0; row < 4; row++) {
                    int z = 2204 + 36 * row;
                    if ((row & 1) == (side > 0 ? 1 : 0)) {
                        out.cache(u - 9 * side, 0, z + 8, Kind.CARGO, 1);
                    } else {
                        out.cache(u - 8 * side, 1, z + 4, Kind.MAINTENANCE, 2);
                    }
                }
                out.cache(u + 2 * side, 0, 2348, Kind.MAINTENANCE, 1);
            }
        }

        fuselage(out, 2020, 2278, Kind.SCIENCE);
        for (int side = -1; side <= 1; side += 2) {
            out.cache(2020 + 23 * side, 0, 2273 + 5 * side, Kind.MAINTENANCE, 1);
            int engine = 2164 + 37 * side;
            out.cache(engine + 3 * side, 0, 2235, Kind.SCIENCE, 2);
            out.cache(engine - 3 * side, 0, 2309, Kind.MAINTENANCE, 2);

            int c = 2164 + 12 * side;
            out.cache(c - side, 6, 2236, Kind.SCIENCE, 2);
            out.cache(c + side, 0, 2268, Kind.MAINTENANCE, 1);
            out.cache(c - side, 6, 2300, Kind.SCIENCE, side > 0 ? 3 : 2);
            out.cache(c - side, 0, 2316, Kind.MAINTENANCE, 1);
        }
    }

    private static void utilities(PortStores.Listing out) {
        gallery(out, 1886, 2930, 12, Kind.POWER);
        for (int i = 0; i < 12; i++) {
            int x = 1886 + 24 * i;
            int side = (i & 1) == 0 ? 1 : -1;
            out.cache(x - 7 * side, 0, 2966 + 3 * side, Kind.POWER, 1);
            out.cache(x + 4 * side, 0, 2990, Kind.MAINTENANCE, 1);
            out.cache(x + 7 * side, 0, 3026, Kind.POWER, i % 3 == 0 ? 2 : 1);
            out.cache(x - 3 * side, 0, 3070, Kind.POWER, i == 10 ? 3 : 2);
        }

        for (int x = 1872; x <= 1996; x += 124) {
            for (int z = 2740; z <= 2860; z += 120) {
                int side = z == 2740 ? 1 : -1;
                out.cache(x - 26, 0, z - 8 * side, Kind.MAINTENANCE, 1);
                out.cache(x + 24, 0, z + 12 * side, Kind.POWER, 2);
                out.cache(x - 22, 0, z + 12 * side, Kind.POWER, 1);
                out.cache(x + 9 * side, 10, z - 2 * side, Kind.POWER, x == 1996 && z == 2860 ? 3 : 2);
            }
        }
        for (int z = 2730; z <= 2850; z += 60) {
            int side = z == 2790 ? -1 : 1;
            out.cache(2102, 0, z + 12 * side, Kind.POWER, 2);
            out.cache(2186, 0, z - 12 * side, Kind.POWER, 1);
        }
        out.cache(1897, 0, 2798, Kind.MAINTENANCE, 1);
        out.cache(2015, 0, 2806, Kind.POWER, 2);
        out.cache(2055, 0, 2844, Kind.MAINTENANCE, 1);
        out.cache(2045, 0, 2916, Kind.POWER, 2);
    }

    private static void solar(PortStores.Listing out) {
        for (int i = -1; i <= 1; i += 2) {
            int x = 2555 + 146 * i;
            int spine = x - 119 * i;
            for (int j = -1; j <= 1; j += 2) {
                int z = 2920 + 130 * j;
                out.cache(spine + 3 * i, 0, z - 70 * j, Kind.POWER, 1);
                out.cache(spine - 3 * i, 0, z + 50 * j, Kind.MAINTENANCE, 1);
                for (int col = 0; col < 6; col++) {
                    int panel = x + i * (38 * col - 95);
                    int row = (3 * col + (i == j ? 1 : 4)) % 10;
                    int side = (col & 1) == 0 ? i : -i;
                    out.cache(panel + 13 * side, 0, z + j * (20 * row - 90), Kind.POWER, col % 3 == 2 ? 2 : 1);
                }
            }
        }
    }
}
