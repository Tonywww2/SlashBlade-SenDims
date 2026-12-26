package com.tonywww.slashblade_sendims.worldgen.mega.airport;

import java.util.List;

import static com.tonywww.slashblade_sendims.worldgen.mega.airport.FlightRoute.*;

final class MissionsEnergy {
    private MissionsEnergy() {}

    static void add(List<FlightRoute> out) {
        // 西侧门进制氧车间，机组之间先打近战。沿西梯上操作廊复位，或在中段横巷截击、去东排背面搜寻。
        // 南端机列在卷门前让出一整跨，退到柱后可避开第二波的正面射线。
        out.add(route("power_oxygen_plant", "制氧线复机", Kind.POWER,
                node(1922, 0, 2983, 13, Mode.SWARM),
                node(1898, 6, 2937, 8, Mode.RELAY),
                node(1994, 0, 3014, 15, Mode.CROSSFIRE),
                node(2090, 0, 2994, 9, Mode.SEARCH),
                node(2107, 0, 3084, 14, Mode.SIEGE)));

        // 在四罐之间的双管架下夺路。西北罐两端楼梯都能上栈桥，东北罐的回收物藏在西侧两根立管之间。
        // 南排从北口入罐，西罐桥前清群，东罐穿过桥底再迎击精英。
        out.add(route("power_dry_tanks", "空罐回声", Kind.POWER,
                node(1932, 0, 2803, 15, Mode.CROSSFIRE),
                node(1872, 10, 2740, 9, Mode.RELAY),
                node(1973, 0, 2740, 8, Mode.SEARCH),
                node(1872, 0, 2846, 13, Mode.SWARM),
                node(1996, 0, 2874, 16, Mode.ELITE)));

        // 北排夹道贴着矮塔接战。向西检修高塔支管、向南守住通往厂房的三通，东侧可绕到中塔背后搜寻。
        // 六塔均封闭，沿两列塔外的管线南下，在末排两座塔脚之间迎击精英。
        out.add(route("power_pressure_loop", "六塔分压", Kind.POWER,
                node(2154, 0, 2731, 11, Mode.SWARM),
                node(2091, 0, 2731, 9, Mode.RELAY),
                node(2052, 0, 2803, 15, Mode.HOLD),
                node(2197, 0, 2790, 9, Mode.SEARCH),
                node(2140, 0, 2853, 16, Mode.ELITE)));

        // 从西北阵列的板间空隙切入。东北沿电缆沟找配电柜旁的检修点，折返清场，西南支座旁可分兵留守。
        // 两路在东南阵列会合，利用前后两排支脚之间的横向空地周旋两波。
        out.add(route("power_solar_grid", "四场并网", Kind.POWER,
                node(2505, 0, 2870, 15, Mode.CROSSFIRE),
                node(2588, 0, 2836, 9, Mode.RELAY),
                node(2595, 0, 2870, 13, Mode.SWARM),
                node(2515, 0, 2970, 14, Mode.HOLD),
                node(2606, 0, 2970, 17, Mode.SIEGE)));
    }
}
