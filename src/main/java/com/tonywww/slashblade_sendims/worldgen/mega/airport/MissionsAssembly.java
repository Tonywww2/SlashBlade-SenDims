package com.tonywww.slashblade_sendims.worldgen.mega.airport;

import java.util.List;

import static com.tonywww.slashblade_sendims.worldgen.mega.airport.FlightRoute.*;

final class MissionsAssembly {
    static void add(List<FlightRoute> out) {
        // 骨架厂西门的拖车把来路分开。北梯经夹层工桌上到桥头，南边可绕吊塔走登机梯。
        // 两路都能抵达驾驶舱隔框。穿过吊钩下方，沿裸露的机肋向后迎击精英。
        out.add(route("assembly_airframe", "机身合龙", Kind.MAINTENANCE,
                node(2367, 0, -1494, 16, Mode.CROSSFIRE),
                node(2372, 6, -1552, 9, Mode.SEARCH),
                node(2426, 12, -1550, 11, Mode.HOLD),
                node(2411, 12, -1444, 9, Mode.RELAY),
                node(2459, 0, -1375, 14, Mode.SWARM),
                node(2484, 12, -1444, 11, Mode.ELITE)));

        // 从装配厅东门进来，借第一排台架挡住侧射，再绕到短喷口背后。南翼只剩骨架，北翼仍有蒙皮。
        // 地面守住吊塔一侧，登机后穿过两列舱内料架去检修北桥，最后回到桥墩旁。
        out.add(route("assembly_wing_skin", "半翼蒙皮", Kind.MAINTENANCE,
                node(2574, 0, -1179, 16, Mode.CROSSFIRE),
                node(2554, 0, -1141, 9, Mode.SEARCH),
                node(2490, 0, -1137, 14, Mode.HOLD),
                node(2468, 12, -1200, 10, Mode.SWARM),
                node(2432, 12, -1280, 9, Mode.RELAY),
                node(2416, 0, -1241, 17, Mode.SIEGE)));

        // 重修机南梯旁开战，舱内沿缺损的北舷找回零件，地面从短翼下绕去尾部台架。
        // 东门正对试车场，北侧矮梯进控制室。穿过喷口架，在两道防爆墙间迎接两波来敌。
        out.add(route("assembly_static_fire", "断翼试车", Kind.SCIENCE,
                node(2396, 0, -928, 14, Mode.SWARM),
                node(2473, 12, -964, 9, Mode.SEARCH),
                node(2516, 0, -982, 16, Mode.CROSSFIRE),
                node(2594, 0, -952, 14, Mode.HOLD),
                node(2690, 2, -980, 9, Mode.RELAY),
                node(2735, 0, -934, 13, Mode.SWARM),
                node(2804, 0, -934, 17, Mode.SIEGE)));

        // 沿罐间管架南下，在西侧支管旁转向地勤车队。周转库西梯分两段通往调度室。
        // 库房正东的中门始终敞开，穿过去搜箱场中间的空排，回库在两列滚道的十字口截击。
        out.add(route("assembly_tank_dispatch", "罐区调运", Kind.POWER,
                node(2794, 0, -1535, 12, Mode.SWARM),
                node(2783, 0, -1464, 9, Mode.RELAY),
                node(2775, 0, -1383, 15, Mode.CROSSFIRE),
                node(2768, 12, -1287, 9, Mode.SEARCH),
                node(2786, 0, -1256, 13, Mode.HOLD),
                node(2852, 0, -1198, 9, Mode.SEARCH),
                node(2753, 0, -1184, 16, Mode.ELITE)));

        // 从推进车间的地勤车旁分头去楼上控制室和西侧台架。两座机库的侧门隔坪相对。
        // 备用喷口和吊塔分列维修机南梯两侧。登机清完后舱，再折回两扇舱门之间守住前舱。
        out.add(route("assembly_engine_swap", "机库换发", Kind.MAINTENANCE,
                node(2464, 0, -359, 14, Mode.SWARM),
                node(2408, 12, -428, 9, Mode.RELAY),
                node(2344, 0, -400, 16, Mode.CROSSFIRE),
                node(2357, 0, -499, 15, Mode.HOLD),
                node(2431, 0, -500, 9, Mode.SEARCH),
                node(2424, 12, -576, 10, Mode.SWARM),
                node(2374, 12, -576, 11, Mode.ELITE)));

        // 起落架之间的视线被成排轮组切断。北梯上调度室，地面绕拖车去南墙的工桌间检修。
        // 穿过对面的侧门，走西梯守住试验机库挑廊，再下到底层两组发动机之间。
        out.add(route("assembly_landing_gear", "轮架联试", Kind.SCIENCE,
                node(2730, 0, -480, 14, Mode.CROSSFIRE),
                node(2680, 12, -548, 9, Mode.SEARCH),
                node(2636, 0, -462, 13, Mode.SWARM),
                node(2658, 0, -397, 9, Mode.RELAY),
                node(2645, 12, -322, 11, Mode.HOLD),
                node(2670, 0, -233, 16, Mode.SIEGE)));
    }
}
