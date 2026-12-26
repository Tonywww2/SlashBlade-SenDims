package com.tonywww.slashblade_sendims.worldgen.mega.airport;

import java.util.List;

import static com.tonywww.slashblade_sendims.worldgen.mega.airport.FlightRoute.*;

final class MissionsSatellites {
    private MissionsSatellites() {}

    static void add(List<FlightRoute> out) {
        // S1 北端。扇窗下接敌，内桥通驾驶舱，外桥沿断缆通三角翼客机。回厅登梯，在休眠舱对面合围。
        out.add(route("sat_west_twin_gates", "双桥失联", Kind.MAINTENANCE,
                node(-470, 6, 813, 12, Mode.SWARM),
                node(-432, 6, 898, 13, Mode.CROSSFIRE),
                node(-345, 6, 916, 8, Mode.SEARCH),
                node(-510, 6, 941, 10, Mode.HOLD),
                node(-612, 6, 940, 8, Mode.RELAY),
                node(-484, 12, 975, 15, Mode.ELITE)));

        // S1 换乘厅。从连廊上北侧观景台，分查店铺、登月舱模型和外侧候机区，沿双梯下到蚀环旁。
        out.add(route("sat_west_eclipse", "月蚀警戒", Kind.SECURITY,
                node(-264, 6, 1204, 13, Mode.CROSSFIRE),
                node(-331, 12, 1171, 8, Mode.SEARCH),
                node(-423, 6, 1141, 8, Mode.RELAY),
                node(-479, 12, 1073, 14, Mode.HOLD),
                node(-510, 6, 1129, 13, Mode.SWARM),
                node(-452, 0, 1176, 15, Mode.SIEGE)));

        // S1 南端。安检台后分头追查行李，廊桥转台通双层客机，两道舱梯都能到上舱后段。
        // 地面分拣笼外还有一队守卫，沿高廊越过休眠舱后下到南窗看台。
        out.add(route("sat_west_baggage", "错运行李", Kind.CARGO,
                node(-467, 12, 1273, 14, Mode.SIEGE),
                node(-547, 6, 1307, 8, Mode.RELAY),
                node(-645, 11, 1300, 9, Mode.SEARCH),
                node(-498, 0, 1368, 12, Mode.SWARM),
                node(-468, 12, 1463, 13, Mode.CROSSFIRE),
                node(-468, 6, 1563, 14, Mode.ELITE)));

        // S2 北端。从首座外侧登机口分往底层柜台和楼上静舱。内桥尽头检修支线机，回到模型舱南侧守高廊。
        out.add(route("sat_east_regional", "北廊疏散", Kind.PASSENGER,
                node(504, 6, 838, 11, Mode.CROSSFIRE),
                node(448, 0, 813, 11, Mode.SWARM),
                node(451, 12, 886, 9, Mode.SEARCH),
                node(424, 6, 973, 12, Mode.HOLD),
                node(321, 6, 965, 8, Mode.RELAY),
                node(484, 12, 1029, 16, Mode.SIEGE)));

        // S2 换乘厅。外桥通测绘机仪台，内侧绕月相盘搜换乘柜台。守住横桥后，折回正对帆船的中庭。
        out.add(route("sat_east_survey", "帆影测绘", Kind.SCIENCE,
                node(522, 6, 1105, 12, Mode.SWARM),
                node(621, 6, 1117, 9, Mode.RELAY),
                node(451, 0, 1153, 13, Mode.CROSSFIRE),
                node(416, 0, 1209, 8, Mode.SEARCH),
                node(360, 12, 1190, 10, Mode.HOLD),
                node(261, 6, 1178, 12, Mode.RELAY),
                node(464, 6, 1190, 12, Mode.ELITE)));

        // S2 南端。从行李转盘上楼搜商铺。外侧守封舱机的候机区、查断缆，内侧可直接走廊桥登机。
        // 近战圈收在双层机的下舱十字过道，回厅上楼，在咖啡台前迎接三波来敌。
        out.add(route("sat_east_last_call", "末班登机", Kind.PASSENGER,
                node(499, 0, 1556, 12, Mode.CROSSFIRE),
                node(451, 6, 1526, 8, Mode.SEARCH),
                node(509, 6, 1463, 12, Mode.HOLD),
                node(511, 6, 1414, 10, Mode.RELAY),
                node(425, 6, 1402, 11, Mode.CROSSFIRE),
                node(335, 6, 1417, 7, Mode.SWARM),
                node(451, 12, 1350, 15, Mode.SIEGE)));

        // 中段横桥开战。西支由南梯换到北窗，东支沿步道绕上南侧长桌，最后在环窗下的扇形平台会合。
        out.add(route("sat_ring_window", "环窗复电", Kind.POWER,
                node(-40, 12, 1190, 10, Mode.SWARM),
                node(-107, 6, 1202, 12, Mode.CROSSFIRE),
                node(-171, 12, 1171, 9, Mode.RELAY),
                node(79, 6, 1177, 13, Mode.HOLD),
                node(171, 12, 1209, 9, Mode.SEARCH),
                node(9, 6, 1201, 16, Mode.ELITE)));
    }
}
