package com.tonywww.slashblade_sendims.worldgen.mega.airport;

import java.util.Arrays;

/**
 * One 16x16 window into the lunar airport plan. All coordinates are relative to its
 * interchange, all ranges are inclusive. No adjacent chunk data is read, even for curves.
 */
final class PortTile {
    static final int MIN=-32, MAX=111, STRIDE=MAX-MIN+1;
    int x0,x1,z0,z1;
    long seed;
    private final byte[] data=new byte[256 * STRIDE];
    private final short[] lows=new short[256], highs=new short[256];
    private final byte[] apron=new byte[256];

    void begin(int x,int z,long seed) {
        this.x0=x;this.z0=z;this.x1=x+15;this.z1=z+15;this.seed=seed;
        Arrays.fill(data,(byte)0);
        Arrays.fill(lows,(short)(MAX+1));
        Arrays.fill(highs,(short)(MIN-1));
        Arrays.fill(apron,(byte)0);
    }
    boolean near(int x,int z,int xx,int zz) {
        return Math.min(x,xx)<=x1&&Math.max(x,xx)>=x0&&Math.min(z,zz)<=z1&&Math.max(z,zz)>=z0;
    }
    static int index(int dx,int dz) { return dx*16+dz; }
    int low(int index) {return lows[index];}
    int high(int index) {return highs[index];}
    int margin(int index){return Byte.toUnsignedInt(apron[index]);}

    /** Grade level at strength 128, keep natural ground at 0. No terrain edits outside the verge. */
    void verge(int x,int z,int strength) {
        if((x-x0|z-z0)>>>4!=0)return;
        int i=index(x-x0,z-z0);
        if(strength>margin(i))apron[i]=(byte)Math.min(128,strength);
    }
    private void extend(int i,int y,int h) {
        if(y<lows[i])lows[i]=(short)y;
        if(h>highs[i])highs[i]=(short)h;
        if(y<=0&&h>=0)apron[i]=(byte)128;
    }
    PortBlock at(int i,int y) {
        int k=data[i*STRIDE+y-MIN]&255;
        return k==0?null:PortBlock.PALETTE[k-1];
    }
    PortBlock get(int x,int y,int z) {
        if((x-x0|z-z0)>>>4!=0||y<MIN||y>MAX)return null;
        return at(index(x-x0,z-z0),y);
    }
    void set(int x,int y,int z,PortBlock b) {
        if((x-x0|z-z0)>>>4!=0||y<MIN||y>MAX)return;
        int i=index(x-x0,z-z0);
        data[i*STRIDE+y-MIN]=(byte)(b.ordinal()+1);
        extend(i,y,y);
    }
    void pad(int x,int z,int xx,int zz,PortBlock b) {box(x,0,z,xx,0,zz,b);}
    void box(int x,int y,int z,int xx,int yy,int zz,PortBlock b) {
        int a=Math.max(x0,Math.min(x,xx)),h=Math.min(x1,Math.max(x,xx));
        if(a>h)return;
        int c=Math.max(z0,Math.min(z,zz)),j=Math.min(z1,Math.max(z,zz));
        if(c>j)return;
        int d=Math.max(MIN,Math.min(y,yy)),e=Math.min(MAX,Math.max(y,yy));
        if(d>e)return;
        byte v=(byte)(b.ordinal()+1);
        for(int u=a;u<=h;u++)for(int w=c;w<=j;w++) {
            int i=index(u-x0,w-z0),p=i*STRIDE+d-MIN;
            if(e==d)data[p]=v;
            else Arrays.fill(data,p,p+e-d+1,v);
            extend(i,d,e);
        }
    }

    /** Uniform weathering within a field, independent of traversal and worldgen thread scheduling. */
    int pattern(int x,int z) {
        long s=seed^x*341873128712L^z*132897987541L;
        s=(s^(s>>>30))*0xbf58476d1ce4e5b9L;s=(s^(s>>>27))*0x94d049bb133111ebL;
        return (int)(s^(s>>>31));
    }
}
