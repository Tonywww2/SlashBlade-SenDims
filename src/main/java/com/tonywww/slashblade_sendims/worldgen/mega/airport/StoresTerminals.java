package com.tonywww.slashblade_sendims.worldgen.mega.airport;

import com.tonywww.slashblade_sendims.worldgen.mega.airport.FlightRoute.Kind;

final class StoresTerminals {
    private static final int CENTER = -600;

    static void add(PortStores.Listing out) {
        for (int side = -1; side <= 1; side += 2) {
            hall(out, side);
            link(out, side, CENTER - 96, -1);
            if (side > 0) link(out, side, CENTER, 1);
            link(out, side, CENTER + 96, 1);
            pier(out, side);
            boarding(out, side);
            lookout(out, side, side < 0 ? -1280 : -1302, 1);
            lookout(out, side, side < 0 ? 79 : 101, -1);
        }
    }

    private static void hall(PortStores.Listing out, int side) {
        for (int i = 0; i < 8; i++) {
            int c = -768 + 48 * i;
            int dir = c < CENTER ? -1 : 1;
            boolean flip = i % 2 == 0 ? side > 0 : side < 0;

            // Alternate the kiosk and window-seat stops between floors.
            out.cache(side * 223, 6 * (i % 3), c + (flip ? 5 : -4), Kind.PASSENGER, 1);
            out.cache(side * 222, 6 * ((i + 1) % 3), c + (flip ? -11 : 11), Kind.PASSENGER, 1);

            // Bonded store, baggage-side seating and the ends of the scanner belts.
            out.cache(side * (flip ? 305 : 307), 0, c + dir * 10, Kind.CARGO, 2);
            if (flip) out.cache(side * 322, 6, c + dir * 12, Kind.PASSENGER, 1);
            else out.cache(side * 321, 0, c - dir * 10, Kind.PASSENGER, 1);
            out.cache(side * (flip ? 315 : 300), 12, c + (flip ? 15 : -14),
                    Kind.SECURITY, side < 0 && c == CENTER - 24 ? 3 : 2);
            if (c >= CENTER - 72 && c <= CENTER + 72) {
                if (dir < 0) out.cache(side * 296, 6, c + 10, Kind.SECURITY, 1);
                else out.cache(side * 315, 6, c - 9, Kind.SECURITY, 2);
            } else if (dir < 0) {
                out.cache(side * (flip ? 304 : 308), 6, c + 10, Kind.SCIENCE, 1);
            } else {
                out.cache(side * (c == -480 ? 309 : 301), 6, c - 7, Kind.PASSENGER, 1);
            }

            if (c == CENTER + dir * 24) {
                out.cache(side * (264 + side * 3), 0, c + dir, Kind.MAINTENANCE, 2);
            } else {
                // Sorting racks, chamfered carousel corners and check-in scales.
                out.cache(side * (flip ? 253 : 273), 0, c - dir * 12,
                        Kind.CARGO, side > 0 && c == -720 ? 3 : 2);
                out.cache(side * (flip ? 275 : 252), 6, c + dir * 8, Kind.PASSENGER, 1);
                out.cache(side * (flip ? 258 : 270), 12, c - dir * 4, Kind.PASSENGER, 1);
            }
        }

        out.cache(side * 251, 0, CENTER - 9 * side, Kind.CARGO, 2);
        out.cache(side * 277, 6, CENTER - 9 * side, Kind.PASSENGER, 1);
        out.cache(side * 251, 12, CENTER + 9 * side, Kind.PASSENGER, 2);
    }

    private static void link(PortStores.Listing out, int side, int c, int dir) {
        out.cache(side * 362, 6, c + dir * 10, Kind.MAINTENANCE, 1);
        out.cache(side * 377, 12, c - dir * 10, c == CENTER ? Kind.POWER : Kind.PASSENGER, 2);
    }

    private static void pier(PortStores.Listing out, int side) {
        for (int i = 0; i < 28; i++) {
            int c = -1248 + 48 * i;
            int dir = i % 2 == 0 ? -1 : 1;
            if (c == -576) {
                out.cache(side * 518, 0, c + 8, Kind.MAINTENANCE, 2);
                continue;
            }

            // Both ground layouts leave the rack ends and the gap beside the dollies clear.
            Kind supply = dir < 0 ? Kind.MAINTENANCE : Kind.CARGO;
            if (side < 0) out.cache(side * 519, 0, c + dir * 9, supply, 2);
            else out.cache(side * 514, 0, c + dir * 13, supply, 2);

            int zone = (i + side + 5) % 5;
            if (zone == 2) out.cache(side * 472, 0, c - 11, Kind.PASSENGER, 1);
            else if (zone == 1 || zone == 4) out.cache(side * 475, 0, c + 11, Kind.CARGO, 2);
            else out.cache(side * 477, 0, c - 8, Kind.CARGO, 1);

            switch (zone) {
                case 0 -> out.cache(side * 474, 6, c + 10, Kind.SCIENCE, 2);
                case 1 -> out.cache(side * 479, 6, c - 7, Kind.PASSENGER, 1);
                case 2 -> out.cache(side * 475, 6, c + 8, Kind.PASSENGER, 1);
                case 3 -> out.cache(side * 473, 6, c + 8, Kind.PASSENGER, 2);
                case 4 -> out.cache(side * 473, 6, c - 11, Kind.PASSENGER, 1);
            }

            if (zone == 1) out.cache(side * 481, 12, c + 8, Kind.PASSENGER, 1);
            else out.cache(side * 481, 12, c + dir * 12, Kind.PASSENGER, 2);
        }
    }

    private static void boarding(PortStores.Listing out, int side) {
        boolean east = side > 0;
        int first = east ? -1277 : -1248;
        int pitch = east ? 33 : 48;
        int count = east ? 42 : 28;
        for (int i = 0; i < count; i++) {
            int gate = first + i * pitch;
            switch (i % 4) {
                case 0 -> out.cache(side * 521, 6, gate - side * 7, Kind.PASSENGER, 1);
                case 1 -> out.cache(side * 524, 6, gate + side * 5, Kind.SECURITY, 1);
                case 2 -> out.cache(side * 524, 6, gate + (east ? -13 : 15), Kind.PASSENGER, 2);
                case 3 -> out.cache(side * 520, 6, gate + side * 9, Kind.PASSENGER, 1);
            }
        }
    }

    private static void lookout(PortStores.Listing out, int side, int end, int dir) {
        int z = end + dir * 8;
        out.cache(side * 483, 0, z - dir * 2, Kind.PASSENGER, 1);
        out.cache(side * 523, 0, z + dir * 3, Kind.CARGO, 2);
        out.cache(side * 513, 6, z, Kind.SCIENCE, dir < 0 ? 3 : 2);
        out.cache(side * 474, 12, z + dir * 2, Kind.PASSENGER, dir > 0 ? 3 : 2);
    }
}
