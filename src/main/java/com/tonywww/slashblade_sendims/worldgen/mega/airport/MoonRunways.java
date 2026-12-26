package com.tonywww.slashblade_sendims.worldgen.mega.airport;

import static com.tonywww.slashblade_sendims.worldgen.mega.airport.PortBlock.*;

/**
 * Five parallel flight lines. Lengths, widths and pair offsets use metre units;
 * no runway numerals, lit signs or guide text. Rapid exits meet the inner parallel.
 */
final class MoonRunways {
    private record Strip(int axis,int north,int length,int width,int taxiA,int taxiB) {}
    // West pair, east pair, and the separate test runway. The last threshold is
    // displaced 1,600 m south of the fourth. West strips share a southern end.
    private static final Strip[] STRIPS={
        new Strip(-1590,-1600,3400,60,-1810,-1350),
        new Strip(-1130,-2200,4000,60,-1350,-900),
        new Strip(1130,-2000,3800,60,900,1350),
        new Strip(1570,-2000,3800,60,1350,1780),
        new Strip(3320,0,3400,45,3100,3530)
    };

    private MoonRunways() {}
    static void draw(PortTile t) {
        // Grade individual safety strips instead of bulldozing all the land between them.
        for(Strip r:STRIPS) {
            int start=r.north,end=start+r.length-1;
            if(!t.near(r.taxiA-134,start-368,r.taxiB+134,end+368))continue;
            MoonField.bench(t,r.axis-75,start-57,r.axis+75,end+57,91);
            MoonField.bench(t,r.axis-24,start-286,r.axis+24,start,76);
            MoonField.bench(t,r.axis-24,end,r.axis+24,Math.min(MoonField.SOUTH-70,end+286),76);
            MoonField.bench(t,r.taxiA-30,start-4,r.taxiA+30,end+4,86);
            MoonField.bench(t,r.taxiB-30,start-4,r.taxiB+30,end+4,86);
            for(int i=0;i<6;i++){
                int z=start+crossing(r,i);
                MoonField.bench(t,r.taxiA,z-26,r.taxiB,z+26,76);
            }
        }
        if(t.near(-1000,-1760,1000,1810)) {
            for(int s=-1;s<=1;s+=2){
                MoonField.bench(t,785*s-145,-1645,785*s+145,1716,58);
            }
            MoonField.bench(t,-900,1660,900,1716,66);
            for(int s=-1;s<=1;s+=2) {
                northSouth(t,795*s,-1635,1700);
                for(int z=-1320;z<=1640;z+=240){
                    eastWest(t,735*s,900*s,z);
                    turn(t,795*s,z);
                }
                eastWest(t,164*s,900*s,448);
            }
        }
        // A cross-field alignment passes behind each end of the occupied apron.
        // Landside traffic enters below the northern crossing.
        for(int z : NORTH_LINKS) {
            if(!t.near(-928,z-28,928,z+28))continue;
            eastWest(t,-900,900,z);
            for(int s=-1;s<=1;s+=2) {
                turn(t,795*s,z);turn(t,900*s,z);
            }
        }
        underpass(t);
        for(Strip r:STRIPS) {
            int start=r.north,end=r.north+r.length-1;
            if(!t.near(r.taxiA-20,start-302,r.taxiB+20,end+302))continue;
            northSouth(t,r.taxiA,start,end);
            northSouth(t,r.taxiB,start,end);
        }
        // At-grade runway crossings are airside taxiways only, with hold bars on both sides.
        for(Strip r:STRIPS) {
            if(!t.near(r.taxiA-28,r.north-28,r.taxiB+28,r.north+r.length+28))continue;
            int end=r.north+r.length-1;
            for(int i=0;i<6;i++){
                int z=r.north+crossing(r,i);
                eastWest(t,r.taxiA,r.taxiB,z);
                turn(t,r.taxiA,z);turn(t,r.taxiB,z);
                for(int side=-1;side<=1;side+=2){
                    int x=r.axis+side*93;
                    if(!t.near(x-4,z-13,x+4,z+13))continue;
                    t.pad(x,z-12,x+1,z+12,YELLOW);
                    for(int j=-12;j<=12;j+=4)t.pad(x-3*side,z+j,x-3*side,z+j+1,MARK);
                    t.set(x,0,z-12,AMBER);t.set(x,0,z+12,AMBER);
                }
            }
            for(int s=-1;s<=1;s+=2){
                int taxi=s<0?r.taxiA:r.taxiB;
                // Two exits per landing direction, between the right-angle links.
                // Even on the short strips, opposing exits never form a scissors crossing.
                for(int k=1;k<=2;k++) {
                    int station=crossing(r,k)+(s<0?51:86);
                    rapid(t,r.axis,r.north+station,taxi,1);
                    rapid(t,r.axis,end-station,taxi,-1);
                }
            }
        }
        // Cargo and test-flight access. No aircraft must taxi through a working gate.
        eastWest(t,-1940,-1810,-900);eastWest(t,-1940,-1810,960);
        eastWest(t,1780,2000,-1200);eastWest(t,1780,2000,1200);
        eastWest(t,2960,3100,550);
        northSouth(t,1780,1799,2404);
        eastWest(t,1780,2000,2404);
        turn(t,1780,2404);
        // Markings are applied last: no overlapping turnout may erase a runway surface.
        for(Strip r:STRIPS)runway(t,r);
    }

    private static int crossing(Strip r,int index) {
        return switch(index) {
            case 0 -> 35;
            case 1 -> r.length/5;
            case 2 -> r.length/3;
            case 3 -> r.length-1-r.length/3;
            case 4 -> r.length-1-r.length/5;
            default -> r.length-36;
        };
    }
    private static final int[] NORTH_LINKS={-1620,-1500,1692};

    private static void runway(PortTile t,Strip r) {
        int x0=r.axis-r.width/2,x1=x0+r.width-1,start=r.north,end=start+r.length-1;
        if(!t.near(x0-26,start-300,x1+26,end+300))return;
        // Narrow concrete shoulders, with the actual asphalt rectangle exactly 60/45 x length.
        for(int x=Math.max(t.x0,x0-9);x<=Math.min(t.x1,x1+9);x++){
            int u=x-x0;
            int border=Math.min(u,r.width-1-u);
            int center=Math.abs(u*2-r.width+1)/2;
            for(int z=Math.max(t.z0,start);z<=Math.min(t.z1,end);z++){
                int v=z-start;
                int d=Math.min(v,end-z);
                if(border<0) {
                    if(t.get(x,0,z)==null)t.set(x,0,z,border==-9?MOON_TILE:ROCK);
                    continue;
                }
                PortBlock color=GRAY;
                if(border==0)color=(v%48)==0?LAMP:EDGE;
                else if(d<=1)color=border%6==0?AMBER:WHITE;
                else if(d>=7&&d<40&&border>=4&&center>=3&&(border-4)%5<3)color=WHITE;
                else if(d>=275&&d<=320&&center>=9&&center<16)color=WHITE;
                else if(center>=9&&center<=18&&d>100&&d<920&&d%150<=22
                        &&(center-9)%4<2&&(center-9)/4<3-(d/300))color=EDGE;
                else if(center==0&&d>70&&v%30==0)color=d<510?AMBER:LAMP;
                else if(center==0&&d>70&&v%60<31)color=WHITE;
                // Repeated tyre wear along the landing tracks. Variation is stable across chunks.
                else if(d<1080&&d>200&&(center==4||center==5||center==7)
                        &&(t.pattern(x,z>>3)&31)<(d<630?19:6))color=BLACK;
                t.set(x,0,z,color);
            }
        }
        // Low, flush approach lighting. Keep the clearway empty both above and beyond the strips.
        for(int sign=-1;sign<=1;sign+=2) {
            int tip=sign<0?start:end;
            for(int i=1;i<=14;i++) {
                int spacing=end>3200&&sign>0?12:20;
                int z=tip+spacing*i*sign;
                if(z>MoonField.SOUTH-70||z<MoonField.NORTH+70||z<t.z0||z>t.z1)continue;
                int w=i==8?18:i%4==0?8:2;
                t.pad(r.axis-w,z,r.axis+w,z,GRAY);
                for(int dx=-w;dx<=w;dx+=2)t.set(r.axis+dx,0,z,i<4?AMBER:LAMP);
            }
        }
    }
    private static void northSouth(PortTile t,int x,int a,int b) {
        if(!t.near(x-12,a,x+12,b))return;
        t.pad(x-12,a,x+12,b,TILE);
        t.pad(x-12,a,x-12,b,EDGE);t.pad(x+12,a,x+12,b,EDGE);t.pad(x,a,x,b,MARK);
        for(int z=Math.max(a,t.z0);z<=Math.min(b,t.z1);z++)if((z&31)==0){
            t.set(x-12,0,z,BLUE_LAMP);t.set(x+12,0,z,BLUE_LAMP);
        }
    }
    private static void eastWest(PortTile t,int a,int b,int z) {
        if(!t.near(a,z-12,b,z+12))return;
        t.pad(a,z-12,b,z+12,TILE);
        t.pad(a,z-12,b,z-12,EDGE);t.pad(a,z+12,b,z+12,EDGE);t.pad(a,z,b,z,MARK);
        for(int x=Math.max(Math.min(a,b),t.x0);x<=Math.min(Math.max(a,b),t.x1);x++)if((x&31)==0){
            t.set(x,0,z-12,BLUE_LAMP);t.set(x,0,z+12,BLUE_LAMP);
        }
    }
    private static void turn(PortTile t,int cx,int cz) {
        if(!t.near(cx-28,cz-28,cx+28,cz+28))return;
        for(int x=Math.max(t.x0,cx-28);x<=Math.min(t.x1,cx+28);x++)
            for(int z=Math.max(t.z0,cz-28);z<=Math.min(t.z1,cz+28);z++) {
                int a=28-Math.abs(x-cx),b=28-Math.abs(z-cz),d=a*a+b*b;
                if(d>=16*16&&d<=28*28+25)t.set(x,0,z,d>=27*27?MARK:TILE);
                if(x==cx||z==cz)t.set(x,0,z,MARK);
            }
    }
    private static void rapid(PortTile t,int cx,int sz,int tx,int sign) {
        int w=Math.abs(tx-cx);
        if(!t.near(cx,sz-sign*168,tx,sz+sign*(w*5/3+188)))return;
        for(int x=Math.max(t.x0,Math.min(cx,tx));x<=Math.min(t.x1,Math.max(cx,tx));x++){
            int u=Math.abs(x-cx);
            int bend=Math.max(0,39-w+u);
            int z0=sz+sign*(u*5/3+bend*bend/46);
            int radius=24+bend/3;
            for(int z=Math.max(z0-radius-125,t.z0);z<=Math.min(z0+radius+125,t.z1);z++) {
                int d=Math.max(0,Math.abs(z-z0)-radius-8);
                int a=128-d*128/118;
                t.verge(x,z,(a*a*(384-2*a)+8192)>>14);
            }
            int from=Math.max(z0-radius,t.z0),to=Math.min(z0+radius,t.z1);
            for(int z=from;z<=to;z++) {
                int d=Math.abs(z-z0);
                if(w-u<=11&&d>0)continue;
                PortBlock mat=d==0?MARK:d==radius?EDGE:TILE;
                if(u==93||u==94)mat=d>=radius-1?AMBER:YELLOW;
                t.set(x,0,z,mat);
            }
        }
    }

    // Paired passenger approach roads dip beneath both cross-field taxiways.
    // Only the road ramps and tunnel interior are excavated.
    private static void underpass(PortTile t) {
        if(!t.near(-40,-1664,40,-1456))return;
        for(int s=-1;s<=1;s+=2){
            int x=30*s;
            for(int z=Math.max(-1664,t.z0);z<=Math.min(t.z1,-1456);z++){
                int a=Math.min(z+1664,-1456-z);
                int y=-Math.min(10,a/3);
                t.box(x-7,y-1,z,x+7,y-1,z,MOON_BRICK);
                t.box(x-7,y,z,x+7,y,z,GRAY);
                if(Math.floorMod(z,16)<6){t.set(x-2,y,z,EDGE);t.set(x+2,y,z,EDGE);}
                t.set(x-7,y,z,WHITE);t.set(x+7,y,z,WHITE);
                int roof=a>=30?-2:0;
                if(y<roof)t.box(x-7,y+1,z,x+7,roof,z,AIR);
                if(y<0){
                    t.box(x-8,y,z,x-8,roof,z,MOON_BRICK);
                    t.box(x+8,y,z,x+8,roof,z,MOON_BRICK);
                }
                if(a>=30){
                    t.box(x-8,-1,z,x+8,-1,z,SMOOTH);
                    if((z&15)==0)t.set(x,-1,z,LAMP);
                }
            }
        }
    }
}
