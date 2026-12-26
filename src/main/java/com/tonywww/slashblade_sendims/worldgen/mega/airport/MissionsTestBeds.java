package com.tonywww.slashblade_sendims.worldgen.mega.airport;

import java.util.List;

import static com.tonywww.slashblade_sendims.worldgen.mega.airport.FlightRoute.*;

final class MissionsTestBeds {
    static void add(List<FlightRoute> out) {
        // 从机务库的牵引车间切入，西北角连上两段梯找回调度记录。出北门，走防爆掩体西梯复位控制台。
        // 东南锚座可挡住一侧来敌。绕过南塔，沿机座任一侧去北塔接线，最后在原型机西侧迎战。
        out.add(route("works_captive_flight", "系留原型机", Kind.SCIENCE,
                node(2394, 0, 356, 14, Mode.CROSSFIRE),
                node(2369, 12, 290, 9, Mode.SEARCH),
                node(2449, 8, 180, 9, Mode.RELAY),
                node(2440, 0, 102, 13, Mode.HOLD),
                node(2374, 0, 103, 13, Mode.SWARM),
                node(2392, 0, 25, 9, Mode.RELAY),
                node(2360, 0, 64, 15, Mode.ELITE)));

        // 管架前接敌，北侧矮梯通向试车控制室。喷口支架把北墙射界和南侧吊塔下的回收点隔开。
        // 穿过喷口后的开阔段，背靠折焰墙南端抵挡两波进攻。
        out.add(route("works_flame_trench", "折焰试车", Kind.MAINTENANCE,
                node(2620, 0, 146, 14, Mode.SWARM),
                node(2621, 2, 99, 9, Mode.RELAY),
                node(2661, 0, 132, 12, Mode.CROSSFIRE),
                node(2678, 0, 167, 9, Mode.SEARCH),
                node(2746, 0, 161, 12, Mode.SIEGE)));

        // 北门进双层货架库，回身登夹层搜工桌，再从滚道侧面守住横巷。东门若闭，可沿中轴走正中货口。
        // 去北箱场接通龙门吊，从正中货口回到架间近战，沿黄线南下到下一组滚道尽头。
        out.add(route("works_gantry_transfer", "吊运接力", Kind.CARGO,
                node(2332, 0, 706, 14, Mode.CROSSFIRE),
                node(2311, 6, 681, 8, Mode.SEARCH),
                node(2371, 0, 778, 12, Mode.HOLD),
                node(2466, 0, 792, 10, Mode.RELAY),
                node(2359, 0, 850, 13, Mode.SWARM),
                node(2332, 0, 922, 15, Mode.ELITE)));

        // 三层货架库西门分兵，北翼穿架上楼恢复调度，南翼守滚道出口。沿吊梁向西去对面箱场夹巷搜寻。
        // 折返时认准半空的吊箱，利用空出的整排箱位横移，两端的门架支腿可供绕行。
        out.add(route("works_suspended_load", "悬箱封锁", Kind.SECURITY,
                node(2675, 0, 898, 13, Mode.SWARM),
                node(2729, 0, 826, 12, Mode.CROSSFIRE),
                node(2709, 12, 760, 8, Mode.RELAY),
                node(2708, 0, 970, 14, Mode.HOLD),
                node(2496, 0, 964, 8, Mode.SEARCH),
                node(2574, 0, 938, 16, Mode.SIEGE)));

        // 西库从工桌间突围，绕小罐去南端地勤车队，或沿高架管束找红帽支管。
        // 东侧两罐之间守住缺口，再进滚道库清场。沿支管折回大罐与中罐之间，借罐壁切断射线。
        out.add(route("works_tank_manifold", "六罐联供", Kind.POWER,
                node(2370, 0, 1448, 13, Mode.CROSSFIRE),
                node(2458, 0, 1457, 12, Mode.SWARM),
                node(2504, 0, 1500, 9, Mode.SEARCH),
                node(2508, 0, 1418, 9, Mode.RELAY),
                node(2570, 0, 1439, 11, Mode.HOLD),
                node(2664, 0, 1400, 12, Mode.SWARM),
                node(2541, 0, 1382, 15, Mode.ELITE)));
    }
}
