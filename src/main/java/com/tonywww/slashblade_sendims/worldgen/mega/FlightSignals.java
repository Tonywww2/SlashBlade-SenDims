package com.tonywww.slashblade_sendims.worldgen.mega;

import com.tonywww.slashblade_sendims.worldgen.mega.airport.FlightRoute.Point;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/** Near-player signals. No map icons, titles, text displays or remote block updates. */
final class FlightSignals {
    private static final double TURN=2*Math.PI;

    private FlightSignals(){}

    private static void dot(ServerPlayer player,ParticleOptions fx,double x,double y,double z) {
        player.serverLevel().sendParticles(player,fx,false,x,y,z,1,0,0,0,0);
    }

    static void beacon(ServerPlayer player, BlockPos p, Point point, boolean unlocked, boolean payout){
        var level=player.serverLevel();
        ParticleOptions effect=payout?ParticleTypes.HAPPY_VILLAGER:!unlocked?ParticleTypes.SMOKE:
                point.finale()?ParticleTypes.END_ROD:point.node().mode().combat()
                ?ParticleTypes.ELECTRIC_SPARK:ParticleTypes.WAX_ON;
        level.sendParticles(player,effect,false,p.getX()+.5,p.getY()+1.32,p.getZ()+.5,
                point.finale()?7:4,.21,.24,.21,.03);
    }

    /** A short, rising chain at the player's feet points toward the next station.
     * It is just a bearing, so the player must still find the stair or the correct aisle. */
    static void bearing(ServerPlayer player,BlockPos p) {
        if(p==null)return;
        Vec3 at=player.position().add(0,.37,0);
        Vec3 delta=Vec3.atCenterOf(p).add(0,1,0).subtract(at);
        double length=delta.length();
        if(length<1.5||length>1750)return;
        Vec3 step=delta.scale(Math.min(6.2,length)/length);
        for(int i=1;i<=5;i++){
            Vec3 v=at.add(step.scale(i*.19));
            dot(player,i==5?ParticleTypes.END_ROD:ParticleTypes.ELECTRIC_SPARK,v.x,v.y+i*.055,v.z);
        }
    }

    static void charge(ServerPlayer player,BlockPos p,int now,int total){
        double theta=TURN*now/total;
        double x=p.getX()+.5,z=p.getZ()+.5,y=p.getY()+1.1;
        for(int i=0;i<3;i++){
            double a=theta+i*TURN/3;
            dot(player,ParticleTypes.ELECTRIC_SPARK,x+1.35*Math.cos(a),y,z+1.35*Math.sin(a));
        }
        if(now==5||now==total/2||now==total-5)
            player.serverLevel().playSound(null,p,SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.BLOCKS,
                    .55f,.68f+now/(float)total);
    }

    static void locked(ServerPlayer p,BlockPos at,int done,int all){
        // A broken halo with a spark for each unfinished step.
        for(int i=0;i<all;i++){
            double a=TURN*i/all;
            dot(p,i<done?ParticleTypes.END_ROD:ParticleTypes.SMOKE,at.getX()+.5+1.2*Math.cos(a),
                    at.getY()+1.8,at.getZ()+.5+1.2*Math.sin(a));
        }
        p.serverLevel().playSound(null,at,SoundEvents.IRON_TRAPDOOR_CLOSE,SoundSource.BLOCKS,.35f,.8f);
    }

    static void alert(ServerLevel level,BlockPos p,Point point){
        level.playSound(null,p,point.finale()?SoundEvents.BEACON_ACTIVATE:SoundEvents.IRON_DOOR_OPEN,
                SoundSource.HOSTILE,.82f,point.finale()?.7f:.94f);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK,p.getX()+.5,p.getY()+1.6,p.getZ()+.5,
                14,.66,.22,.66,.09);
    }

    static void reinforce(ServerLevel level,BlockPos pad,boolean elite) {
        level.playSound(null,pad,elite?SoundEvents.BEACON_POWER_SELECT:SoundEvents.IRON_TRAPDOOR_OPEN,
                SoundSource.HOSTILE,.84f,elite?.58f:.77f);
        for(int d=0;d<8;d++){
            double a=TURN*d/8;
            level.sendParticles(elite?ParticleTypes.END_ROD:ParticleTypes.ELECTRIC_SPARK,
                    pad.getX()+.5+1.7*Math.cos(a),pad.getY()+1.2,pad.getZ()+.5+1.7*Math.sin(a),
                    3,.08,.18,.08,.04);
        }
    }

    static void solved(ServerLevel level,BlockPos pos,boolean last) {
        level.playSound(null,pos,last?SoundEvents.BEACON_ACTIVATE:SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.BLOCKS,.83f,last?1.08f:1.42f);
        level.sendParticles(ParticleTypes.WAX_OFF,pos.getX()+.5,pos.getY()+1.5,pos.getZ()+.5,
                last?28:12,.84,.28,.84,.08);
    }

    static void award(ServerLevel level,BlockPos p) {
        level.playSound(null,p,SoundEvents.PLAYER_LEVELUP,SoundSource.PLAYERS,.48f,1.32f);
        level.sendParticles(ParticleTypes.END_ROD,p.getX()+.5,p.getY()+1.65,p.getZ()+.5,28,.6,.48,.6,.09);
    }
}
