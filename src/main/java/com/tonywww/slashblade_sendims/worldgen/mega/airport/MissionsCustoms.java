package com.tonywww.slashblade_sendims.worldgen.mega.airport;

import java.util.List;

import static com.tonywww.slashblade_sendims.worldgen.mega.airport.FlightRoute.*;

final class MissionsCustoms {
    private MissionsCustoms() {}

    static void add(List<FlightRoute> out) {
        // 从停车棚西端突围，向西穿过整备库东侧小门，借整备柱切断长射线。
        // 东梯通往夹层的两组调度桌之间。举升架旁守稳后，南排库门前留整跨迎敌。
        out.add(route("south_bus_return", "末班回库", Kind.PASSENGER,
                node(-423, 0, 2333, 12, Mode.SWARM),
                node(-556, 0, 2338, 13, Mode.CROSSFIRE),
                node(-556, 6, 2235, 8, Mode.SEARCH),
                node(-628, 0, 2284, 12, Mode.HOLD),
                node(-604, 0, 2382, 15, Mode.ELITE)));

        // 从西仓装卸口钻进三层货架背缝，登东梯检修调度台。两仓北端侧门正对，隔院就能看见。
        // 东仓的输送台把来路分开，在横巷交口守住两头，再沿台侧绕到南端装卸口。
        out.add(route("south_freight_sort", "错分货件", Kind.CARGO,
                node(358, 0, 2362, 14, Mode.SWARM),
                node(370, 0, 2309, 9, Mode.SEARCH),
                node(418, 6, 2235, 9, Mode.RELAY),
                node(546, 0, 2247, 12, Mode.CROSSFIRE),
                node(604, 0, 2286, 11, Mode.HOLD),
                node(628, 0, 2362, 16, Mode.SIEGE)));

        // 守住北侧柱列再分头。上夹层查调度席，或从地面沿短梯登上与车门等高的检修台。
        // 台面南北都能下，东端柱间的近战和南门前的决斗都留在两股道之间。
        out.add(route("south_rail_walk", "停运列检", Kind.MAINTENANCE,
                node(-552, 0, 2749, 10, Mode.HOLD),
                node(-600, 6, 2727, 8, Mode.SEARCH),
                node(-606, 2, 2798, 9, Mode.RELAY),
                node(-552, 0, 2830, 9, Mode.SWARM),
                node(-600, 0, 2900, 10, Mode.ELITE)));

        // 调度楼西梯上二层，绕过磨砂隔墙搜会议桌间的空位。南门正对零件库后门。
        // 车架旁检修与货架侧伏击可分头处理，最后退到夹层前的横跨抵挡两波。
        out.add(route("south_bogie_shop", "轮对交接", Kind.MAINTENANCE,
                node(-300, 0, 2797, 13, Mode.SWARM),
                node(-345, 6, 2814, 9, Mode.SEARCH),
                node(-340, 0, 2911, 10, Mode.RELAY),
                node(-268, 0, 2896, 11, Mode.CROSSFIRE),
                node(-302, 0, 2875, 15, Mode.SIEGE)));

        // 从值班楼北排控制台切入，穿过玻璃隔断的窄口搜桌后。西首岗亭只能从南侧进入。
        // 检修后向北认橙色门吊，守住后排箱位，再绕到黄吊钩下迎击两波。
        out.add(route("south_customs_seal", "失踪的封签", Kind.SECURITY,
                node(282, 0, 3056, 13, Mode.CROSSFIRE),
                node(317, 0, 3074, 9, Mode.SEARCH),
                node(409, 1, 3060, 10, Mode.RELAY),
                node(363, 0, 2917, 13, Mode.HOLD),
                node(401, 0, 2894, 16, Mode.SIEGE)));

        // 东堆场从门吊支腿旁冲出，进查验库北门稳住货架前沿。
        // 西侧可绕到卡口最东一间岗亭，东侧可查青色门架，回到两排车位之间迎战精英。
        out.add(route("south_inspection", "开箱复检", Kind.SECURITY,
                node(693, 0, 2914, 13, Mode.SWARM),
                node(662, 0, 3031, 13, Mode.HOLD),
                node(571, 1, 3060, 10, Mode.SEARCH),
                node(715, 0, 3077, 10, Mode.RELAY),
                node(670, 0, 3098, 15, Mode.ELITE)));
    }
}
