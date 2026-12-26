package com.tonywww.slashblade_sendims.worldgen.mega.airport;

import static com.tonywww.slashblade_sendims.worldgen.mega.airport.PortBlock.*;

/** One block per metre. North is -Z, with the airfield axis snapped to the block grid. */
final class MoonField {
    static final int WEST=-2400,EAST=3999,NORTH=-2600,SOUTH=3649;
    private MoonField() {}

    static void draw(PortTile t) {
        // The traffic envelope, rather than the entire rectangular property, is graded.
        // Spurs and approach lights don't flatten the distant lunar ridges.
        bench(t,-817,-1400,817,1666,78);
        bench(t,-817,-1646,817,-1476,65);
        bench(t,-2220,-1200,-1940,1300,72);
        bench(t,2000,-1770,2960,1590,96);
        // Narrow access spurs join the cargo, manufacturing and trial aprons.
        bench(t,-1960,-928,-1800,-872,74);
        bench(t,-1960,932,-1800,988,74);
        bench(t,1760,-1228,2010,-1172,74);
        bench(t,1760,1172,2010,1228,74);
        bench(t,2940,522,3130,578,64);
        bench(t,1750,1740,1830,2418,64);
        bench(t,1780,2376,2010,2432,66);
        bench(t,-54,NORTH,54,-1300,72);
        // A low verge underneath the south work area. Retain the two approach
        // corridors and the gaps between the smaller campuses as open regolith.
        if(t.z1>=1716) {
            bench(t,-58,1780,58,SOUTH,64);
            bench(t,-870,2140,870,3220,82);
            bench(t,-2190,2190,-1760,3050,72);
            bench(t,1790,2100,2870,3200,72);
            bench(t,WEST+52,2558,EAST-52,2582,74);
        }
        if(t.near(-742,-1368,742,1650))apron(t);
        if(t.near(-85,NORTH,85,-1369))approach(t);
        MoonRunways.draw(t);
        perimeter(t);
        if(t.near(-742,-1368,742,1650)){
            MoonInterchange.build(t);
            MoonTerminals.build(t);
            MoonSatellite.build(t);
            MoonApron.build(t);
            MoonTower.build(t);
            MoonAtrium.build(t);
            MoonPlaza.build(t);
            MoonTransit.build(t);
        }
        MoonIndustry.build(t);
        MoonSouth.build(t);
        MoonService.build(t);
        MoonWeathering.draw(t);
        FlightRoute.inlay(t);
    }

    static void bench(PortTile t,int left,int north,int right,int south,int slope) {
        if(!t.near(left-slope,north-slope,right+slope,south+slope))return;
        for(int x=t.x0;x<=t.x1;x++)for(int z=t.z0;z<=t.z1;z++){
            int dx=Math.max(Math.max(left-x,x-right),0),dz=Math.max(Math.max(north-z,z-south),0);
            int d=Math.max(dx,dz)+(Math.min(dx,dz)>>1);
            if(d>=slope)continue;
            int u=128-d*128/slope;
            // Smoothstep keeps the transition shallow near the edge as well as on the plateau.
            t.verge(x,z,(u*u*(384-2*u)+8192)>>14);
        }
    }

    private static void apron(PortTile t) {
        int lo=Math.max(-742,t.x0),hi=Math.min(742,t.x1);
        for(int x=lo;x<=hi;x++)for(int z=Math.max(-1368,t.z0);z<=Math.min(t.z1,1650);z++) {
            int u=Math.abs(x);
            int a=Math.floorDiv(x,12),b=Math.floorDiv(z,12);
            int p=t.pattern(a,b)&255;
            PortBlock tile=p<9?ROCK:p<22?MOON_TILE:TILE;
            if(u>545&&(Math.floorMod(x,12)==0||Math.floorMod(z,12)==0))tile=STONE;
            // Dual maintenance roads behind the aircraft stand limit. No passenger
            // bridges or parked fuselages extend this far out onto the movement area.
            if(u>=716&&u<=732) {
                tile=GRAY;
                if(u==716||u==732||u==724&&Math.floorMod(z,14)<5)tile=WHITE;
                if(u==732&&(z&63)==0)tile=BLUE_LAMP;
            }
            // Tactile intermodal spine from the transit station through the concourse.
            if(z>=-132&&z<170&&u<127) {
                tile=(u%30<2||Math.floorMod(z,30)<2)?MOON_BRICK:MOON_TILE;
                if(z<=-95&&u<=6||z>0&&u<=6||z>=-116&&z<=-106||u>=109&&u<=119&&z<0) {
                    tile=SMOOTH;
                    if(u==4||z==-114||z==-108||u==111||u==117)tile=CYAN;
                    if((u==5&&(z&15)==0)||(z==-111&&u%15==0)||(u==114&&z%15==0))tile=LAMP;
                }
            }
            if(u<=9&&z>=447&&z<=1088) {
                tile=u==8?SKY:SMOOTH;
                if(u==7&&z%18==0)tile=BLUE_LAMP;
            }
            t.set(x,0,z,tile);
        }
        // The open interchange has a continuous lit cross aisle in front of every
        // possible north-facing Jigsaw entrance. No rigid prop sits inside the dungeon.
        if(t.near(-126,-130,126,-98)){
            for(int x=-120;x<=120;x+=30){
                if(!t.near(x-1,-126,x+1,-121))continue;
                t.box(x-1,1,-126,x+1,1,-124,STEEL);
                t.box(x,2,-125,x,8,-125,PIPE);
                t.box(x,9,-125,x,9,-122,ZPIPE);
                t.box(x,8,-123,x,8,-122,LAMP);
                t.box(x-1,2,-125,x-1,2,-125,SKY);
            }
        }
        if(t.near(-742,120,742,780))southApron(t);
    }

    private static void southApron(PortTile t) {
        for(int s=-1;s<=1;s+=2){
            if(!t.near(s*152,120,s*711,780))continue;
            // Remote wide-body hardstands on both banks of the control tower.
            for(int i=0;i<6;i++){
                int x=s*(207+89*i);
                if(!t.near(x-44,152,x+44,742))continue;
                for(int dir=-1;dir<=1;dir+=2){
                    int z=448+dir*156;
                    t.pad(x-43,z,x+43,z+dir*108,SMOOTH);
                    t.pad(x-41,z,x+41,z,EDGE);
                    t.pad(x-41,z,x-41,z+dir*104,EDGE);
                    t.pad(x+41,z,x+41,z+dir*104,EDGE);
                    t.pad(x,z-dir*87,x,z+dir*78,MARK);
                    t.pad(x-6,z+dir*74,x+6,z+dir*74,MARK);
                    if((i&1)==0)serviceTrain(t,x+32,z+dir*81,dir);
                }
            }
        }
    }
    private static void serviceTrain(PortTile t,int x,int z,int dir) {
        t.box(x-1,1,z,x+1,2,z+dir*4,ORANGE);
        t.box(x-1,3,z,x+1,3,z+dir,AZURE);
        t.box(x-1,4,z,x+1,4,z+dir,SLAB);
        for(int i=1;i<=3;i++){
            int v=z+dir*(6*i+1);
            t.box(x,1,v-3,x,1,v+3,STEEL);
            t.box(x-1,1,v-2,x+1,1,v+2,DARK);
            t.box(x-1,2,v-1,x+1,3,v+1,i==3?CRATE:METAL);
            t.box(x-1,4,v-1,x+1,4,v+1,SLAB);
        }
    }
    private static void approach(PortTile t){
        for(int s=-1;s<=1;s+=2){
            int x=s*30;
            t.pad(x-7,NORTH,x+7,-1369,GRAY);
            for(int z=Math.max(t.z0,NORTH);z<=Math.min(t.z1,-1369);z++){
                t.set(x-7,0,z,WHITE);t.set(x+7,0,z,WHITE);
                if(Math.floorMod(z,16)<6){t.set(x-2,0,z,EDGE);t.set(x+2,0,z,EDGE);}
                if(Math.floorMod(z,40)==0&&(z< -1664||z> -1456)){
                    t.box(x+s*9,1,z,x+s*9,7,z,PIPE);
                    t.box(x+s*6,8,z,x+s*9,8,z,XPIPE);
                    t.set(x+s*6,7,z,AMBER);
                }
            }
        }
        if(t.near(-46,-2048,46,-1952)){
            t.pad(-45,-2048,45,-1952,TILE);
            for(int x=-42;x<=42;x+=14){
                t.box(x-1,1,-2004,x+1,8,-1996,STEEL);
                t.box(x-1,4,-2004,x+1,5,-1996,AZURE);
                t.box(x-1,1,-2007,x+1,2,-2005,YELLOW);
                t.set(x,7,-2005,AMBER);
            }
            t.box(-46,9,-2016,46,9,-1984,WHITE);
            t.box(-44,10,-2014,44,10,-1986,METAL);
            t.box(-45,9,-2016,45,9,-2016,CYAN);
        }
    }

    /** A narrow patrol road and intermittent perimeter fence, broken at the approach. */
    private static void perimeter(PortTile t){
        if(t.x0>WEST+128&&t.x1<EAST-128&&t.z0>NORTH+128&&t.z1<SOUTH-128)return;
        for(int x=t.x0;x<=t.x1;x++)for(int z=t.z0;z<=t.z1;z++){
            int a=Math.min(x-WEST,EAST-x),b=Math.min(z-NORTH,SOUTH-z);
            int d=Math.min(a,b);
            if(d<=0||d>=128)continue;
            if((z<NORTH+128||z>SOUTH-128)&&Math.abs(x)<52)continue;
            int coord=a<b?z:x;
            int grade=d<48?d*128/48:d<=68?128:(128-d)*128/60;
            t.verge(x,z,(grade*grade*(384-2*grade)+8192)>>14);
            if(d>=54&&d<=62)t.set(x,0,z,(d==54||d==62)?EDGE:GRAY);
            if(d==48&&Math.floorMod(coord,173)>7) {
                // Keep the northern and southern fence posts out of the clearways.
                if(b<a&&(Math.abs(Math.abs(x)-1350)<386||Math.abs(x-3320)<110))continue;
                t.set(x,0,z,MOON_BRICK);
                if((coord&7)==0) {
                    t.box(x,1,z,x,4,z,STEEL);
                    if((coord&63)==0)t.set(x,5,z,AMBER);
                } else t.box(x,1,z,x,3,z,GRATE);
            }
        }
    }
}
