package com.tonywww.slashblade_sendims.worldgen.mega.airport;

import java.util.List;

import static com.tonywww.slashblade_sendims.worldgen.mega.airport.FlightRoute.*;

final class MissionsTower {
    private MissionsTower() {}

    static void add(List<FlightRoute> out) {
        // 从圆厅北门登旋梯。下环守东探头，上环绕到西侧检修，沿途可从两面回望机坪。
        // 从进近层南侧两块黑屏之间找回遗物，到指挥舱西侧借控制台掩护迎战精英。
        out.add(route("tower_blind_sector", "塔台盲区", Kind.SECURITY,
                node(6, 0, 285, 10, Mode.SWARM),
                node(12, 24, 303, 8, Mode.HOLD),
                node(-9, 48, 303, 7, Mode.RELAY),
                node(0, 78, 315, 7, Mode.SEARCH),
                node(-11, 90, 298, 10, Mode.ELITE)));

        // 西楼从模拟舱背面的开口摸进驾驶席。两翼各有楼梯，二层连桥在圆厅夹层会合。
        // 东楼可分头守住二层的残缺星象仪、检修底层接收机，再出北门到观测杆下抵挡两波。
        out.add(route("tower_tracking", "双翼校准", Kind.SCIENCE,
                node(-83, 0, 380, 15, Mode.CROSSFIRE),
                node(-88, 0, 281, 7, Mode.SEARCH),
                node(-13, 6, 319, 9, Mode.SWARM),
                node(85, 6, 309, 11, Mode.HOLD),
                node(62, 0, 329, 8, Mode.RELAY),
                node(83, 0, 232, 15, Mode.SIEGE)));

        // 西广场灯杆下解围。守住两辆行李拖板之间的空位，搜查车列尾端，再穿过横向车道去远机位。
        out.add(route("tower_west_baggage", "滞留行李", Kind.PASSENGER,
                node(-135, 0, 134, 8, Mode.SWARM),
                node(-225, 0, 134, 8, Mode.HOLD),
                node(-256, 0, 134, 8, Mode.SEARCH),
                node(-182, 0, 199, 15, Mode.SIEGE)));

        // 从拆空的车架追到备用牵引车，背靠登机梯侧板接战，最后绕满载的尾车迎击精英。
        out.add(route("tower_east_tow", "空梯待拖", Kind.MAINTENANCE,
                node(373, 0, 129, 9, Mode.CROSSFIRE),
                node(464, 0, 131, 10, Mode.RELAY),
                node(495, 0, 136, 7, Mode.SWARM),
                node(412, 0, 191, 15, Mode.ELITE)));

        // 南排两列车隔着空机位。沿停机横线找到检修点，贴外侧白边搜尾箱，再绕到橙色车头前。
        out.add(route("tower_south_convoy", "末班拖车", Kind.CARGO,
                node(-361, 0, 689, 15, Mode.SIEGE),
                node(-460, 0, 680, 10, Mode.RELAY),
                node(-527, 0, 704, 8, Mode.SEARCH),
                node(-539, 0, 676, 17, Mode.ELITE)));
    }
}
