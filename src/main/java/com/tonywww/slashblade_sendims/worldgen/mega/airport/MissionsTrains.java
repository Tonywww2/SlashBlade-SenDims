package com.tonywww.slashblade_sendims.worldgen.mega.airport;

import java.util.List;

import static com.tonywww.slashblade_sendims.worldgen.mega.airport.FlightRoute.*;

final class MissionsTrains {
    static void add(List<FlightRoute> out) {
        // T1：下梯遇袭。夹层调度台、折门前场和废车背后的月相墙可分头查探，守过白框再进风机房。
        out.add(route("rail_t1_shutters", "西站末班车", Kind.PASSENGER,
                node(-482, -12, -568, 11, Mode.SWARM),
                node(-491, -6, -600, 9, Mode.RELAY),
                node(-482, -12, -668, 12, Mode.CROSSFIRE),
                node(-448, -12, -632, 10, Mode.SEARCH),
                node(-465, -12, -505, 8, Mode.HOLD),
                node(-451, -12, -416, 12, Mode.ELITE)));

        // 西线北段：绕过立管迎击，换侧钻到避让室玻璃隔屏后搜寻。中点从北门切入内侧管间。
        out.add(route("rail_west_intake", "蓝线遗物", Kind.MAINTENANCE,
                node(-488, -12, -171, 11, Mode.CROSSFIRE),
                node(-475, -12, -43, 8, Mode.HOLD),
                node(-450, -12, 55, 10, Mode.SEARCH),
                node(-465, -12, 143, 9, Mode.SWARM),
                node(-451, -12, 280, 11, Mode.ELITE)));

        // 西线南段：从值守间逆行，借两道伸缩缝辨认伏击位置。检修剥落的立管后转向对面的双叶轮。
        out.add(route("rail_west_exhaust", "逆风检修", Kind.MAINTENANCE,
                node(-489, -12, 783, 11, Mode.HOLD),
                node(-475, -12, 623, 8, Mode.SWARM),
                node(-456, -12, 536, 10, Mode.RELAY),
                node(-465, -12, 443, 9, Mode.CROSSFIRE),
                node(-489, -12, 302, 12, Mode.SIEGE)));

        // S1：站台柱列分割射界。绕车挡查圆闸，向上回调度间或从候车座后绕到封闭柜台内侧。
        out.add(route("rail_s1_airlock", "西厅圆闸", Kind.SECURITY,
                node(-482, -12, 1222, 11, Mode.CROSSFIRE),
                node(-460, -12, 1259, 10, Mode.SWARM),
                node(-491, -6, 1189, 9, Mode.RELAY),
                node(-492, -12, 1158, 9, Mode.SEARCH),
                node(-465, -12, 1095, 8, Mode.HOLD),
                node(-451, -12, 1022, 12, Mode.SIEGE)));

        // T2：过夹层桥从月相墙一侧下梯。守住车头外的空场，绕回候车亭找失物，沿白框出站。
        out.add(route("rail_t2_lost_property", "东站失物", Kind.PASSENGER,
                node(447, -12, -611, 11, Mode.CROSSFIRE),
                node(447, -12, -664, 10, Mode.HOLD),
                node(492, -12, -630, 8, Mode.SEARCH),
                node(483, -12, -568, 10, Mode.SWARM),
                node(465, -12, -481, 8, Mode.RELAY),
                node(451, -12, -432, 12, Mode.SIEGE)));

        // 东线北段：两处接线点都在外侧道，夹在其间的值守间却在内侧。折回外侧风机房应对两波。
        out.add(route("rail_east_feed", "青线复电", Kind.POWER,
                node(489, -12, -199, 11, Mode.SWARM),
                node(475, -12, -37, 8, Mode.RELAY),
                node(450, -12, 63, 11, Mode.HOLD),
                node(475, -12, 143, 8, Mode.RELAY),
                node(489, -12, 288, 12, Mode.SIEGE)));

        // 东线南段：从长窗旁撤出，检修后换侧。立管遮住近敌，守过直道再从锈色框架旁进南门。
        out.add(route("rail_east_watch", "东线夜巡", Kind.SECURITY,
                node(489, -12, 780, 11, Mode.CROSSFIRE),
                node(475, -12, 624, 8, Mode.RELAY),
                node(451, -12, 549, 11, Mode.SWARM),
                node(465, -12, 444, 8, Mode.HOLD),
                node(451, -12, 310, 11, Mode.ELITE)));

        // S2：沿旧车背面突围。原梯回桥能进调度间南隔屏后，另一段梯通往北端守点和浅蓝门框。
        out.add(route("rail_s2_dispatch", "东厅交班", Kind.PASSENGER,
                node(447, -12, 1186, 10, Mode.SWARM),
                node(447, -12, 1238, 11, Mode.CROSSFIRE),
                node(491, -6, 1216, 9, Mode.SEARCH),
                node(482, -12, 1123, 12, Mode.HOLD),
                node(465, -12, 1077, 9, Mode.RELAY),
                node(451, -12, 1008, 12, Mode.ELITE)));
    }
}
