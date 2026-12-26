package com.tonywww.slashblade_sendims.worldgen.mega.airport;

import com.tonywww.slashblade_sendims.worldgen.mega.airport.FlightRoute.Kind;

final class StoresExchange {
    private StoresExchange() {}

    static void add(PortStores.Listing out) {
        out.cache(-44, 0, -2001, Kind.SECURITY, 2);
        out.cache(-28, 0, -1995, Kind.MAINTENANCE, 1);
        out.cache(-16, 0, -2005, Kind.SECURITY, 1);
        out.cache(0, 0, -1995, Kind.SECURITY, 2);
        out.cache(12, 0, -1998, Kind.PASSENGER, 1);
        out.cache(28, 0, -2008, Kind.SECURITY, 1);
        out.cache(44, 0, -1997, Kind.POWER, 2);

        for (int side = -1; side <= 1; side += 2) {
            coachCourt(out, side);
            concourse(out, side);
            kerbAndBridges(out, side);
            garage(out, side, -750);
            garage(out, side, -450);
            hotel(out, side);
            arcade(out, side);
            baggage(out, side);
            workshop(out, side);
        }
    }

    private static void coachCourt(PortStores.Listing out, int side) {
        for (int i = 0; i < 5; i++) {
            int pier = 62 + 32 * i;
            int d = i % 2 == 0 ? side : -side;
            out.cache(side * (pier - 2 * d), 0, -1300 + 5 * d,
                    i == 4 ? Kind.CARGO : Kind.PASSENGER, i == 2 ? 2 : 1);
        }
        out.cache(side * 46, 6, -1300 - 4 * side, Kind.SECURITY, 1);
        out.cache(side * 78, 6, -1300 + 4 * side, Kind.PASSENGER, 1);
        out.cache(side * 112, 6, -1300 - 4 * side, Kind.PASSENGER, 2);
        out.cache(side * 174, 6, -1300 + 4 * side, Kind.MAINTENANCE, 2);
    }

    private static void concourse(PortStores.Listing out, int side) {
        for (int i = 0; i < 5; i++) {
            int z = -840 + 96 * i;
            int d = i % 2 == 0 ? side : -side;
            if (i < 3) {
                out.cache(side * 31, 0, z + (d > 0 ? 12 : 8), Kind.PASSENGER, 1);
                out.cache(side * 37, 0, z - (d > 0 ? 9 : 15), Kind.CARGO, i == 1 ? 2 : 1);
            } else {
                out.cache(side * 34, 0, z + 14 * d, Kind.PASSENGER, 1);
                out.cache(side * 34, 6, z - 2, Kind.SECURITY, 2);
                out.cache(side * 34, 12, z - 14 * d, Kind.PASSENGER, 2);
            }
            out.cache(side * 55, 0, z + (d > 0 ? 14 : -13), Kind.MAINTENANCE, 1);
        }
        out.cache(side * 54, 6, -778, Kind.POWER, 2);
        out.cache(side * 15, 0, -552 - 15 * side, Kind.SCIENCE, 2);
        out.cache(side * 14, 0, -452 + 6 * side, Kind.PASSENGER, 1);

        for (int i = 0; i < 5; i++) {
            int z = -376 + 32 * i;
            if ((i % 2 == 0) == (side > 0)) {
                out.cache(side * 20, 0, z + 6 * side, Kind.PASSENGER, 1);
            } else {
                out.cache(side * 17, 0, z - 4, Kind.PASSENGER, i == 2 ? 2 : 1);
            }
        }
        out.cache(side * 20, 0, -174 + 3 * side, Kind.SECURITY, 2);
    }

    private static void kerbAndBridges(PortStores.Listing out, int side) {
        for (int i = 0; i <= 16; i++) {
            int z = -792 + 24 * i;
            if (z == -696 || z == -600 || z == -504) continue;
            int y = 6 * ((i + 1 + side) % 3);
            int end = i % 2 == 0 ? side : -side;
            out.cache(side * 203, y, z + 4 * end, Kind.PASSENGER, y == 12 ? 2 : 1);
        }
        for (int d = -1; d <= 1; d += 2) {
            int z = -600 + 96 * d;
            out.cache(side * 68, 6, z + 8 * d, Kind.PASSENGER, 1);
            out.cache(side * 116, 12, z - 8 * d, Kind.SECURITY, 2);
            out.cache(side * 164, 6, z - 8 * d, Kind.PASSENGER, 1);
        }
        out.cache(side * 76, 12, -600 + 8 * side, Kind.PASSENGER, 1);
        out.cache(side * 172, 12, -600 - 8 * side, Kind.SECURITY, 2);
    }

    private static void garage(PortStores.Listing out, int side, int centre) {
        int dir = centre < -600 ? 1 : -1;
        int entry = centre - 34 * dir;
        out.cache(side * 101, 0, entry + 7, Kind.SECURITY, 1);
        for (int level = 0; level < 3; level++) {
            int y = 6 * level;
            int offset = 16 * (level - 1) * side;
            out.cache(side * 97, y, centre + offset, Kind.MAINTENANCE, level == 2 ? 2 : 1);
            out.cache(side * 126, y, centre + 32 * (1 - level) * dir, Kind.PASSENGER, 1);
            out.cache(side * 146, y, centre - offset, level == 1 ? Kind.POWER : Kind.CARGO, 2);
        }
        out.cache(side * 97, 18, centre + 33 * dir, Kind.MAINTENANCE, 2);
        out.cache(side * 161, 18, centre - 22 * dir, Kind.CARGO, 1);
        out.cache(side * 168, 18, centre + 35 * dir, Kind.SECURITY, side == dir ? 3 : 2);
    }

    private static void hotel(PortStores.Listing out, int side) {
        int lounge = side < 0 ? 54 : 48;
        out.cache(side * 170, 0, -643, Kind.PASSENGER, 1);
        out.cache(side * 170, 0, -557, Kind.PASSENGER, 1);
        out.cache(side * 113, 0, -638, Kind.SECURITY, 2);
        out.cache(side * 149, 0, -558, Kind.PASSENGER, 1);
        out.cache(side * 110, 0, -587, Kind.PASSENGER, 1);
        out.cache(side * 154, 0, -613, Kind.PASSENGER, 1);
        out.cache(side * 125, 0, -617, Kind.PASSENGER, 2);
        out.cache(side * 125, 0, -583, Kind.SECURITY, 1);
        out.cache(side * 118, 6, -628, Kind.PASSENGER, 1);
        out.cache(side * 146, 6, -572, Kind.PASSENGER, 1);
        out.cache(side * 151, 12, -630, Kind.SECURITY, 2);
        out.cache(side * 113, 12, -558, Kind.PASSENGER, 1);

        out.cache(side * 130, 18, -540, Kind.PASSENGER, 2);
        for (int y = 18; y < lounge; y += 6) {
            int floor = (y - 18) / 6;
            int wing = floor % 2 == 0 ? side : -side;
            int room = (3 * floor + (side > 0 ? 1 : 0)) % 8;
            int opposite = (room + 3) % 8;
            out.cache(side * (132 + 19 * wing), y, -632 + 8 * room + 3,
                    Kind.PASSENGER, y == lounge - 6 ? 3 : 2);
            out.cache(side * (132 - 8 * wing), y, -632 + 8 * opposite + 7,
                    Kind.PASSENGER, y < 36 ? 1 : 2);
        }
        out.cache(side * 132, lounge, -656, Kind.PASSENGER, 2);
        out.cache(side * 130, lounge, -612, Kind.SECURITY, 3);
        out.cache(side * 150, lounge, -598, Kind.PASSENGER, 2);
        out.cache(side * 134, lounge, -548, Kind.PASSENGER, 2);
    }

    private static void arcade(PortStores.Listing out, int side) {
        out.cache(side * 138, 0, -99, Kind.MAINTENANCE, 1);
        out.cache(side * 138, 0, -50, Kind.POWER, 1);
        out.cache(side * 138, 0, -1, Kind.MAINTENANCE, 1);
        out.cache(side * 135, 12, -75 + 3 * side, Kind.PASSENGER, 2);
        out.cache(side * 135, 12, -25 - 3 * side, Kind.PASSENGER, 2);
    }

    private static void baggage(PortStores.Listing out, int side) {
        out.cache(side * 60, 0, 134, Kind.PASSENGER, 1);
        out.cache(side * 120, 0, 133, Kind.PASSENGER, 1);
        out.cache(side * 213, 0, 94, Kind.MAINTENANCE, 1);
        out.cache(side * 293, 0, 94, Kind.SECURITY, 1);
        out.cache(side * 226, 0, 68, Kind.PASSENGER, 1);
        out.cache(side * 280, 0, 68, Kind.CARGO, 1);
        for (int d = -1; d <= 1; d += 2) {
            int hood = 253 + 14 * d;
            out.cache(side * (hood + 4 * d), 0, 81 - d, Kind.MAINTENANCE, 1);
            out.cache(side * (hood - d), 6, 77, Kind.POWER, 2);
            out.cache(side * (hood - 2 * d), 0, 94, Kind.CARGO, side == d ? 2 : 1);
        }
        out.cache(side > 0 ? 220 : -208, 0, 115, Kind.PASSENGER, 1);
        out.cache(side * 237, 0, 136, Kind.CARGO, 1);
        out.cache(side > 0 ? 279 : -273, 0, 132, Kind.CARGO, 2);
    }

    private static void workshop(PortStores.Listing out, int side) {
        for (int bay = 351; bay <= 395; bay += 22) {
            out.cache(side * (bay - 6), 0, 78, Kind.MAINTENANCE, 1);
            out.cache(side * (bay + 6), 0, 77, Kind.POWER, 1);
            if (bay == (side > 0 ? 351 : 395)) {
                out.cache(side * (bay + 5), 0, 95, Kind.MAINTENANCE, 2);
            } else if (bay == 373) {
                out.cache(side * (bay + 3), 0, 92, Kind.CARGO, 1);
            } else {
                out.cache(side * (bay + 10), 0, 89, Kind.MAINTENANCE, 2);
            }
        }
        if (side < 0) {
            out.cache(-470, 0, 128, Kind.MAINTENANCE, 1);
            out.cache(-493, 0, 129, Kind.POWER, 1);
            out.cache(-590, 0, 133, Kind.CARGO, 2);
            out.cache(-687, 0, 134, Kind.MAINTENANCE, 2);
        } else {
            out.cache(498, 0, 128, Kind.MAINTENANCE, 2);
            out.cache(472, 0, 131, Kind.POWER, 1);
            out.cache(591, 0, 129, Kind.CARGO, 2);
        }
    }
}
