package com.tonywww.slashblade_sendims.worldgen.mega.airport;

import com.tonywww.slashblade_sendims.worldgen.mega.airport.FlightRoute.Kind;

final class StoresSatellites {
    private static final int HUB = 1190;

    private StoresSatellites() {}

    static void add(PortStores.Listing out) {
        for (int side = -1; side <= 1; side += 2) {
            gates(out, side, 1, 829, 40, 19);
            gates(out, side, -1, 834, 48, 6);
            gates(out, side, -1, 1310, 48, 6);
            endLounge(out, side, 800, 1);
            endLounge(out, side, 1579, -1);
            concourse(out, side);
            transfer(out, side, -1);
            transfer(out, side, 1);
            bridge(out, side);
        }
        observatory(out);
    }

    private static void gates(PortStores.Listing out, int side, int dir, int first, int pitch, int count) {
        int seats = dir > 0 ? 508 : 427;
        boolean reclaim = dir == side;
        for (int i = 0; i < count; i++) {
            int z = first + i * pitch;
            boolean wide = dir > 0 && Math.abs(z - HUB) < 62;
            int rowDir = (i & 1) == 0 ? side : -side;
            int seatEnd = (i & 2) == 0 ? dir : -dir;

            if (z == (side < 0 ? 949 : 1429)) {
                rowDir = -1;
                out.cache(side * 504, 6, z - 12, Kind.MAINTENANCE, 2);
            } else if (z == 1109 || z == 1269) {
                out.cache(side * 528, 6, z + 6, Kind.PASSENGER, 2);
            } else if (wide) {
                out.cache(side * (523 + 7 * seatEnd), 6, z + 13 * rowDir, Kind.PASSENGER, 2);
            } else if (i % 3 == 1 && rowDir < 0) {
                out.cache(side * (seats - 2 * dir), 6, z - 7, Kind.SECURITY, 2);
            } else {
                out.cache(side * (seats + 4 * seatEnd), 6, z + 12 * rowDir, Kind.PASSENGER, 1);
            }

            int bag = wide ? 519 : seats - dir;
            if (reclaim) {
                out.cache(side * (bag - 5 * seatEnd), 0, z - 6 * rowDir, Kind.PASSENGER, 1);
            } else {
                out.cache(side * (bag - 3 * seatEnd), 0, z - 8 * rowDir, Kind.CARGO, i % 3 == 0 ? 1 : 2);
            }
        }
    }

    private static void endLounge(PortStores.Listing out, int side, int end, int dir) {
        int z = end + 10 * dir;
        out.cache(side * 468 + 19 * dir, 0, z, Kind.SECURITY, 1);
        out.cache(side * 468 - 22 * dir, 6, z, Kind.PASSENGER, 2);
    }

    private static void concourse(PortStores.Listing out, int side) {
        for (int i = 0; i < 18; i++) {
            int z = 849 + 40 * i;
            if (Math.abs(z - HUB) < 80) continue;
            int x = side * ((i & 1) == 0 ? 484 : 451);
            int k = (i & 4) == 0 ? 1 : -1;
            switch ((i + (side > 0 ? 2 : 0)) % 4) {
                case 0 -> {
                    out.cache(x + 6 * k, 0, z - 10, Kind.SECURITY, 1);
                    out.cache(x - 7 * k, 6, z + 3, Kind.SECURITY, 2);
                    out.cache(x + 5 * k, 12, z + 11, Kind.PASSENGER, 1);
                }
                case 1 -> {
                    out.cache(x + 4 * k, 0, z + 8, Kind.MAINTENANCE, 1);
                    out.cache(x - 4 * k, 6, z - 8, Kind.PASSENGER, 1);
                    out.cache(x + 5 * k, 12, z - 11, Kind.PASSENGER, 2);
                }
                case 2 -> {
                    out.cache(x + 4 * k, 0, z - 8, Kind.MAINTENANCE, 1);
                    out.cache(x + 6 * k, 6, z + 10, Kind.SECURITY, 2);
                    out.cache(x - 2 * k, 14, z + 3, Kind.SCIENCE, z == 1009 || z == 1089 ? 3 : 2);
                }
                case 3 -> {
                    out.cache(x + 6 * k, 0, z - 10, Kind.SECURITY, 2);
                    out.cache(x + 4 * k, 6, z + 8, Kind.PASSENGER, 1);
                    out.cache(x - 3 * k, 12, z - 9, Kind.PASSENGER, z == 889 || z == 969 ? 3 : 2);
                }
            }
        }
    }

    private static void transfer(PortStores.Listing out, int side, int dir) {
        int bank = HUB + 68 * dir;
        for (int k = -1; k <= 1; k += 2) {
            int u = k < 0 ? 450 : 485;
            if (side < 0) {
                out.cache(-(u - 6 * k), 0, bank + 10 * dir, Kind.SECURITY, 1);
                out.cache(-(u + 4 * k), 6, bank + 8 * dir, Kind.PASSENGER, 2);
            } else {
                out.cache(u - 5 * k, 0, bank + 7 * dir, Kind.PASSENGER, 1);
                out.cache(u + 6 * k, 6, bank + 9 * dir, Kind.SECURITY, 1);
            }
            out.cache(side * (u - 6 * k), 12, bank - 10 * dir, Kind.SECURITY, 2);
        }

        int bay = HUB + 49 * dir;
        out.cache(side * 408, 0, bay + 8 * dir, Kind.CARGO, 2);
        out.cache(side * 419, 0, bay - 7 * dir, Kind.MAINTENANCE, 1);
        if (side < 0) {
            out.cache(-427, 6, bay + 7 * dir, Kind.PASSENGER, 2);
            out.cache(-428, 12, HUB + 30 * dir, Kind.PASSENGER, 1);
            out.cache(-509, 12, HUB + 30 * dir, Kind.PASSENGER, 2);
        } else {
            out.cache(429, 6, bay + 10 * dir, Kind.SECURITY, 2);
            out.cache(426, 12, HUB + 30 * dir, Kind.PASSENGER, 2);
            out.cache(507, 12, HUB + 30 * dir, Kind.PASSENGER, 1);
        }

        out.cache(side * 424, 0, HUB + 22 * dir, Kind.CARGO, 2);
        if (side == dir) out.cache(side * 405, 6, HUB + 17 * dir, Kind.PASSENGER, 1);
        else out.cache(side * 404, 6, HUB + 67 * dir, Kind.PASSENGER, 1);
        if (dir < 0) out.cache(side * 458, 12, HUB - 23, Kind.SCIENCE, 2);
        else out.cache(side * 478, 12, HUB + 23, Kind.POWER, 2);
    }

    private static void bridge(PortStores.Listing out, int side) {
        for (int i = 0; i < 5; i++) {
            int x = side * (40 + 80 * i);
            int k = (i & 2) == 0 ? side : -side;
            if ((i & 1) == 0) out.cache(x + 4 * k, 12, HUB + 8 * k, Kind.POWER, 2);
            else out.cache(x + k, 6, HUB + 18 * k, Kind.MAINTENANCE, 1);
        }
        for (int i = 1; i <= 4; i++) {
            int x = side * 80 * i;
            int k = (i & 1) == 0 ? -side : side;
            out.cache(x - 17 * k, 6, HUB - 20, Kind.PASSENGER, 1);
            out.cache(x + 5 * k, 12, HUB - 22, Kind.SCIENCE, 2);
            out.cache(x - 3 * k, 6, HUB + 21, Kind.PASSENGER, 1);
            out.cache(x + 15 * k, 12, HUB + 22, Kind.PASSENGER, 2);
        }
    }

    private static void observatory(PortStores.Listing out) {
        for (int k = -1; k <= 1; k += 2) {
            out.cache(6 * k, 6, HUB + 25 * k, Kind.PASSENGER, 1);
            out.cache(-19 * k, 6, HUB + 26 * k, Kind.POWER, 2);
            out.cache(23 * k, 12, HUB + 28 * k, Kind.SCIENCE, k > 0 ? 3 : 2);
        }
    }
}
