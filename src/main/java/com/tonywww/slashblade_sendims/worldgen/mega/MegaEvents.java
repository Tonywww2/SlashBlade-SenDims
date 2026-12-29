package com.tonywww.slashblade_sendims.worldgen.mega;

import com.tonywww.slashblade_sendims.SenDims;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** No ticking blocks. Admission happens before a room may enroll a participant or start a wave. */
@Mod.EventBusSubscriber(modid=SenDims.MOD_ID)
public final class MegaEvents {
    private MegaEvents() {}

    private static void signal(ServerLevel level,BlockPos p,boolean complete) {
        if (!level.hasChunkAt(p)) return;
        level.sendParticles(complete?ParticleTypes.END_ROD:ParticleTypes.ELECTRIC_SPARK,
            p.getX()+.5,p.getY()+1.3,p.getZ()+.5,complete?26:9,.75,.25,.75,.05);
        level.playSound(null,p,complete?SoundEvents.BEACON_ACTIVATE:SoundEvents.AMETHYST_BLOCK_CHIME,
            SoundSource.BLOCKS,1.1F,complete?1.1F:1.35F);
    }

    static void enroll(ServerPlayer player,MegaRun run) {
        if (!run.cleared()&&!run.has("claimed")) run.flag("p"+player.getStringUUID());
    }

    private static boolean nurseryAvailable(MegaRoom room,MegaRun run) {
        if (run.cleared()||run.has("claimed")||run.has("alternate")||run.has("nursery"+room.slot()))return false;
        // The first lineage remains available on a reverse route. A second requires the pre-boss wave.
        return !run.has("primary")||!MegaCombat.waxFinaleStarted(run);
    }

    @SubscribeEvent(priority=EventPriority.LOW)
    public static void visit(TickEvent.PlayerTickEvent event) {
        if (event.phase!=TickEvent.Phase.END||!(event.player instanceof ServerPlayer p)||p instanceof FakePlayer||
            p.isSpectator()||!p.isAlive()||(p.tickCount%5)!=0) return;
        ServerLevel level=p.serverLevel();
        MegaRoom room=MegaIndex.at(level,p.blockPosition());
        if(room==null||room.role().equals("porch"))return;
        MegaRun run=MegaRun.of(level,room.id());
        if (room.district()) {
            if (!room.role().equals("passage")) MegaCombat.visit(p,room,run);
            if (room.battle() && p.tickCount%40==0) ExpanseFittings.pulse(p,room,run);
            return;
        }
        boolean gate=room.role().equals("gate")||room.role().equals("return");
        if(gate&&run.shortcut())openLoaded(level,room,run);
        // The finale unlocks the structure, not every untouched wing in it.
        MegaCombat.visit(p,room,run);
        if(p.tickCount%40==0 && p.distanceToSqr(room.center().getX()+.5,room.center().getY()+1,room.center().getZ()+.5)<225) {
            boolean nursery=room.site().equals("wax")&&(room.role().equals("switch")||room.role().equals("alternate"));
            if(nursery&&nurseryAvailable(room,run) ||
               !nursery&&room.role().equals("switch")&&!run.has("primary") ||
               !nursery&&room.role().equals("alternate")&&!(room.site().equals("dock")?run.has("outer"):run.has("alternate")) ||
               room.finale()&&run.cleared()&&!run.has("claimed")) {
                BlockPos c=room.center();
                level.sendParticles(p,ParticleTypes.END_ROD,false,c.getX()+.5,c.getY()+1.15,c.getZ()+.5,2,.3,.03,.3,.014);
            }
        }
    }

    private static void openLoaded(ServerLevel level,MegaRoom room,MegaRun run) {
        if(!room.role().equals("gate")&&!room.role().equals("return"))return;
        String key="release"+room.slot();
        if(run.has(key))return;
        var b=room.box();
        if (!level.hasChunksAt(b.minX(),b.minZ(),b.maxX(),b.maxZ()))return;
        MegaFittings.unseal(level,room);
        run.flag(key);
    }

    private static void release(ServerLevel level,long id,MegaRun run) {
        run.flag("shortcut");
        for(var r:MegaIndex.in(level,id))openLoaded(level,r,run);
    }

    private static void finish(ServerLevel level,MegaRoom room,MegaRun run) {
        if(run.cleared()||!run.has("primary")||!run.has("final")||room.site().equals("dock")&&!run.has("outer"))return;
        run.flag("cleared");
        release(level,room.id(),run);
        for(var r:MegaIndex.in(level,room.id()))if(r.finale())MegaFittings.lit(level,r);
        signal(level,room.center(),true);
    }

    public static void victory(ServerLevel level,MegaRoom room,MegaRun run,ServerPlayer winner) {
        // Includes the player who actually completed a peaceful room objective.
        if(winner!=null&&winner.serverLevel()==level&&MegaCombat.participant(winner,room))enroll(winner,run);
        if(room.finale()) {
            run.flag("final");
            MegaFittings.lit(level,room);
            finish(level,room,run);
        } else if(room.role().equals("arena")) {
            run.flag("side_victory");
            if(winner!=null&&MegaCombat.participant(winner,room)&&!run.has("side_loot")){
                run.flag("side_loot");MegaRewards.bonus(winner,room,run);
            }
            MegaFittings.lit(level,room);
        }
    }

    @SubscribeEvent(priority=EventPriority.LOW)
    public static void use(PlayerInteractEvent.RightClickBlock event) {
        if(!(event.getEntity() instanceof ServerPlayer p)||p instanceof FakePlayer||event.getHand()!=InteractionHand.MAIN_HAND||
            p.isSpectator()||!p.isAlive())return;
        ServerLevel level=p.serverLevel();
        BlockPos hit=event.getPos();
        MegaRoom room=MegaIndex.at(level,hit);
        if(room==null||!room.box().isInside(p.blockPosition()))return;
        if(p.distanceToSqr(hit.getX()+.5,hit.getY()+.5,hit.getZ()+.5)>49)return;
        String role=room.role();
        var delta=hit.subtract(room.center());
        Direction d=room.facing();
        int side=delta.getX()*d.getStepZ()-delta.getZ()*d.getStepX();
        int depth=delta.getX()*d.getStepX()+delta.getZ()*d.getStepZ();
        MegaRun run=MegaRun.of(level,room.id());
        if (room.district()) {
            if (room.battle() && delta.getY()==0 && Math.abs(side)+Math.abs(depth)<=1) {
                if (MegaCombat.activate(p,room,run)) consume(event);
                ExpanseFittings.pulse(p,room,run);
            }
            return;
        }
        if(role.equals("return")||role.equals("gate")) {
            if(run.shortcut())return;
            int wall=role.equals("gate")?11:0;
            var v=p.position().subtract(room.center().getX()+.5,0,room.center().getZ()+.5);
            if(v.x*d.getStepX()+v.z*d.getStepZ()>=wall||Math.abs(side)>3||depth<wall-1||depth>wall)return;
            enroll(p,run);
            release(level,room.id(),run);
            signal(level,hit,false);consume(event);return;
        }
        if(role.equals("side")&&delta.getY()==0&&depth==2&&(side==-2||side==-3)) {
            consume(event);
            if(run.has("cache"+room.slot()))return;
            if(MegaRewards.cache(p,room,run)) {
                var lamp=room.local(-3,0,2);
                if(MegaFittings.loaded(level,lamp)&&level.getBlockState(lamp).is(Blocks.OCHRE_FROGLIGHT))
                    level.setBlock(lamp,Blocks.POLISHED_BLACKSTONE.defaultBlockState(),3);
                signal(level,hit,false);
            } else level.playSound(null,hit,SoundEvents.DISPENSER_FAIL,SoundSource.BLOCKS,.8F,1);
            return;
        }
        if(!MegaFittings.panel(role)||delta.getY()!=0||Math.abs(side)+Math.abs(depth)>2)return;
        if (role.equals("fight")) {
            if (MegaCombat.activate(p,room,run)) consume(event);
            return;
        }
        if(room.site().equals("wax")&&run.has("claimed"))return;
        if(run.cleared()&&(!room.finale()||run.has("claimed"))&&!role.equals("arena")&&!role.equals("sample")&&!role.equals("alternate"))return;
        int choice=side>0?1:0;
        if(room.finale()&&run.cleared()&&!run.has("claimed")) {
            if(!run.has("p"+p.getStringUUID()))return;
            consume(event);
            if(MegaRewards.claim(p,room,run,choice)) {
                signal(level,hit,true);
            } else level.playSound(null,hit,SoundEvents.DISPENSER_FAIL,SoundSource.BLOCKS,.8F,1);
            return;
        }
        if(role.equals("arena")&&run.has("side_victory")&&!room.finale()&&!run.has("side_loot")) {
            run.flag("side_loot");MegaRewards.bonus(p,room,run);consume(event);return;
        }
        if(role.equals("switch")||role.equals("alternate")||role.equals("sample")) {
            String key=role.equals("switch")?"primary":role.equals("alternate")&&room.site().equals("dock")?"outer":"alternate";
            if(run.has("claimed"))return;
            if(room.site().equals("tide")&&role.equals("switch")&&!run.has("primary")) {
                int mark=MegaFittings.tideMark(room);
                if(depth!=0||side!=mark*2) {
                    consume(event);
                    BlockPos cue=room.local(0,0,3);
                    level.sendParticles(p,ParticleTypes.END_ROD,false,cue.getX()+.5,cue.getY()+1.02,
                        cue.getZ()+.5,6,.14,.04,.14,.018);
                    level.playSound(null,hit,SoundEvents.STONE_BUTTON_CLICK_OFF,SoundSource.BLOCKS,.6F,.72F);
                    return;
                }
            }
            if(room.site().equals("wax")){
                // The first nursery selects a lineage. Only the other physical panel can unlock a swap.
                if(!nurseryAvailable(room,run))return;
                key=run.has("primary")?"alternate":"primary";
                run.flag("nursery"+room.slot());
            }
            if(run.has(key))return;
            enroll(p,run);
            if(key.equals("primary")) {
                run.set("choice",choice);
                if(room.site().equals("rain")&&choice==0)run.flag("isolate_crops");
            }
            run.flag(key);MegaFittings.lit(level,room);
            signal(level,hit,false);finish(level,room,run);consume(event);return;
        }
        if(MegaCombat.activate(p,room,run))consume(event);
    }

    private static void consume(PlayerInteractEvent.RightClickBlock event) {
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }
}
