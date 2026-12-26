package com.tonywww.slashblade_sendims.worldgen.mega;

import com.tonywww.slashblade_sendims.worldgen.mega.airport.FlightRoute.Kind;
import com.tonywww.slashblade_sendims.worldgen.mega.airport.FlightRoute.Mode;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.util.RandomSource;

/**
 * A sortie never introduces world bosses, raids or progression drops. The final
 * elite uses the same managed Leader AI and parry windows as the central level.
 */
final class AirfieldWaves {
    private static final String LUNAR="ad_astra:corrupted_lunarian";
    private static final String CRAWLER="ad_astra:star_crawler";
    private static final String BOW="minecraft:pillager";
    private static final String CUTLASS="minecraft:vindicator";

    private AirfieldWaves(){}

    static ListTag plan(MegaRoom room,MegaRun run,RandomSource rng,boolean party) {
        var point=run.course.points[room.slot()];
        Kind kind=point.route().kind();
        Mode mode=point.node().mode();
        boolean narrow=point.node().radius()<=9;
        String raider=kind==Kind.CARGO || kind==Kind.SECURITY?CUTLASS:LUNAR;
        String light=kind==Kind.SCIENCE || kind==Kind.POWER?CRAWLER:LUNAR;
        String second=rng.nextBoolean()?LUNAR:CRAWLER;
        String lead=switch(kind){
            case PASSENGER, SCIENCE -> LUNAR;
            case CARGO, SECURITY -> CUTLASS;
            case MAINTENANCE, POWER -> rng.nextBoolean()?LUNAR:CUTLASS;
        };
        ListTag waves=new ListTag();
        // A narrow inspection tunnel has staggered pairs rather than a firing squad.
        switch(mode) {
            case SWARM -> {
                pack(waves,null,CRAWLER,second,light);
                if(party||rng.nextInt(3)==0)pack(waves,null,second,raider);
            }
            case CROSSFIRE -> {
                pack(waves,null,BOW,light,second);
                if(party||!narrow)pack(waves,null,raider,BOW);
            }
            case HOLD -> {
                pack(waves,null,light,second,CRAWLER);
                pack(waves,null,raider,second,narrow?CRAWLER:BOW);
                if(party)pack(waves,null,raider,light);
            }
            case SIEGE -> {
                pack(waves,null,raider,second,narrow?LUNAR:BOW);
                if(point.finale()||party)pack(waves,null,light,CRAWLER,second);
                if(point.finale())pack(waves,lead,light,narrow?second:BOW);
                else pack(waves,null,light,second,raider);
            }
            case ELITE -> {
                if(point.finale())pack(waves,null,raider,second,light);
                if(party&&!narrow)pack(waves,lead,BOW,second,light);
                else pack(waves,lead,rng.nextBoolean()&&!narrow?BOW:second,light);
            }
            default -> throw new IllegalArgumentException("Noncombat airfield objective "+mode);
        }
        // Restoring the relay early shuts off one call for help. Taking the fight
        // first keeps that patrol in the encounter and adds salvage at the depot.
        // Snapshot this decision as the encounter is built, never on a retry.
        if(!point.finale() && !run.has("HardRoute")){
            boolean relay=false;
            for(var node:run.course.points)if(node.node().mode()==Mode.RELAY){relay=true;break;}
            if(relay&&!run.has("CutPower")){
                waves.getCompound(0).putString("4",narrow?second:BOW);
                run.flag("HardRoute");
            }
        }
        return waves;
    }

    private static void pack(ListTag waves,String leader,String... units) {
        var wave=new CompoundTag();
        if(leader!=null)wave.putString("Leader",leader);
        for(int i=0;i<units.length;i++)wave.putString(Integer.toString(i),units[i]);
        waves.add(wave);
    }
}
