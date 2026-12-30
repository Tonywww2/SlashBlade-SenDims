package com.tonywww.slashblade_sendims.worldgen.mega;

import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.worldgen.mega.airport.AirfieldPatrol;
import com.tonywww.slashblade_sendims.worldgen.mega.airport.FlightRoute;
import com.tonywww.slashblade_sendims.worldgen.mega.airport.FlightRoute.Kind;
import com.tonywww.slashblade_sendims.worldgen.mega.airport.FlightRoute.Mode;
import com.tonywww.slashblade_sendims.worldgen.mega.airport.FlightRoute.Point;
import com.tonywww.slashblade_sendims.worldgen.mega.airport.MoonAirport;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Locale;
import java.util.WeakHashMap;

/**
 * The public districts are small independent expeditions. The central Jigsaw remains the
 * only protected dungeon. Players may start at any ordinary node and join one another
 * without an entry token. Progress, one-time payment and spent combat points share MegaRun.
 */
@Mod.EventBusSubscriber(modid=SenDims.MOD_ID)
public final class Airfield {
    private static final int BASE=-1536;
    private static final Kind[] STORES=Kind.values();
    private static final String FOUND="Survey";
    private static final WeakHashMap<ServerPlayer,Visitor> VISITORS=new WeakHashMap<>();

    private Airfield(){}

    /** Negative pseudo Y is disjoint from the actual structure start's packed BlockPos. */
    private static long key(int x,int z,int course) {
        return BlockPos.asLong(x,BASE+course,z);
    }

    // All airport floors are above Y=0. Moving their packed Y down by 2048 puts
    // independent posts below BASE, disjoint from both routes and the real hub.
    private static long patrolKey(BlockPos floor){
        return BlockPos.asLong(floor.getX(),floor.getY()-2048,floor.getZ());
    }

    private static MegaRoom patrolRoom(BlockPos floor,int slot){
        int x=floor.getX(),y=floor.getY(),z=floor.getZ(),r=AirfieldPatrol.RADIUS;
        var box=new BoundingBox(x-r,y,z-r,x+r,y+4,z+r);
        return new MegaRoom("port","sortie","patrol/"+STORES[slot].name().toLowerCase(Locale.ROOT),"",patrolKey(floor),slot,
                floor,floor.above(),box,Direction.SOUTH,0,0);
    }

    private static Course course(MegaRun run,long id,int index){
        if(run.course==null){
            Point[] pts=FlightRoute.points(index);
            if(pts.length==0)return null;
            run.course=new Course(id,pts);
        }
        return run.course;
    }

    static Point point(MegaRoom room,MegaRun run){
        if(!room.airside())return null;
        Course course=run.course;
        if(course==null)course=course(run,room.id(),BlockPos.of(room.id()).getY()-BASE);
        int slot=room.slot();
        if(course==null||room.id()!=course.id||slot<0||slot>=course.points.length)return null;
        return course.points[slot];
    }

    static Kind patrolKind(MegaRoom room){
        return STORES[room.slot()];
    }

    static final class Course {
        final Point[] points;
        final MegaRoom[] rooms;
        final int goal;
        final long id;

        Course(long id,Point[] pts) {
            this.id=id;
            points=pts;
            goal=pts.length-1;
            rooms=new MegaRoom[pts.length];
            BlockPos anchor=BlockPos.of(id);
            for(int i=0;i<pts.length;i++) {
                Point p=pts[i];
                var n=p.node();
                BlockPos at=new BlockPos(anchor.getX()+n.x(),MoonAirport.DECK+n.y(),anchor.getZ()+n.z());
                int r=n.radius();
                var box=new BoundingBox(at.getX()-r,at.getY(),at.getZ()-r,at.getX()+r,
                        at.getY()+4,at.getZ()+r);
                rooms[i]=new MegaRoom("port","sortie",p.route().id(),"",id,i,at,at.above(),
                        box,Direction.SOUTH,0,0);
            }
        }

        boolean ready(int found) {
            return (found & ((1<<goal)-1)) == (1<<goal)-1;
        }

        BlockPos hint(BlockPos pos,int found) {
            if(ready(found))return rooms[goal].center();
            BlockPos best=null;
            double score=Double.MAX_VALUE;
            for(int i=0;i<goal;i++) {
                if((found & 1<<i)!=0)continue;
                BlockPos p=rooms[i].center();
                double dy=pos.getY()-1-p.getY();
                double d=p.distSqr(pos)+dy*dy*9;
                if(d<score){score=d;best=p;}
            }
            return best;
        }
    }

    private static final class Visitor {
        long course, until, pad, last, since;
        void follow(Course path,long now) {course=path.id;until=now+3600;}
        int charge(long pos,long now){
            // Multiple clicks between player ticks cannot accelerate a hold.
            if(pos!=pad||now-last>7||now<last){since=now;pad=pos;}
            last=now;
            return 5+(int)((now-since)/5)*5;
        }
    }

    static MegaRoom resolve(ServerLevel level,long id,int slot,long expected) {
        if(!MoonAirport.isMoon(level))return null;
        MegaRun run=MegaRun.find(level,id);
        if(run==null)return null;
        if(BlockPos.of(id).getY()<BASE){
            BlockPos floor=BlockPos.of(expected);
            if(slot<0||slot>=STORES.length||patrolKey(floor)!=id)return null;
            return patrolRoom(floor,slot);
        }
        // An investigation can finish before its cover is dead, even in a split party.
        if(run.cleared()&&(!MegaCombat.spent(run,slot)||MegaCombat.done(run,slot)))return null;
        Course path=course(run,id,BlockPos.of(id).getY()-BASE);
        if(path==null||slot<0||slot>=path.rooms.length)return null;
        MegaRoom room=path.rooms[slot];
        return room.center().asLong()==expected?room:null;
    }

    private static boolean eligible(ServerPlayer p) {
        return !(p instanceof FakePlayer)&&!p.isSpectator()&&p.isAlive()&&MoonAirport.isMoon(p.serverLevel());
    }

    @SubscribeEvent
    public static void explore(TickEvent.PlayerTickEvent event) {
        if(event.phase!=TickEvent.Phase.END||!(event.player instanceof ServerPlayer player)
                ||player.tickCount%5!=0||!eligible(player))return;
        visit(player,null);
    }

    @SubscribeEvent
    public static void touch(PlayerInteractEvent.RightClickBlock event) {
        if(event.getHand()!=InteractionHand.MAIN_HAND||!(event.getEntity() instanceof ServerPlayer p)
                ||!eligible(p)||!p.blockPosition().closerThan(event.getPos(),7))return;
        if(visit(p,event.getPos())){
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    private static boolean visible(ServerLevel level,ServerPlayer p,BlockPos floor) {
        BlockPos a=p.blockPosition();
        if(!level.hasChunksAt(new BlockPos(Math.min(a.getX(),floor.getX()),Math.min(a.getY(),floor.getY()),
                Math.min(a.getZ(),floor.getZ())),new BlockPos(Math.max(a.getX(),floor.getX()),
                Math.max(a.getY(),floor.getY()),Math.max(a.getZ(),floor.getZ()))))return false;
        return level.clip(new ClipContext(p.getEyePosition(),Vec3.atCenterOf(floor).add(0,1.15,0),
            ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p)).getType()==HitResult.Type.MISS;
    }

    private static void patrol(ServerPlayer player,ChunkPos hub,BlockPos feet){
        if(player.isCreative())return;
        ServerLevel level=player.serverLevel();
        int r=AirfieldPatrol.RADIUS;
        for(int cx=(feet.getX()-r)>>4;cx<=(feet.getX()+r)>>4;cx++)
            for(int cz=(feet.getZ()-r)>>4;cz<=(feet.getZ()+r)>>4;cz++)
                for(var post:AirfieldPatrol.in(level,hub,cx,cz,feet.getY()-1)){
                    BlockPos floor=post.floor();
                    double dy=player.getY()-floor.getY()-1;
                    double dx=player.getX()-floor.getX()-.5,dz=player.getZ()-floor.getZ()-.5;
                    if(dy<-.5||dy>1.5||dx*dx+dz*dz>r*r)continue;
                    long id=patrolKey(floor);
                    int slot=post.kind().ordinal();
                    MegaRun run=MegaRun.find(level,id);
                    if(run!=null&&MegaCombat.done(run,slot))continue;
                    var here=level.getChunkSource().getChunkNow(feet.getX()>>4,feet.getZ()>>4);
                    if(here==null||here.getHeight(Heightmap.Types.WORLD_SURFACE,feet.getX()&15,
                            feet.getZ()&15)<feet.getY()+3)continue;
                    if(run==null||!MegaCombat.spent(run,slot)){
                        if(dy>.5||level.getDifficulty()==Difficulty.PEACEFUL||!post.intact(level)
                                ||!visible(level,player,floor))continue;
                        if(run==null)run=MegaRun.of(level,id);
                    }
                    MegaCombat.visit(player,patrolRoom(floor,slot),run);
                }
    }

    private static boolean visit(ServerPlayer player,BlockPos clicked) {
        ServerLevel level=player.serverLevel();
        ChunkPos hub=MoonAirport.field(level,player.chunkPosition());
        if(hub==null)return false;
        int x=hub.getMiddleBlockX(),z=hub.getMiddleBlockZ();
        BlockPos feet=player.blockPosition();
        boolean use=clicked!=null;
        if(!use)patrol(player,hub,feet);
        long now=level.getGameTime();
        Visitor visit=VISITORS.computeIfAbsent(player,p -> new Visitor());
        MegaRun selected=null;
        Point point=null;
        double nearest=Double.MAX_VALUE;
        for(Point p:FlightRoute.nearby(feet.getX()-x,feet.getZ()-z)){
            var n=p.node();
            int px=x+n.x(),py=MoonAirport.DECK+n.y(),pz=z+n.z();
            if(use&&(clicked.getX()!=px||clicked.getZ()!=pz||clicked.getY()!=py))continue;
            double dx=px+.5-player.getX(),dz=pz+.5-player.getZ(),dy=py+1-player.getY();
            double dist=dx*dx+dz*dz;
            if(dist>52*52||Math.abs(dy)>12)continue;
            long id=key(x,z,p.course());
            MegaRun run=MegaRun.find(level,id);
            // Survey and Combat are independent. Keep a spent roster moving even after
            // the pad was operated, while taking cover, or while waiting for the next batch.
            if(!use&&!player.isCreative()&&run!=null&&dy>=-1.5&&dy<=.5
                    &&dist<=n.radius()*n.radius()&&MegaCombat.spent(run,p.slot())&&!MegaCombat.done(run,p.slot())){
                MegaCombat.visit(player,course(run,id,p.course()).rooms[p.slot()],run);
                if(n.mode().combat()&&!MegaCombat.done(run,p.slot()))continue;
            }
            if(run!=null&&run.has("claimed"))continue;
            var chunk=level.getChunkSource().getChunkNow(px>>4,pz>>4);
            if(chunk==null)continue;
            BlockPos pad=new BlockPos(px,py,pz);
            boolean stamped=MoonAirport.stamped(chunk.getBlockState(pad),p);
            // Never start in historical terrain. Once a route is proven by a real inlay,
            // losing another floor lamp to mining does not silently erase the encounter.
            if(!stamped&&(run==null||!run.has("Stamped")||use))continue;
            int found=run==null?0:run.number(FOUND);
            boolean done=(found&1<<p.slot())!=0;
            boolean payoff=p.finale()&&run!=null&&run.cleared();
            double trigger=Math.min(14,n.radius()*.84);
            if(done&&!payoff&&!use){
                // A party can operate the pad before there is space for the first
                // guard. Keep offering an unspent room until the roster is accepted.
                if(!n.mode().combat()&&!run.cleared()&&!player.isCreative()&&Math.abs(dy)<=.5
                        &&dist<=trigger*trigger&&!MegaCombat.spent(run,p.slot())&&visible(level,player,pad)){
                    MegaCombat.visit(player,course(run,id,p.course()).rooms[p.slot()],run);
                }
                // A landmark the party has already solved can pick the route back up
                // on return, without pulling a player off a different active search.
                if(visit.until<=now && !run.cleared() && dist<=4 && Math.abs(dy)<1.7
                        && visible(level,player,pad)){
                    visit.follow(course(run,id,p.course()),now);
                }
                continue;
            }
            boolean ready=!p.finale()||found==(1<<p.goal())-1||payoff;
            if(!use&&player.tickCount%20==0&&dist<31*31&&Math.abs(dy)<=6)
                FlightSignals.beacon(player,pad,p,ready,payoff);
            if(Math.abs(dy)>(use?1.5:.5)||!use&&dist>trigger*trigger)continue;
            double score=dist+dy*dy*6;
            if(score>=nearest||!visible(level,player,pad))continue;
            if(run==null)run=MegaRun.of(level,id);
            if(!run.has("Stamped"))run.flag("Stamped");
            course(run,id,p.course());
            selected=run;
            point=p;
            nearest=score;
        }
        if(selected!=null){
            act(player,visit,selected,point,use,now);
            return true;
        }
        if(!use&&visit.until>now&&player.tickCount%15==0){
            MegaRun focus=MegaRun.find(level,visit.course);
            if(focus!=null&&!focus.has("claimed")&&focus.course!=null
                    &&BlockPos.of(visit.course).getX()==x&&BlockPos.of(visit.course).getZ()==z)
                FlightSignals.bearing(player,focus.course.hint(feet,focus.number(FOUND)));
        }
        return false;
    }

    private static void act(ServerPlayer player,Visitor visit,MegaRun run,Point point,boolean use,long now) {
        Course course=run.course;
        int slot=point.slot(), found=run.number(FOUND);
        MegaRoom room=course.rooms[slot];
        BlockPos pad=room.center();
        if(run.cleared()) {
            if(point.finale()&&(use||player.blockPosition().closerThan(pad.above(),2.6))
                    &&(use||player.tickCount%40==0))pay(player,run,point);
            return;
        }
        visit.follow(course,now);
        if((found&1<<slot)!=0||point.finale()&&!course.ready(found)) {
            if(use||player.tickCount%15==0)FlightSignals.bearing(player,course.hint(player.blockPosition(),found));
            if(use)FlightSignals.locked(player,pad,Integer.bitCount(found),course.goal);
            return;
        }
        Mode mode=point.node().mode();
        if(!MegaCombat.done(run,slot)){
            boolean armed=!MegaCombat.spent(run,slot);
            boolean peaceful=player.serverLevel().getDifficulty()==Difficulty.PEACEFUL;
            if(mode.combat()&&(use||(!player.isCreative()&&armed&&peaceful)))
                MegaCombat.activate(player,room,run);
            else if(armed&&!player.isCreative())MegaCombat.visit(player,room,run);
            if(armed&&MegaCombat.spent(run,slot))FlightSignals.alert(player.serverLevel(),pad,point);
            // Noncombat guards are optional: inspecting a cache or cutting the power
            // is still possible under fire. HOLD only charges after actual victory.
            if(mode.combat())return;
        }
        // Search caches are found on contact. Relays require a short inspection,
        // and a defensive position must be held after the last attackers are down.
        int need=mode==Mode.SEARCH?5:mode==Mode.HOLD?65:30;
        double range=mode==Mode.SEARCH?1.65:mode==Mode.HOLD?3.45:2.35;
        boolean close=player.distanceToSqr(pad.getX()+.5,pad.getY()+1,pad.getZ()+.5)<=range*range;
        if(!close&&(!use||mode==Mode.HOLD)){
            if(use||player.tickCount%15==0)FlightSignals.bearing(player,pad);
            return;
        }
        int t=use&&mode!=Mode.HOLD?need:visit.charge(pad.asLong(),now);
        if(t<need){FlightSignals.charge(player,pad,t,need);return;}
        complete(player,run,point);
    }

    static void victory(ServerLevel level,MegaRoom room,MegaRun run,ServerPlayer winner){
        if(winner==null||winner.serverLevel()!=level)return;
        Point p=point(room,run);
        if(p==null||!p.node().mode().combat())return;
        if(p.node().mode()==Mode.HOLD)FlightSignals.bearing(winner,room.center());
        else complete(winner,run,p);
    }

    private static void complete(ServerPlayer player,MegaRun run,Point point){
        int bit=1<<point.slot(),found=run.number(FOUND);
        if((found&bit)!=0||run.cleared()||point.finale()&&!run.course.ready(found))return;
        MegaEvents.enroll(player,run);
        run.set(FOUND,found|bit);
        if(point.node().mode()==Mode.RELAY)run.flag("CutPower");
        Course course=run.course;
        MegaRoom room=course.rooms[point.slot()];
        if(point.node().mode()==Mode.SEARCH)MegaGuardLoot.search(player,room);
        BlockPos here=room.center();
        FlightSignals.solved(player.serverLevel(),here,point.finale());
        if(point.finale()){
            run.flag("cleared");
            pay(player,run,point);
        }else{
            FlightSignals.bearing(player,course.hint(player.blockPosition(),found|bit));
        }
    }

    private static void pay(ServerPlayer player,MegaRun run,Point point){
        if(run.has("claimed")||!run.cleared()||!point.finale()||!run.has("p"+player.getStringUUID()))return;
        BlockPos pad=run.course.rooms[point.slot()].center();
        if(MegaRewards.airfield(player,run.course.id,point.route().kind(),run.has("HardRoute"))){
            run.flag("claimed");
            FlightSignals.award(player.serverLevel(),pad);
        }else FlightSignals.locked(player,pad,0,2);
    }
}
