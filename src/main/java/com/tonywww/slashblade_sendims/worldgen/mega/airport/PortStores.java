package com.tonywww.slashblade_sendims.worldgen.mega.airport;

import com.tonywww.slashblade_sendims.worldgen.mega.airport.FlightRoute.Kind;
import com.tonywww.slashblade_sendims.worldgen.mega.airport.FlightRoute.Node;
import com.tonywww.slashblade_sendims.worldgen.mega.airport.FlightRoute.Point;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static com.tonywww.slashblade_sendims.worldgen.mega.airport.PortBlock.*;

/** Physical luggage and stores. Geometry, including the direction of the opening,
 * is resolved against the finished tile. Neither a neighbour nor the hub is read. */
final class PortStores {
    private PortStores() {}
    static final int[] DX={0,1,0,-1}, DZ={-1,0,1,0};
    private static final int WIDTH=401, ROWS=391;

    record Request(int x,int y,int z,Kind kind,int grade,Point point,int index) {}
    record Chest(Request site,int x,int z,int facing) {}
    interface Sink { void place(Chest chest); }

    // Anchors are chunk centres. The first tile spans x=-2408..-2393 and z=-2600..-2585.
    private static int address(int x,int z) {
        return ((x+2408)>>4)+WIDTH*((z+2600)>>4);
    }

    static final class Listing {
        private final List<Request> requests=new ArrayList<>();
        void cache(int x,int y,int z,Kind kind,int grade) {
            if(grade<1||grade>3)throw new IllegalArgumentException("Manifest grade "+grade);
            requests.add(new Request(x,y,z,kind,grade,null,0));
        }

        private void encounter(Point point,int... grades) {
            Node q=point.node();
            for(int i=0;i<grades.length;i++) {
                int z=q.z();
                // Store the two maintenance kits at opposite ends of a narrow defence lane.
                if(railPassage(q.x(),q.y(),z)&&grades.length>1)z+=i==0?-5:5;
                requests.add(new Request(q.x(),q.y(),z,point.route().kind(),grades[i],point,i));
            }
        }

        private void register() {
            for(int c=0;FlightRoute.points(c).length>0;c++)for(Point point:FlightRoute.points(c)) {
                switch(point.node().mode()) {
                    case RELAY -> encounter(point,1);
                    case SEARCH,SWARM -> encounter(point,2);
                    case CROSSFIRE -> encounter(point,2,1);
                    case HOLD -> encounter(point,3,2);
                    case ELITE -> encounter(point,4,3,2);
                    case SIEGE -> encounter(point,5,4,3,2);
                }
            }
            StoresTerminals.add(this);
            StoresSatellites.add(this);
            StoresAircraft.add(this);
            StoresExchange.add(this);
            StoresWorks.add(this);
            StoresSouth.add(this);
            StoresWatch.add(this);
        }

        Request[][] freeze() {
            register();
            // Reserve the combat caches before distributing the remaining luggage.
            requests.sort(Comparator.comparingInt((Request p)->address(p.x,p.z))
                    .thenComparingInt(p->p.point==null?5:p.index)
                    .thenComparingInt(p->-p.grade));
            Request[][] cells=new Request[WIDTH*ROWS][];
            for(int a=0,b;a<requests.size();a=b) {
                Request first=requests.get(a);
                int cell=address(first.x,first.z);
                b=a+1;
                while(b<requests.size()&&address(requests.get(b).x,requests.get(b).z)==cell)b++;
                cells[cell]=requests.subList(a,b).toArray(Request[]::new);
            }
            return cells;
        }
    }
    private static final class Index {
        static final Request[][] CELLS=new Listing().freeze();
    }

    static void fit(PortTile t,Sink sink) {
        Request[] plans=Index.CELLS[address(t.x0,t.z0)];
        if(plans==null)return;
        Chest[] accepted=new Chest[plans.length];
        int count=0;
        for(Request p:plans) {
            Chest c=select(t,p,accepted,count);
            if(c==null)continue;
            accepted[count++]=c;
            sink.place(c);
        }
    }

    private static boolean railPassage(int x,int y,int z) {
        return y==-12&&z>=-520&&z<=1110&&Math.abs(Math.abs(x)-470)<=8;
    }

    private static boolean solid(PortBlock b){
        if(b==null)return false;
        return switch(b){
            case AIR,SLAB,TOP,BAR,RAIL_N,RAIL_E,UP_N,UP_E,UP_S,UP_W,
                 GLASS,FROST,AZURE,TINT,NIGHT,GOLD,AQUA,AMBER,LAMP,BLUE_LAMP -> false;
            default -> true;
        };
    }
    private static boolean empty(PortBlock b,int y){return b==AIR||b==null&&y>0;}
    private static boolean open(PortTile t,int x,int y,int z){
        return empty(t.get(x,y+1,z),y+1)&&empty(t.get(x,y+2,z),y+2);
    }
    private static boolean walk(PortTile t,int x,int y,int z){
        return solid(t.get(x,y,z))&&open(t,x,y,z);
    }

    private static Chest select(PortTile t,Request p,Chest[] placed,int count) {
        boolean encounter=p.point!=null;
        boolean quiet=encounter&&!p.point.node().mode().combat();
        int radius=encounter?Math.min(12,p.point.node().radius()):6;
        int best=Integer.MIN_VALUE, bx=0,bz=0,bd=0;
        int y=p.y;
        for(int x=Math.max(t.x0+1,p.x-radius);x<=Math.min(t.x1-1,p.x+radius);x++)
            for(int z=Math.max(t.z0+1,p.z-radius);z<=Math.min(t.z1-1,p.z+radius);z++){
                int dx=x-p.x,dz=z-(encounter?p.point.node().z():p.z),r2=dx*dx+dz*dz;
                if(railPassage(x,y,z)){
                    int track=Math.abs(Math.abs(x)-470);
                    if((track!=4&&track!=6)||Math.abs(x-p.x)>1)continue;
                    if(encounter&&p.z!=p.point.node().z()&&dz*(p.z-p.point.node().z())<=0)continue;
                }
                if(r2>radius*radius||encounter&&r2<(quiet?5:16)||Math.abs(x)<=120&&Math.abs(z)<=100)continue;
                if(!walk(t,x,y,z)||close(x,y,z,placed,count))continue;
                int mask=0,back=0;
                for(int d=0;d<4;d++){
                    int xx=x+DX[d],zz=z+DZ[d];
                    if(walk(t,xx,y,zz))mask|=1<<d;
                    else if(!empty(t.get(xx,y+1,zz),y+1))back|=1<<((d+2)&3);
                }
                // Leave at least two usable faces. Never fill a single-width aisle.
                if((mask&5)==0||(mask&10)==0)continue;
                int rank=(encounter?-Math.abs(r2-(radius*radius*2/3)):-r2*3);
                // Avoid luggage outside a window or on the other side of a fuselage.
                // Both dogleg tests remain inside this tile, including the anchor.
                if(linked(t,p,x,z,true)||linked(t,p,x,z,false))rank+=256;
                rank+=Integer.bitCount(mask)*3;
                for(int dir=0;dir<4;dir++){
                    if((mask&1<<dir)==0)continue;
                    int score=rank+((back&1<<dir)!=0?38:0)+(t.pattern(x+dir*239,z)&7);
                    if(score<=best)continue;
                    best=score;bx=x;bz=z;bd=dir;
                }
            }
        return best==Integer.MIN_VALUE?null:new Chest(p,bx,bz,bd);
    }

    private static boolean linked(PortTile t,Request p,int x,int z,boolean firstX) {
        int xx=p.x,zz=p.z;
        while(xx!=x||zz!=z) {
            if(zz==z||firstX&&xx!=x)xx+=Integer.signum(x-xx);
            else zz+=Integer.signum(z-zz);
            PortBlock floor=t.get(xx,p.y,zz);
            if(floor==null||floor==AIR||!open(t,xx,p.y,zz))return false;
        }
        return true;
    }

    private static boolean close(int x,int y,int z,Chest[] placed,int count) {
        // Don't steal a marker or the clear space for a swing, even on a nearby route.
        for(Point point:FlightRoute.nearby(x,z)){
            Node n=point.node();
            if(Math.abs(y-n.y())>2)continue;
            int dx=Math.abs(x-n.x()),dz=Math.abs(z-n.z());
            if(n.mode().combat()?Math.max(dx,dz)<=3:dx+dz<=2)return true;
        }
        for(int j=0;j<count;j++){
            Chest old=placed[j];
            int dx=x-old.x,dz=z-old.z;
            if(Math.abs(old.site.y-y)<3&&dx*dx+dz*dz<16)return true;
        }
        return false;
    }
}
