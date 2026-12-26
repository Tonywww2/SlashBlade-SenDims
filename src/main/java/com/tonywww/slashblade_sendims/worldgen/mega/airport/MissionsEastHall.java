package com.tonywww.slashblade_sendims.worldgen.mega.airport;

import java.util.List;

import static com.tonywww.slashblade_sendims.worldgen.mega.airport.FlightRoute.*;

final class MissionsEastHall {
    static void add(List<FlightRoute> out) {
        // 从到达层的转盘旁逆查行李。西梯下到分拣带，东梯串起底层货架和安检出口。
        // 两路在出发层汇合，借两排值机岛的端头挡住侧翼。
        out.add(route("t2_baggage_loop", "行李逆流", Kind.CARGO,
                node(248, 6, -706, 12, Mode.SWARM),
                node(257, 0, -777, 9, Mode.RELAY),
                node(306, 0, -712, 9, Mode.SEARCH),
                node(320, 12, -772, 13, Mode.CROSSFIRE),
                node(280, 12, -742, 16, Mode.SIEGE)));

        // 南门外侧的队列通往值机区和楼下的咖啡柜台背面，内侧可穿安检或下探南光井。
        // 检修旧升降舱后沿井边回到上层，滑翔机翼尖与弧形转机柜台标出决战场。
        out.add(route("t2_glider_watch", "翼下警戒", Kind.SECURITY,
                node(249, 12, -502, 14, Mode.CROSSFIRE),
                node(264, 12, -454, 13, Mode.HOLD),
                node(306, 6, -442, 9, Mode.SEARCH),
                node(319, 12, -532, 13, Mode.SWARM),
                node(254, 0, -581, 9, Mode.RELAY),
                node(288, 12, -598, 16, Mode.ELITE)));

        // 中桥步道断口开战。两端楼梯都能绕往北桥下层和南桥上层，第三路从登机口出桥。
        // 拆空客机的回收物藏在蓝色中线北侧的舱肋上。折返后在换乘井北沿上层会合。
        out.add(route("t2_link_restart", "三桥复电", Kind.MAINTENANCE,
                node(410, 12, -607, 14, Mode.SWARM),
                node(441, 6, -708, 10, Mode.RELAY),
                node(414, 12, -511, 13, Mode.HOLD),
                node(513, 6, -579, 11, Mode.CROSSFIRE),
                node(610, 6, -576, 9, Mode.SEARCH),
                node(486, 12, -601, 15, Mode.SIEGE)));

        // 北廊先从高处截击。红色测绘机一侧只修厅内闸口，底层库区和上层咖啡厅外可分兵。
        // 穿过破顶候机区，从浅蓝客机第一道客舱隔板后转入南侧座列。原桥回廊登北端观景层。
        out.add(route("t2_north_pier", "北廊末班", Kind.PASSENGER,
                node(487, 12, -792, 14, Mode.CROSSFIRE),
                node(513, 6, -844, 10, Mode.RELAY),
                node(486, 0, -935, 12, Mode.SWARM),
                node(484, 12, -1032, 14, Mode.HOLD),
                node(513, 6, -1141, 12, Mode.SWARM),
                node(611, 6, -1130, 10, Mode.SEARCH),
                node(480, 12, -1275, 16, Mode.ELITE)));

        // 南廊从候机座列切入。西侧绕到月车模型背后，东侧沿廊桥进三角翼客机检修座间接口。
        // 回到窗边守住闸口，再分走挑廊和地勤层，沿最南一组楼梯上到观景台。
        out.add(route("t2_south_pier", "月车与三角翼", Kind.PASSENGER,
                node(513, 6, -381, 13, Mode.SWARM),
                node(476, 6, -347, 11, Mode.SEARCH),
                node(606, 6, -275, 10, Mode.RELAY),
                node(513, 6, -245, 12, Mode.HOLD),
                node(493, 12, -153, 14, Mode.CROSSFIRE),
                node(506, 0, -46, 12, Mode.SWARM),
                node(491, 12, 74, 16, Mode.SIEGE)));
    }
}
