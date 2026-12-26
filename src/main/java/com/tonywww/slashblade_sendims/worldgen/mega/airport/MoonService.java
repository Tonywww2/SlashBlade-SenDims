package com.tonywww.slashblade_sendims.worldgen.mega.airport;

import static com.tonywww.slashblade_sendims.worldgen.mega.airport.PortBlock.*;

/** Passenger forecourt and service connections. All airside crossings are grade separated. */
final class MoonService {
    private MoonService() {}

    static void build(PortTile t) {
        if(t.near(-70,1205,70,2049)){
            if(t.z0<1350)forecourt(t);
            if(t.z1>=1310)avenue(t,1310,2049);
        }
        if(t.near(-70,3421,70,MoonField.SOUTH))avenue(t,3421,MoonField.SOUTH);
        if(t.near(-70,MoonField.NORTH,70,MoonField.NORTH+70))junctions(t,MoonField.NORTH+58);
        if(t.near(-70,MoonField.SOUTH-70,70,MoonField.SOUTH))junctions(t,MoonField.SOUTH-58);
        if(t.near(MoonField.WEST,2561,-2231,2579))cross(t,MoonField.WEST+54,-2231);
        if(t.near(2941,2561,MoonField.EAST,2579))cross(t,2941,MoonField.EAST-54);
    }

    private static void junctions(PortTile t,int z) {
        for(int s=-1;s<=1;s+=2){
            t.pad(24*s,z-4,53*s,z+4,GRAY);
            t.pad(37*s,z-4,53*s,z-4,EDGE);
            t.pad(37*s,z+4,53*s,z+4,EDGE);
            t.pad(40*s,z-3,40*s,z+3,WHITE);
        }
    }

    /** The vehicle lanes and the pedestrian gallery descend together below the southern taxiway. */
    private static void avenue(PortTile t,int a,int b) {
        for(int z=Math.max(a,t.z0);z<=Math.min(b,t.z1);z++) {
            int d=55-Math.abs(z-1692);
            int y=-Math.min(10,Math.max(0,d/3));
            if(d>0){
                for(int x=-30;x<=30;x+=30) {
                    int w=x==0?5:7;
                    cut(t,x-w,z,x+w,z,y,d>=30,false);
                }
            }
            t.box(-5,y,z,5,y,z,SMOOTH);
            t.set(-4,y,z,(z&31)==0?BLUE_LAMP:CYAN);
            t.set(4,y,z,CYAN);
            for(int s=-1;s<=1;s+=2) {
                int x=30*s;
                t.box(x-7,y,z,x+7,y,z,GRAY);
                t.set(x-7,y,z,WHITE);t.set(x+7,y,z,WHITE);
                if((z&15)<6){t.set(x-2,y,z,WHITE);t.set(x+2,y,z,WHITE);}
                if(z>=1360&&z<3520&&z%40==0&&d< -12){
                    t.box(x+10*s,1,z,x+10*s,7,z,PIPE);
                    t.box(x+10*s,8,z,x+5*s,8,z,XPIPE);
                    t.set(x+5*s,7,z,AMBER);
                }
            }
        }
    }

    /** The east arm crosses both taxiways and the 45 m trial strip in one tunnel. */
    private static void cross(PortTile t,int a,int b) {
        for(int x=Math.max(a,t.x0);x<=Math.min(b,t.x1);x++){
            int d=Math.min(x-3030,3600-x);
            int y=-Math.min(10,Math.max(0,d/3));
            if(d>0)cut(t,x,2563,x,2577,y,d>=30,true);
            t.box(x,y,2563,x,y,2577,GRAY);
            t.set(x,y,2563,WHITE);t.set(x,y,2577,WHITE);
            if((x&15)<6)t.set(x,y,2570,WHITE);
        }
    }

    private static void cut(PortTile t,int x,int z,int xx,int zz,int y,boolean roof,boolean across) {
        int sideX=across?0:1,sideZ=across?1:0;
        t.box(x,y-1,z,xx,y-1,zz,MOON_BRICK);
        int ceiling=roof?-2:0;
        if(y<ceiling){
            t.box(x,y+1,z,xx,ceiling,zz,AIR);
            t.box(x-sideX,y,z-sideZ,x-sideX,ceiling,z-sideZ,MOON_BRICK);
            t.box(xx+sideX,y,zz+sideZ,xx+sideX,ceiling,zz+sideZ,MOON_BRICK);
        }
        if(roof){
            t.box(x-sideX,-1,z-sideZ,xx+sideX,-1,zz+sideZ,SMOOTH);
            if(((across?x:z)&15)==0)t.set((x+xx)>>1,-1,(z+zz)>>1,LAMP);
        }
    }

    private static void forecourt(PortTile t) {
        // A drop-off loop below the observatory, with a separate central footway.
        if(t.near(-42,1269,42,1309)){
            for(int x=Math.max(-42,t.x0);x<=Math.min(42,t.x1);x++)
                for(int z=Math.max(1269,t.z0);z<=Math.min(1309,t.z1);z++){
                    int d2=x*x+(1310-z)*(1310-z);
                    if(d2<22*22||d2>38*38)continue;
                    int d=(int)Math.round(Math.sqrt(d2));
                    t.set(x,0,z,d<=23||d>=37||((d==28||d==32)&&((x+z)&15)<6)?WHITE:GRAY);
                }
            // Flush zebra crossing with inset lamps. No path crosses a runway.
            for(int z=1271;z<=1289;z++){
                t.pad(-5,z,5,z,(z&1)==0?SMOOTH:GRAY);
                if(z%4==0){t.set(-6,0,z,AMBER);t.set(6,0,z,AMBER);}
            }
        }
        t.pad(-5,1290,5,1309,SMOOTH);
        if(t.z0>1270)return;
        t.pad(-28,1225,28,1266,TILE);
        t.pad(-6,1225,6,1270,SMOOTH);
        for(int s=-1;s<=1;s+=2) {
            int h=10*s;
            t.box(h-4,6,1218,h+4,6,1231,SMOOTH);
            t.box(h-3,7,1213,h+3,10,1225,AIR);
            t.box(h-4,11,1224,h+4,11,1225,STEEL);
            t.box(h-2,10,1225,h+2,10,1225,BLUE_LAMP);
            for(int i=0;i<6;i++) {
                int z=1232+i,y=6-i;
                t.box(h-3,0,z,h+3,y-1,z,MOON_TILE);
                t.box(h-3,y,z,h+3,y,z,UP_N);
                for(int side=-1;side<=1;side+=2){
                    int v=h+4*side;
                    t.box(v,0,z,v,y,z,METAL);
                    t.set(v,y+1,z,AZURE);
                }
            }
            for(int j=-1;j<=1;j+=2){
                int x=h+j*4;
                t.box(x,0,1225,x,5,1231,MOON_BRICK);
                t.box(x,7,1225,x,7,1231,AZURE);
            }
            t.pad(h,1238,h,1258,CYAN);t.pad(0,1258,h,1258,CYAN);
            t.box(21*s,1,1241,21*s,1,1255,s>0?UP_W:UP_E);
            t.box(22*s,1,1241,22*s,2,1255,WOOD);
            for(int j=0;j<3;j++){
                int z=1229+j*16;
                t.box(18*s,1,z,18*s,9,z,PIPE);
                for(int i=0;i<5;i++)t.box((18-i)*s,8+i,z,(18+i)*s,8+i,z,STEEL);
                t.box(10*s,11,z,25*s,11,z,XPIPE);
                t.box(11*s,10,z,14*s,10,z,LAMP);
            }
        }
        for(int x=Math.max(t.x0,-30);x<=Math.min(t.x1,30);x++){
            int e=Math.abs(x),y=12+((e-17)*(e-17))/76;
            t.box(x,y,1225,x,y,1266,e%6==0||e==30?WHITE:e<9?FROST:LIGHT);
            t.box(x,y-1,1266,x,y,1266,e%5==0?BLUE_LAMP:STEEL);
        }
    }
}
