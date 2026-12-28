package com.tonywww.slashblade_sendims.worldgen.mega.airport;

import com.tonywww.slashblade_sendims.worldgen.mega.airport.FlightRoute.Kind;
import com.tonywww.slashblade_sendims.worldgen.mega.airport.PortStores.Request;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.WeakHashMap;

/** Independent indoor posts derived from the manifest. Never open or fill a container. */
public record AirfieldPatrol(BlockPos floor, BlockPos chest, Kind kind) {
    public static final int RADIUS=8;
    private static final int FIT=6; // PortStores.select: maximum shift of a non-objective chest
    private static final int REACH=RADIUS+FIT+2;
    private static final int GAP=2*REACH;
    private static final Long2ObjectOpenHashMap<List<Request>> SITES=index();
    // Server thread only. Values hold no level, chunk, block entity or player.
    private static final WeakHashMap<LevelChunk,List<AirfieldPatrol>> POSTS=new WeakHashMap<>();

    private static Long2ObjectOpenHashMap<List<Request>> index(){
        List<Request> stores=new ArrayList<>();
        for(Request[] cell:new PortStores.Listing().freeze()){
            if(cell==null)continue;
            for(Request q:cell)if(q.point()==null&&candidate(q))stores.add(q);
        }
        // Prefer the principal stockroom. Adjacent cabinets must not each start a fight.
        stores.sort(Comparator.comparingInt(Request::grade).reversed());
        var cells=new Long2ObjectOpenHashMap<List<Request>>();
        for(Request q:stores){
            int x=(q.x()+8)>>4,z=(q.z()+8)>>4; // origin is the middle of a chunk
            if(separate(cells,q,x,z))
                cells.computeIfAbsent(ChunkPos.asLong(x,z),k -> new ArrayList<>()).add(q);
        }
        return cells;
    }

    private static boolean separate(Long2ObjectOpenHashMap<List<Request>> cells,Request q,int x,int z){
        for(int a=x-2;a<=x+2;a++)for(int b=z-2;b<=z+2;b++){
            var others=cells.get(ChunkPos.asLong(a,b));
            if(others==null)continue;
            for(Request other:others){
                int dx=q.x()-other.x(),dz=q.z()-other.z();
                if(Math.abs(q.y()-other.y())<=3&&dx*dx+dz*dz<=GAP*GAP)return false;
            }
        }
        return true;
    }

    private static boolean candidate(Request q){
        int u=Math.abs(q.x()),z=q.z();
        // Exclude the central Jigsaw. Underground use the side rooms, never the
        // track, the raised train floor or the through tunnel.
        if(u<=120+GAP&&Math.abs(z)<=100+GAP)return false;
        // The south manifest at +1 is on racks, conveyors and inspection islands.
        if(q.y()==1)return false;
        if(q.y()<0&&(q.y()==-11||Math.abs(u-470)<8+REACH))return false;
        if(q.y()>=0&&u<800&&z<1700){
            // MoonInterchange: only the station and the hotel, not kerbs, coach lanes,
            // multilevel roads or the bridges between the two buildings.
            if(u<216&&z<0&&!(u<=56&&z>=-864&&z<=-400)
                    &&!(u>=104&&u<=160&&Math.abs(z+600)<=76))return false;
            // Clear spans between terminals and the satellite transfer aisle.
            if((z<0&&u>353&&u<466)||(z>=800&&u<400&&Math.abs(z-1190)<=34&&u>31))return false;
            // Apron luggage also includes tugs and landing gear.
            if(q.y()==0&&(u>535||z>=800&&u<400))return false;
        }
        for(var p:FlightRoute.nearby(q.x(),z)){
            var n=p.node();
            int reach=n.radius()+REACH;
            if(Math.abs(n.y()-q.y())<=3&&Math.abs(n.x()-q.x())<=reach
                    &&Math.abs(n.z()-z)<=reach)return false;
        }
        return true;
    }

    /** At most four lookups per player scan. No chunk request on roads or runways. */
    public static List<AirfieldPatrol> in(ServerLevel level,ChunkPos hub,int cx,int cz,int floorY){
        var sites=SITES.get(ChunkPos.asLong(cx-hub.x,cz-hub.z));
        if(sites==null)return List.of();
        LevelChunk chunk=level.getChunkSource().getChunkNow(cx,cz);
        if(chunk==null)return List.of();
        var posts=POSTS.get(chunk);
        if(posts!=null)return posts;
        boolean sameDeck=false;
        for(Request q:sites)if(Math.abs(MoonAirport.DECK+q.y()-floorY)<=1){sameDeck=true;break;}
        if(!sameDeck)return List.of();

        // Reproduce one 16x16 tile in memory on first approach only. This is the pure
        // blueprint pass, including weathering and chest fitting, with no world writes.
        int x=hub.getMiddleBlockX(),z=hub.getMiddleBlockZ();
        PortTile t=new PortTile();
        t.begin((cx<<4)-x,(cz<<4)-z,level.getSeed()^hub.toLong());
        var result=new ArrayList<AirfieldPatrol>();
        MoonField.draw(t);
        PortStores.fit(t,c -> {
            Request q=c.site();
            if(!sites.contains(q)||!indoors(t,c.x(),q.y(),c.z()))return;
            int dx=PortStores.DX[c.facing()],dz=PortStores.DZ[c.facing()];
            BlockPos chest=new BlockPos(x+c.x(),MoonAirport.DECK+q.y()+1,z+c.z());
            // PortStores guarantees the first step. Prefer the next step too, so
            // wide crawlers can pass the centre without clipping the chest.
            int steps=aisle(t,c.x()+2*dx,q.y(),c.z()+2*dz)?2:1;
            BlockPos floor=chest.offset(steps*dx,-1,steps*dz);
            result.add(new AirfieldPatrol(floor,chest,q.kind()));
        });
        posts=List.copyOf(result);
        POSTS.put(chunk,posts);
        return posts;
    }

    private static boolean aisle(PortTile t,int x,int y,int z){
        PortBlock ground=t.get(x,y,z);
        if(ground==null)return false;
        switch(ground){
            case AIR,SLAB,BAR,RAIL_N,RAIL_E,UP_N,UP_E,UP_S,UP_W -> {return false;}
            default -> {}
        }
        for(int h=y+1;h<=y+3;h++){
            PortBlock block=t.get(x,h,z);
            if(block!=PortBlock.AIR&&(block!=null||h<=0))return false;
        }
        return true;
    }

    private static boolean indoors(PortTile t,int x,int y,int z){
        // Freight sheds, factory floors and dispatch offices use smooth stone.
        // Their outside yards, gantries, truck queues and taxiways use other paving.
        if(y==0&&(Math.abs(x)>=800||z>=1700)&&t.get(x,y,z)!=PortBlock.SMOOTH)return false;
        // Require a broad roof or upper deck, not a lamp, solar panel or loading
        // awning. Keep all nine samples inside the fitted tile.
        int a=Math.max(t.x0+4,Math.min(t.x1-4,x)),b=Math.max(t.z0+4,Math.min(t.z1-4,z));
        int covered=0;
        for(int i=a-4;i<=a+4;i+=4)for(int j=b-4;j<=b+4;j+=4){
            int top=t.high(PortTile.index(i-t.x0,j-t.z0));
            for(int h=top;h>=y+(y==0?12:4);h--){
                PortBlock block=t.get(i,h,j);
                if(block!=null&&block!=PortBlock.AIR){covered++;break;}
            }
        }
        return covered>=8;
    }

    public boolean intact(ServerLevel level){
        var chunk=level.getChunkSource().getChunkNow(chest.getX()>>4,chest.getZ()>>4);
        return chunk!=null&&chunk.getBlockState(chest).is(Blocks.CHEST)
                &&chunk.getBlockState(floor).isFaceSturdy(level,floor,Direction.UP)
                &&chunk.getBlockState(floor.above()).isAir()&&chunk.getBlockState(floor.above(2)).isAir();
    }
}
