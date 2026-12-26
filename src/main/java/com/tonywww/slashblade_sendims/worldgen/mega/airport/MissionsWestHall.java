package com.tonywww.slashblade_sendims.worldgen.mega.airport;

import java.util.List;

import static com.tonywww.slashblade_sendims.worldgen.mega.airport.FlightRoute.*;

final class MissionsWestHall {
    static void add(List<FlightRoute> out) {
        // 转机柜台前分流。北侧绕分拣机上安检层，南侧从旧升降舱转往行李转盘。
        // 两翼楼梯都能上到弦月对面，终场留在两排安检门之间。
        out.add(route("t1_crescent", "弦月中庭", Kind.PASSENGER,
                node(-237, 0, -603, 13, Mode.SWARM),
                node(-257, 0, -664, 9, Mode.SEARCH),
                node(-312, 6, -640, 12, Mode.CROSSFIRE),
                node(-271, 0, -576, 10, Mode.RELAY),
                node(-263, 6, -541, 12, Mode.HOLD),
                node(-309, 12, -599, 16, Mode.ELITE)));

        // 从北门切入值机岛，绕过安检，在北连廊两段步道之间守住横口。
        // 下到登机层后可沿廊桥进双层机，走前梯搜上舱，回到北邻的折桥机位迎战。
        out.add(route("t1_upper_saloon", "北桥清舱", Kind.SECURITY,
                node(-242, 12, -700, 14, Mode.CROSSFIRE),
                node(-271, 12, -774, 9, Mode.RELAY),
                node(-321, 12, -725, 12, Mode.SWARM),
                node(-414, 12, -701, 12, Mode.HOLD),
                node(-513, 6, -712, 11, Mode.CROSSFIRE),
                node(-606, 11, -729, 9, Mode.SEARCH),
                node(-515, 6, -758, 13, Mode.SIEGE)));

        // 从车站井旁逆查托运线。地勤区与登机层各有一处检修，拆空舱的近战圈收在翼根内侧。
        // 走南连廊下到主楼库房，穿过双排货架，再由侧梯登上两座值机岛之间的横厅。
        out.add(route("t1_baggage_return", "行李追踪", Kind.CARGO,
                node(-490, 0, -605, 12, Mode.CROSSFIRE),
                node(-507, 0, -513, 10, Mode.RELAY),
                node(-604, 6, -489, 6, Mode.SWARM),
                node(-505, 6, -483, 9, Mode.RELAY),
                node(-406, 6, -496, 11, Mode.CROSSFIRE),
                node(-306, 0, -488, 8, Mode.SEARCH),
                node(-268, 12, -459, 16, Mode.SIEGE)));

        // 北指廊可上楼绕到咖啡柜后，也可下楼守住两座梯间的交汇处。
        // 休息厅和月球车模型分处破顶两侧，候机席间有两波伏击，终场在北端观景层。
        out.add(route("t1_north_watch", "北廊守望", Kind.SECURITY,
                node(-514, 6, -851, 13, Mode.CROSSFIRE),
                node(-476, 12, -922, 8, Mode.SEARCH),
                node(-490, 0, -984, 12, Mode.HOLD),
                node(-476, 6, -1057, 9, Mode.RELAY),
                node(-517, 6, -1128, 14, Mode.SIEGE),
                node(-477, 6, -1204, 8, Mode.SEARCH),
                node(-491, 12, -1269, 11, Mode.ELITE)));

        // 南指廊从夹层下探库房，沿窗边座椅推进。受损三角翼客机在缺座处留出检修位。
        // 检修支路沿原桥回到登机口，登夹层守楼梯，再下到南端望远镜前。
        out.add(route("t1_south_signal", "南廊断讯", Kind.MAINTENANCE,
                node(-489, 12, -356, 12, Mode.SWARM),
                node(-476, 0, -296, 8, Mode.SEARCH),
                node(-513, 6, -204, 11, Mode.CROSSFIRE),
                node(-520, 6, -110, 10, Mode.SWARM),
                node(-614, 6, -105, 7, Mode.RELAY),
                node(-491, 12, -34, 10, Mode.HOLD),
                node(-517, 6, 61, 12, Mode.ELITE)));
    }
}
