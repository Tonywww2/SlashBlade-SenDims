package com.tonywww.slashblade_sendims.worldgen.mega.airport;

import java.util.List;

import static com.tonywww.slashblade_sendims.worldgen.mega.airport.FlightRoute.*;

final class MissionsRescue {
    private MissionsRescue() {}

    static void add(List<FlightRoute> out) {
        // 守住十字圆坪北缘，循出库的消防车切进车列。西梯上调度廊，东侧从廊下绕进箱架间。
        // 两路回到车库中段，借相邻两辆消防车隔开两波来敌。
        out.add(route("rescue_dispatch", "圆坪出警", Kind.SECURITY,
                node(-2083, 0, 2382, 13, Mode.HOLD),
                node(-2108, 0, 2299, 11, Mode.CROSSFIRE),
                node(-2132, 6, 2248, 8, Mode.RELAY),
                node(-2036, 0, 2245, 8, Mode.SEARCH),
                node(-2060, 0, 2298, 13, Mode.SIEGE)));

        // 从值班台突围，西梯通往二层磨砂隔墙后的会议桌。出南门可分走西排红架和烟熏塔楼。
        // 五段折梯通向塔内瞭望舱，守住东窗后下楼，在两排训练架之间迎击精英。
        out.add(route("rescue_smoke_tower", "烟窗演练", Kind.SECURITY,
                node(-1876, 0, 2270, 10, Mode.SWARM),
                node(-1921, 6, 2290, 8, Mode.SEARCH),
                node(-1956, 0, 2391, 10, Mode.RELAY),
                node(-1845, 30, 2410, 8, Mode.HOLD),
                node(-1909, 0, 2429, 14, Mode.ELITE)));

        // 观察哨顶舱开战，隔窗辨认北侧消防车和东北水炮。两处都能沿焦痕靠近机身。
        // 从任一侧梯进舱，逆着座列搜到破口，再从西舷下梯，绕发动机守住残翼外侧。
        out.add(route("rescue_burn_trainer", "残翼搜救", Kind.SECURITY,
                node(-1831, 24, 2734, 8, Mode.SWARM),
                node(-1940, 0, 2743, 13, Mode.CROSSFIRE),
                node(-1930, 0, 2801, 12, Mode.RELAY),
                node(-2000, 6, 2846, 7, Mode.SEARCH),
                node(-2033, 0, 2867, 14, Mode.SIEGE)));

        // 西跨翼尖接敌。侧门通值班楼，西北梯上工位廊，机身两侧的登舱梯通向拆开的后舱。
        // 东跨绕过卸下的发动机，托架两端都能登上检修道。落地后在托架与东北发动机之间决战。
        out.add(route("rescue_overhaul", "双跨大修", Kind.MAINTENANCE,
                node(1977, 0, 2274, 14, Mode.CROSSFIRE),
                node(1882, 0, 2246, 9, Mode.HOLD),
                node(1972, 6, 2176, 8, Mode.RELAY),
                node(2020, 6, 2259, 7, Mode.SEARCH),
                node(2117, 0, 2304, 12, Mode.SWARM),
                node(2176, 6, 2276, 8, Mode.RELAY),
                node(2188, 0, 2240, 11, Mode.ELITE)));

        // 从牵引黄线东侧进入罗盘坪。内圈守住两枚指针间的空档，外圈沿成对刻线找校准点。
        // 登上东南观察塔搜查南排控制台，从北门出塔，借塔角切断精英的视线。
        out.add(route("rescue_compass", "罗盘校准", Kind.SCIENCE,
                node(2658, 0, 2408, 13, Mode.SWARM),
                node(2682, 0, 2318, 14, Mode.HOLD),
                node(2720, 0, 2360, 9, Mode.RELAY),
                node(2752, 24, 2446, 8, Mode.SEARCH),
                node(2772, 0, 2417, 14, Mode.ELITE)));
    }
}
