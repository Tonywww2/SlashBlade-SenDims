package com.tonywww.slashblade_sendims.worldgen.mega;

import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.worldgen.mega.airport.FlightRoute;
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
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.WeakHashMap;

/**
 * The public districts are small independent expeditions. The central Jigsaw remains the
 * only protected dungeon. Players may start at any ordinary node and join one another
 * without an entry token. Progress, one-time payment and wave queues share MegaRun.
 */
@Mod.EventBusSubscriber(modid=SenDims.MOD_ID)
public final class Airfield {
    private static final int BASE=-1536;
    private static final String FOUND="Survey", HELD="Secured";
    private static final WeakHashMap<ServerPlayer,Visitor> VISITORS=new WeakHashMap<>();

    private Airfield(){}

    /** Negative pseudo Y is disjoint from the actual structure start's packed BlockPos. */
    private static long key(int x,int z,int course) {
        return BlockPos.asLong(x,BASE+course,z);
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
                var box=new BoundingBox(at.getX()-r,at.getY()-1,at.getZ()-r,at.getX()+r,
                        at.getY()+5,at.getZ()+r);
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
        long course, until, pad, last;
        int held;
        void follow(Course path,long now) {course=path.id;until=now+3600;}
        int charge(long pos,long now){
            if(pos!=pad||now-last>7||now<last){held=0;pad=pos;}
            if(last!=now){held+=5;last=now;}
            return held;
        }
    }

    static MegaRoom resolve(ServerLevel level,long id,int slot,long expected) {
        if(!MoonAirport.isMoon(level))return null;
        MegaRun run=MegaRun.find(level,id);
        if(run==null||run.cleared())return null;
        if(run.course==null) {
            Point[] pts=FlightRoute.points(BlockPos.of(id).getY()-BASE);
            if(pts.length==0)return null;
            run.course=new Course(id,pts);
        }
        if(slot<0||slot>=run.course.rooms.length)return null;
        MegaRoom room=run.course.rooms[slot];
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

    private static boolean visit(ServerPlayer player,BlockPos clicked) {
        ServerLevel level=player.serverLevel();
        ChunkPos hub=MoonAirport.field(level,player.chunkPosition());
        if(hub==null)return false;
        int x=hub.getMiddleBlockX(),z=hub.getMiddleBlockZ();
        BlockPos feet=player.blockPosition();
        boolean use=clicked!=null;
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
            if(done&&!payoff&&!use){
                // A landmark the party has already solved can pick the route back up
                // on return, without pulling a player off a different active search.
                if(visit.until<=now && !run.cleared() && dist<=4 && Math.abs(dy)<1.7
                        && visible(level,player,pad)){
                    if(run.course==null)run.course=new Course(id,FlightRoute.points(p.course()));
                    visit.follow(run.course,now);
                }
                continue;
            }
            boolean ready=!p.finale()||found==(1<<p.goal())-1||payoff;
            if(!use&&player.tickCount%20==0&&dist<31*31&&Math.abs(dy)<=6)
                FlightSignals.beacon(player,pad,p,ready,payoff);
            // A saved wave is not a live fight. Re-entry after a retreat must
            // once again satisfy line of sight and the tight floor trigger.
            boolean busy=run!=null&&p.node().mode().combat()&&MegaCombat.active(run,p.slot(),now);
            double trigger=busy?n.radius()+1:Math.min(14,n.radius()*.84);
            if(!use&&(!busy&&(dist>trigger*trigger||Math.abs(dy)>2.1)
                    || busy&&(Math.abs(dx)>trigger||Math.abs(dz)>trigger||dy>2||dy< -4)))continue;
            double score=dist+dy*dy*6-(busy?4096:0);
            if(score>=nearest||!busy&&!use&&!visible(level,player,pad))continue;
            if(run==null)run=MegaRun.of(level,id);
            if(!run.has("Stamped"))run.flag("Stamped");
            if(run.course==null)run.course=new Course(id,FlightRoute.points(p.course()));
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
        if(mode.combat()&&(run.number(HELD)&1<<slot)==0){
            if(!MegaCombat.active(run,slot,now)) {
                if(player.isCreative()&&!use)return;
                FlightSignals.alert(player.serverLevel(),pad,point);
            }
            if(use||player.serverLevel().getDifficulty()==Difficulty.PEACEFUL)
                MegaCombat.activate(player,room,run);
            else MegaCombat.visit(player,room,run);
            return;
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
        if(winner==null||run.course==null||winner.serverLevel()!=level)return;
        Point p=run.course.points[room.slot()];
        if(p.node().mode()==Mode.HOLD){
            run.set(HELD,run.number(HELD)|1<<p.slot());
            FlightSignals.bearing(winner,room.center());
        } else complete(winner,run,p);
    }

    private static void complete(ServerPlayer player,MegaRun run,Point point){
        int bit=1<<point.slot(),found=run.number(FOUND);
        if((found&bit)!=0||run.cleared()||point.finale()&&!run.course.ready(found))return;
        run.set(FOUND,found|bit);
        if(point.node().mode()==Mode.RELAY)run.flag("CutPower");
        Course course=run.course;
        BlockPos here=course.rooms[point.slot()].center();
        FlightSignals.solved(player.serverLevel(),here,point.finale());
        if(point.finale()){
            run.flag("cleared");
            pay(player,run,point);
        }else{
            FlightSignals.bearing(player,course.hint(player.blockPosition(),found|bit));
        }
    }

    private static void pay(ServerPlayer player,MegaRun run,Point point){
        if(run.has("claimed")||!run.cleared()||!point.finale())return;
        BlockPos pad=run.course.rooms[point.slot()].center();
        if(MegaRewards.airfield(player,run.course.id,point.route().kind(),run.has("HardRoute"))){
            run.flag("claimed");
            FlightSignals.award(player.serverLevel(),pad);
        }else FlightSignals.locked(player,pad,0,2);
    }
}
