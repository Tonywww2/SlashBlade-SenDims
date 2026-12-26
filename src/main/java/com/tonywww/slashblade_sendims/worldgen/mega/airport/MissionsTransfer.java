package com.tonywww.slashblade_sendims.worldgen.mega.airport;

import java.util.List;

import static com.tonywww.slashblade_sendims.worldgen.mega.airport.FlightRoute.*;

final class MissionsTransfer {
    private MissionsTransfer() {}

    static void add(List<FlightRoute> out) {
        // 从北侧黄墩前切入。东侧检修、绕到西侧亭后迎敌，最后借整排收费亭隔断射线。
        out.add(route("gtc_north_toll", "北口清障", Kind.SECURITY,
                node(-16, 0, -2015, 13, Mode.CROSSFIRE),
                node(15, 0, -2014, 10, Mode.RELAY),
                node(-15, 0, -1985, 12, Mode.SWARM),
                node(17, 0, -1984, 14, Mode.ELITE)));

        // 折返站夹层通向两翼，沿天桥侧梯下到夜班车候车区。上层沿护栏旁的石带绕到止冲器背后，回夹层守桥口。
        out.add(route("gtc_night_coach", "夜班折返", Kind.PASSENGER,
                node(10, 0, -1268, 10, Mode.SWARM),
                node(-57, 6, -1298, 9, Mode.RELAY),
                node(-98, 0, -1301, 12, Mode.CROSSFIRE),
                node(0, 12, -1331, 9, Mode.SEARCH),
                node(86, 0, -1300, 12, Mode.SWARM),
                node(0, 6, -1299, 15, Mode.SIEGE)));

        // 西侧沿残破行李带找回失物，东侧上到高架列车门外。两边都能经站厅折梯抵达轨道尽端的横廊。
        out.add(route("gtc_last_express", "快线失物", Kind.MAINTENANCE,
                node(-40, 0, -834, 13, Mode.CROSSFIRE),
                node(20, 12, -793, 11, Mode.SWARM),
                node(-23, 0, -751, 9, Mode.SEARCH),
                node(42, 6, -709, 10, Mode.RELAY),
                node(-21, 6, -669, 12, Mode.HOLD),
                node(0, 12, -603, 16, Mode.SIEGE)));

        // 从圆环下穿入接驳棚，交替利用两侧候车屏风。过南庭后可上东廊检修，再下到断裂星盘下迎战。
        out.add(route("gtc_astrolabe", "星盘归位", Kind.PASSENGER,
                node(0, 0, -179, 15, Mode.SWARM),
                node(20, 0, -267, 9, Mode.CROSSFIRE),
                node(-23, 0, -332, 8, Mode.SEARCH),
                node(2, 0, -391, 14, Mode.HOLD),
                node(-5, 0, -452, 14, Mode.SWARM),
                node(40, 6, -501, 10, Mode.RELAY),
                node(0, 0, -548, 16, Mode.ELITE)));

        // 从出发桥攻入西楼。北翼平接上层车库，南翼下一层通另一座车库，折返楼梯串起客房和高处餐吧。
        out.add(route("gtc_west_lounge", "西楼夜巡", Kind.SECURITY,
                node(-88, 12, -603, 10, Mode.SWARM),
                node(-145, 12, -645, 10, Mode.RELAY),
                node(-132, 12, -731, 14, Mode.CROSSFIRE),
                node(-121, 36, -621, 8, Mode.SEARCH),
                node(-132, 6, -553, 11, Mode.HOLD),
                node(-132, 6, -466, 13, Mode.SWARM),
                node(-140, 54, -591, 13, Mode.ELITE)));

        // 从东南车库进楼，南梯通餐吧，北梯可绕访客房、北车库和到达桥。最终回到吊环下的双层大堂。
        out.add(route("gtc_east_rotunda", "东楼退房", Kind.PASSENGER,
                node(132, 0, -457, 14, Mode.CROSSFIRE),
                node(146, 12, -538, 10, Mode.HOLD),
                node(124, 48, -568, 13, Mode.SWARM),
                node(143, 24, -630, 8, Mode.SEARCH),
                node(132, 6, -741, 14, Mode.SWARM),
                node(98, 6, -693, 10, Mode.RELAY),
                node(132, 0, -600, 16, Mode.SIEGE)));
    }
}
