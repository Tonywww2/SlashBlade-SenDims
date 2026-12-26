package com.tonywww.slashblade_sendims.worldgen.mega.airport;

import com.tonywww.slashblade_sendims.worldgen.mega.airport.FlightRoute.Kind;

final class StoresAircraft {
    static void add(PortStores.Listing out) {
        Row t1 = new Row(out, -530, -1, -1, -1248, 48);
        Row t2 = new Row(out, 530, 1, 1, -1277, 33);
        Row s1 = new Row(out, -535, -1, -1, 829, 40);
        Row s2 = new Row(out, 535, 1, 1, 829, 40);
        Row nw = new Row(out, -400, 1, -1, 834, 48);
        Row ne = new Row(out, 400, -1, -1, 834, 48);
        Row sw = new Row(out, -400, 1, 1, 1310, 48);
        Row se = new Row(out, 400, -1, 1, 1310, 48);

        t1.rotundas(2, 6, 10, 16, 20, 25);
        t2.rotundas(1, 5, 9, 13, 18, 23, 29, 34, 38);
        s1.rotundas(2, 7, 13, 17);
        s2.rotundas(0, 6, 11, 16);
        nw.rotundas(4);
        ne.rotundas(1);
        sw.rotundas(1, 5);
        se.rotundas(3);

        closed(t1.ship(2, 38), 56, 4, false);
        closed(t2.ship(13, 38), 62, 5, false);
        closed(t2.ship(38, 39), 56, 4, true);
        closed(s2.ship(16, 45), 82, 6, true);

        imperial(t1.ship(11, 46), s1.ship(12, 42), se.ship(2, 45));
        clippers(t2.ship(4, 44), nw.ship(2, 43), t1.ship(16, 42), t2.ship(21, 48));
        deltas(t1.ship(24, 48), t2.ship(30, 41), s1.ship(3, 44));
        regional(ne.ship(3, 36));
        survey(s2.ship(7, 42));
    }

    private static void closed(Ship ship, int length, int radius, boolean lift) {
        ship.tug();
        ship.shuttle();
        ship.mainGear(length, radius);
        if (lift) ship.lift(length, radius);
    }

    private static void imperial(Ship west, Ship scarred, Ship east) {
        for (Ship ship : new Ship[]{west, scarred, east}) {
            ship.tug();
            ship.shuttle();
            ship.bridgeHead(20);
            ship.cache(12, 0, 23, Kind.CARGO, 1);
            ship.cache(9, 6, 3, Kind.SECURITY, 2);
            ship.cache(27, 11, 4, Kind.PASSENGER, 1);
            ship.cache(46, 6, -3, Kind.PASSENGER, 1);
            ship.cache(51, 11, 3, Kind.PASSENGER, 2);
            ship.mainGear(108, 7);
        }
        west.cache(67, 6, 5, Kind.PASSENGER, 2);
        west.cache(79, 11, -4, Kind.SECURITY, 3);
        west.aftBay(108, 2);

        scarred.cache(34, 6, -5, Kind.MAINTENANCE, 2);
        scarred.cache(80, 11, -3, Kind.SECURITY, 2);
        scarred.aftBay(108, 3);
        scarred.lift(108, 7);

        east.cache(67, 6, -3, Kind.PASSENGER, 1);
        east.cache(80, 11, -4, Kind.SECURITY, 2);
        east.aftBay(108, 2);
    }

    private static void clippers(Ship north, Ship inner, Ship strippedWest, Ship strippedEast) {
        for (Ship ship : new Ship[]{north, inner, strippedWest, strippedEast}) {
            ship.bridgeHead(17);
            ship.mainGear(82, 6);
        }
        for (Ship ship : new Ship[]{north, inner}) {
            ship.tug();
            ship.cache(9, 0, 22, Kind.CARGO, 1);
            ship.cache(24, 0, 12, Kind.MAINTENANCE, 1);
            ship.cache(28, 6, -5, Kind.PASSENGER, 1);
            ship.aftBay(82, 2);
        }
        north.cache(10, 6, -2, Kind.SECURITY, 2);
        north.cache(55, 6, 3, Kind.PASSENGER, 2);
        inner.cache(40, 6, 3, Kind.PASSENGER, 1);
        inner.cache(58, 6, -3, Kind.PASSENGER, 2);

        strippedClipper(strippedWest, 1, 2);
        strippedClipper(strippedEast, -1, 3);
    }

    private static void strippedClipper(Ship ship, int side, int grade) {
        ship.salvage();
        ship.cache(10, 6, -2 * side, Kind.SECURITY, 1);
        ship.cache(26, 6, 5, Kind.CARGO, 1);
        ship.cache(36, 0, 18, Kind.POWER, 2);
        ship.cache(42, 6, -4 * side, Kind.MAINTENANCE, 2);
        ship.cache(58, 6, 5 * side, Kind.CARGO, 2);
        ship.aftBay(82, grade);
        ship.lift(82, 6);
    }

    private static void deltas(Ship west, Ship east, Ship stripped) {
        for (Ship ship : new Ship[]{west, east, stripped}) {
            ship.bridgeHead(21);
            ship.cache(16, 6, -2, Kind.SECURITY, 2);
            ship.mainGear(78, 4);
            ship.aftBay(78, 2);
        }
        for (Ship ship : new Ship[]{west, east}) {
            ship.tug();
            ship.cache(13, 0, 20, Kind.CARGO, 1);
        }
        west.cache(26, 6, 3, Kind.PASSENGER, 1);
        west.cache(53, 6, -1, Kind.MAINTENANCE, 2);
        east.cache(28, 0, 10, Kind.MAINTENANCE, 1);
        east.cache(56, 6, 3, Kind.PASSENGER, 2);
        stripped.salvage();
        stripped.cache(48, 0, 18, Kind.MAINTENANCE, 1);
        stripped.cache(51, 6, 2, Kind.CARGO, 2);
    }

    private static void regional(Ship ship) {
        ship.bridgeHead(13);
        ship.salvage();
        ship.cache(8, 6, -2, Kind.SECURITY, 1);
        ship.cache(24, 6, 3, Kind.CARGO, 1);
        ship.cache(31, 0, 14, Kind.POWER, 2);
        ship.cache(32, 6, -3, Kind.MAINTENANCE, 2);
        ship.lift(56, 4);
    }

    private static void survey(Ship ship) {
        ship.tug();
        ship.bridgeHead(14);
        ship.cache(11, 0, 15, Kind.MAINTENANCE, 1);
        ship.cache(9, 6, 2, Kind.SECURITY, 2);
        ship.cache(25, 6, -4, Kind.SCIENCE, 2);
        ship.cache(32, 6, 3, Kind.SCIENCE, 1);
        ship.cache(50, 6, 2, Kind.SCIENCE, 3);
    }

    private record Row(PortStores.Listing out, int wall, int dx, int dz, int first, int pitch) {
        Ship ship(int gate, int nose) {
            return new Ship(this, gate, nose);
        }

        void rotundas(int... gates) {
            for (int gate : gates) {
                cache(gate, 11 + (gate & 1) * 2, 6, -12, Kind.PASSENGER, 1);
            }
        }

        void cache(int gate, int u, int y, int v, Kind kind, int grade) {
            // The gate line crosses the bridge at v = -11.
            out.cache(wall + dx * u, y, first + gate * pitch + dz * (v + 11), kind, grade);
        }
    }

    private record Ship(Row row, int gate, int nose) {
        void cache(int i, int y, int v, Kind kind, int grade) {
            row.cache(gate, nose + i, y, v, kind, grade);
        }

        void bridgeHead(int door) {
            cache(door + 1, 6, -13, Kind.PASSENGER, 1);
        }

        void aftBay(int length, int grade) {
            // Racks at v = 2 occupy columns u % 4 == 1 and 2.
            int end = length - 12;
            cache(end - ((nose + end) & 3), 6, 2, Kind.CARGO, grade);
        }

        void tug() {
            cache(-13, 0, -3, Kind.MAINTENANCE, 1);
        }

        void shuttle() {
            cache(-4, 0, 13, Kind.PASSENGER, 1);
        }

        void mainGear(int length, int radius) {
            cache(length * 11 / 20 + 4, 0, -radius - 2, Kind.MAINTENANCE, 1);
        }

        void lift(int length, int radius) {
            cache(length - 7, 0, radius + 7, Kind.MAINTENANCE, 2);
        }

        void salvage() {
            cache(14, 0, 13, Kind.CARGO, 1);
        }
    }
}
