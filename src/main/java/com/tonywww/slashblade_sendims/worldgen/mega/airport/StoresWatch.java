package com.tonywww.slashblade_sendims.worldgen.mega.airport;

import com.tonywww.slashblade_sendims.worldgen.mega.airport.FlightRoute.Kind;

final class StoresWatch {
    private static final int Z = 304;

    private StoresWatch() {}

    static void add(PortStores.Listing out) {
        tower(out);
        wings(out);
        courts(out);
        for (int side = -1; side <= 1; side += 2) {
            station(out, side, -600, -1);
            station(out, side, 1190, 1);
            for (int i = 0; i < 7; i++) {
                int z = 295 + (i - 3) * 240;
                bay(out, side, z, i % 2 == 0 ? -1 : 1, i % 3);
                if (i == 3) bay(out, side, z, -1, 1);
            }
        }
    }

    private static void tower(PortStores.Listing out) {
        // 圆厅柜台、夹层长椅和塔身支脚。
        out.cache(-13, 0, Z - 17, Kind.SECURITY, 1);
        out.cache(17, 0, Z - 13, Kind.PASSENGER, 1);
        out.cache(8, 0, Z + 17, Kind.PASSENGER, 1);
        out.cache(-17, 0, Z + 13, Kind.SECURITY, 1);
        out.cache(-19, 6, Z - 8, Kind.PASSENGER, 1);
        out.cache(13, 6, Z - 19, Kind.PASSENGER, 1);
        out.cache(-8, 6, Z + 19, Kind.PASSENGER, 2);
        out.cache(-7, 12, Z - 19, Kind.MAINTENANCE, 1);

        // 两道检修环、管线夹层、进近席、地面席和指挥舱。
        out.cache(-15, 24, Z - 4, Kind.MAINTENANCE, 2);
        out.cache(4, 48, Z + 13, Kind.POWER, 2);
        out.cache(10, 72, Z - 3, Kind.POWER, 2);
        out.cache(-10, 78, Z + 6, Kind.SECURITY, 2);
        out.cache(7, 84, Z - 13, Kind.SCIENCE, 2);
        out.cache(14, 90, Z + 7, Kind.SECURITY, 3);
        out.cache(-16, 96, Z - 10, Kind.SCIENCE, 3);
        out.cache(16, 96, Z + 10, Kind.MAINTENANCE, 2);
    }

    private static void wings(PortStores.Listing out) {
        // 两翼相差半周，连桥、值机厅、屋顶机组和二层工位随楼体旋转。
        for (int s = -1; s <= 1; s += 2) {
            out.cache(s * 29, 0, Z + s * 4, Kind.MAINTENANCE, 1);
            out.cache(s * 49, 6, Z - s * 4, Kind.PASSENGER, 1);
            out.cache(s * 59, 0, Z - s * 10, Kind.SECURITY, 1);
            out.cache(s * 94, 0, Z - s * 7, Kind.PASSENGER, 1);
            out.cache(s < 0 ? -95 : 94, 6, Z + s * 10, Kind.SCIENCE, 2);
            out.cache(s * 66, 12, Z - s * 7, Kind.MAINTENANCE, 1);
            out.cache(s * 85, 12, Z - s * 10, Kind.POWER, 1);
            for (int row = -1; row <= 1; row += 2) {
                out.cache(s * (76 + row * 7), 6, Z + s * (25 + row * 5),
                        s < 0 ? Kind.SECURITY : Kind.SCIENCE, 2);
            }
        }

        // 西楼的更衣柜、简报室、模拟舱、铺位、会议桌和散热板。
        for (int row = -1; row <= 1; row += 2) {
            out.cache(-76 - row * 15, 0, Z + 17, Kind.PASSENGER, 1);
            out.cache(-76 - row * 9, 6, Z + 27, Kind.SECURITY, 1);
            out.cache(-76 - row * 17, 0, Z - 49 - row * 3, Kind.PASSENGER, 1);
        }
        out.cache(-60, 0, Z - 19, Kind.SECURITY, 1);
        out.cache(-92, 0, Z - 29, Kind.SCIENCE, 2);
        out.cache(-67, 6, Z - 50, Kind.SECURITY, 2);
        out.cache(-83, 6, Z - 51, Kind.SECURITY, 2);
        out.cache(-58, 12, Z - 35, Kind.POWER, 1);
        out.cache(-93, 12, Z - 44, Kind.MAINTENANCE, 2);

        // 东楼的标定台、接收机、观测设备、屋顶管排和雷达罩内轴承。
        for (int row = -1; row <= 1; row += 2) {
            out.cache(76 + row * 16, 0, Z - 19, Kind.SCIENCE, 1);
            out.cache(76 + row * 8, 6, Z - 27, Kind.SCIENCE, 2);
            out.cache(76 + row * 16, 0, Z + 25 - row * 7, Kind.POWER, 2);
            out.cache(76 + row * 15, 0, Z + 46 + row * 4, Kind.SCIENCE, 1);
        }
        out.cache(68, 6, Z + 53, Kind.POWER, 2);
        out.cache(85, 6, Z + 42, Kind.SCIENCE, 2);
        out.cache(57, 12, Z + 25, Kind.MAINTENANCE, 1);
        out.cache(78, 12, Z + 43, Kind.SCIENCE, 3);
    }

    private static void courts(PortStores.Listing out) {
        // 反射面残片、转台和三根气象采样杆。
        out.cache(-90, 0, 392, Kind.MAINTENANCE, 2);
        out.cache(-70, 0, 384, Kind.SCIENCE, 2);
        out.cache(60, 0, 226, Kind.MAINTENANCE, 1);
        out.cache(78, 0, 205, Kind.SCIENCE, 2);
        out.cache(92, 0, 228, Kind.POWER, 1);
        for (int s = -1; s <= 1; s += 2) {
            out.cache(s * 19, 0, 220 + s * 16, Kind.PASSENGER, 1);
            out.cache(s * 15, 0, 388 - s * 16, Kind.PASSENGER, 1);
        }
    }

    private static void station(PortStores.Listing out, int side, int c, int end) {
        // 旧车两端靠驾驶台，中间三节靠风挡。车厢地板高出站台一格。
        int failed = side * end;
        for (int d = -1; d <= 1; d += 2) {
            out.cache(side * (side < 0 ? 455 : 457), -11, c + d * 47, Kind.SECURITY, d == end ? 2 : 1);
            out.cache(side * (d == end ? 454 : 453), -12, c + d * 68, Kind.MAINTENANCE, 1);
            out.cache(side * (d == side ? 492 : 482), -12, c + d * 77, Kind.POWER, 2);
        }
        for (int car = -1; car <= 1; car++) {
            boolean damaged = car == failed;
            out.cache(side * (side > 0 ? 457 : 455), -11, c + car * 21 + failed * 8,
                    damaged ? Kind.MAINTENANCE : Kind.PASSENGER, damaged ? 2 : 1);
        }

        // 月相墙灯座、外侧候车椅与柜台内侧。
        out.cache(side * 445, -12, c - 48 + 4 * end, Kind.PASSENGER, 1);
        out.cache(side * 444, -12, c - 22, Kind.PASSENGER, 1);
        out.cache(side * 445, -12, c + 32 - 4 * side, Kind.PASSENGER, 1);
        out.cache(side * 478, -12, c - 52, Kind.PASSENGER, 1);
        out.cache(side * 493, -12, c - 48 + 3 * end, Kind.CARGO, 2);
        out.cache(side * 485, -12, c - 29, Kind.PASSENGER, 1);
        out.cache(side * 490, -12, c - 20, Kind.SECURITY, 2);
        out.cache(side * 493, -12, c + 49, Kind.PASSENGER, 2);
        out.cache(side * 478, -12, c + 52, Kind.PASSENGER, 1);

        // 调度间下方的柱脚、夹层主控桌和隔屏后的设备柜。
        out.cache(side * 489, -12, c + 30, Kind.CARGO, 1);
        out.cache(side * 493, -6, c + 13 + side * 3, Kind.SECURITY, 1);
        out.cache(side * 492, -6, c + 13 - side * 13, Kind.SECURITY, 2);
    }

    private static void bay(PortStores.Listing out, int side, int z, int d, int kind) {
        // 从隧道侧壁向室内量进深，两端门线位于 z ± 12。
        int wall = 470 + 8 * d;
        if (kind == 0) {
            // 双叶轮背墙立柱与拆下的风道。
            out.cache(side * (wall + 16 * d), -12, z + side * 8, Kind.POWER, z == 295 ? 3 : 2);
            out.cache(side * (wall + 6 * d), -12, z + side, Kind.MAINTENANCE, 1);
            int offset = d > 0 ? 11 : 16;
            out.cache(side * (wall + offset * d), -12, z - side * (offset - 8), Kind.MAINTENANCE, 1);
        } else if (kind == 1) {
            // 立管台座的两个端角。
            out.cache(side * (wall + 16 * d), -12, z - side * d * 9, Kind.POWER, 2);
            out.cache(side * (wall + 10 * d), -12, z + side * d * 9, Kind.MAINTENANCE, 1);
        } else {
            // 值守间长椅尽头与玻璃隔屏外侧。
            out.cache(side * (wall + 14 * d), -12, z - 8, Kind.PASSENGER, 2);
            out.cache(side * (wall + 5 * d), -12, z + 5, Kind.SECURITY, 1);
        }
    }
}
