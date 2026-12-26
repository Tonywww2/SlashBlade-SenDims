package com.tonywww.slashblade_sendims.worldgen.mega.airport;

import java.util.List;

import static com.tonywww.slashblade_sendims.worldgen.mega.airport.FlightRoute.*;

final class MissionsFreight {
    private MissionsFreight() {}

    static void add(List<FlightRoute> out) {
        // 北仓首排货架旁接敌。西梯连上两段，控制室东端藏着错分件。
        // 下楼可沿两翼交替穿过辊道，守住西侧出口后在末排分拣架前合流。
        out.add(route("freight_missort", "北仓错分件", Kind.CARGO,
                node(-2128, 0, -1020, 13, Mode.SWARM),
                node(-2086, 12, -1051, 9, Mode.SEARCH),
                node(-2122, 0, -972, 13, Mode.CROSSFIRE),
                node(-2086, 0, -905, 9, Mode.RELAY),
                node(-2126, 0, -829, 12, Mode.HOLD),
                node(-2106, 0, -780, 16, Mode.ELITE)));

        // 蓝仓南门外的短箱场能绕到射线侧面。搜过箱缝，从常开的端门逆着货流进仓。
        // 西边检修辊道，东边清三层货架间的伏兵，退到北廊前的空场迎两波追兵。
        out.add(route("freight_high_bay", "蓝仓截货", Kind.SECURITY,
                node(-2106, 0, -314, 14, Mode.CROSSFIRE),
                node(-2156, 0, -295, 8, Mode.SEARCH),
                node(-2106, 0, -366, 14, Mode.HOLD),
                node(-2125, 0, -446, 9, Mode.RELAY),
                node(-2090, 0, -522, 13, Mode.SWARM),
                node(-2106, 0, -620, 16, Mode.SIEGE)));

        // 从西场北沿钻进箱列，循吊具找到检修位。东场南口另有一股近敌。
        // 两台龙门吊正下方始终空出整排，东吊悬箱下留给终场，箱列两头都能回切。
        out.add(route("freight_twin_gantries", "双吊接驳", Kind.CARGO,
                node(-2138, 0, -198, 14, Mode.CROSSFIRE),
                node(-2120, 0, -131, 9, Mode.SEARCH),
                node(-2150, 0, -76, 10, Mode.RELAY),
                node(-2072, 0, -18, 14, Mode.SWARM),
                node(-2064, 0, -90, 16, Mode.SIEGE)));

        // 从车库南口突破两列举升架，北端楼梯的第一处平台通往值班席。
        // 可从北门绕到西边箱场，贴东侧箱缝搜寻，最后在箱列中段的横向空档迎战。
        out.add(route("freight_tug_dispatch", "牵引车出库", Kind.MAINTENANCE,
                node(-2044, 0, 222, 14, Mode.SWARM),
                node(-2044, 0, 151, 13, Mode.HOLD),
                node(-2036, 6, 101, 9, Mode.RELAY),
                node(-2120, 0, 120, 9, Mode.SEARCH),
                node(-2138, 0, 172, 16, Mode.ELITE)));

        // 轮架厅从东面开打，两侧楼梯都通控制室。西侧绕车列近战，南墙工台背后可搜查。
        // 两厅相对的小门通向喷口架。守住北排架前，再从西吊钩下折回拖车与喷口之间。
        out.add(route("freight_twin_shops", "轮架与喷口", Kind.MAINTENANCE,
                node(-2067, 0, 454, 13, Mode.CROSSFIRE),
                node(-2108, 12, 405, 9, Mode.RELAY),
                node(-2144, 0, 476, 14, Mode.SWARM),
                node(-2090, 0, 534, 9, Mode.SEARCH),
                node(-2118, 0, 598, 13, Mode.HOLD),
                node(-2144, 0, 648, 9, Mode.RELAY),
                node(-2085, 0, 633, 17, Mode.ELITE)));

        // 南仓先守货车侧的中央装卸口。西侧辊道通向北端开阔区，沿东架背面能绕回门厅。
        // 南段横巷有近敌，最后从两道黄线之间压到末排辊道，挡住两波反扑。
        out.add(route("freight_last_load", "南仓末班货", Kind.CARGO,
                node(-2153, 0, 960, 14, Mode.HOLD),
                node(-2125, 0, 940, 9, Mode.RELAY),
                node(-2106, 0, 844, 15, Mode.CROSSFIRE),
                node(-2082, 0, 924, 8, Mode.SEARCH),
                node(-2089, 0, 1008, 12, Mode.SWARM),
                node(-2106, 0, 1080, 16, Mode.SIEGE)));
    }
}
