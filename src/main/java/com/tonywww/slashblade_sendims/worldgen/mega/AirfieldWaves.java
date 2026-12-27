package com.tonywww.slashblade_sendims.worldgen.mega;

import com.tonywww.slashblade_sendims.worldgen.mega.airport.FlightRoute.Kind;
import com.tonywww.slashblade_sendims.worldgen.mega.airport.FlightRoute.Mode;
import net.minecraft.util.RandomSource;

import java.util.LinkedHashMap;
import java.util.Map;

import static com.tonywww.slashblade_sendims.worldgen.mega.MegaCombatWaves.*;

/**
 * A sortie never introduces world bosses, raids or progression drops. The final
 * elite uses the same managed Leader AI and parry windows as the central level.
 */
final class AirfieldWaves {
    private static final String BOW="minecraft:pillager";
    private static final String CUTLASS="minecraft:vindicator";

    private AirfieldWaves(){}

    static Map<String,String> plan(MegaRoom room,MegaRun run,RandomSource rng,boolean party) {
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
        Map<String,String> squad=new LinkedHashMap<>();
        switch(mode) {
            case SWARM -> {
                add(squad,CRAWLER,second,light);
                if(party||rng.nextInt(3)==0)add(squad,second,raider);
            }
            case CROSSFIRE -> {
                add(squad,BOW,light,second);
                if(party||!narrow)add(squad,raider,BOW);
            }
            case HOLD -> {
                add(squad,light,second,CRAWLER,raider,second,narrow?CRAWLER:BOW);
                if(party)add(squad,raider,light);
            }
            case SIEGE -> {
                if(point.finale())leader(squad,lead,light,narrow?second:BOW);
                else add(squad,light,second,raider);
                add(squad,raider,second,narrow?LUNAR:BOW);
                if(point.finale()||party)add(squad,light,CRAWLER,second);
            }
            case ELITE -> {
                if(party&&!narrow)leader(squad,lead,BOW,second,light);
                else leader(squad,lead,rng.nextBoolean()&&!narrow?BOW:second,light);
                if(point.finale())add(squad,raider,second,light);
            }
            default -> throw new IllegalArgumentException("Noncombat airfield objective "+mode);
        }
        // Restoring the relay early shuts off one call for help. Taking the fight
        // first keeps that patrol in the encounter and adds salvage at the depot.
        if(!point.finale() && !run.has("HardRoute")){
            boolean relay=false;
            for(var node:run.course.points)if(node.node().mode()==Mode.RELAY){relay=true;break;}
            if(relay&&!run.has("CutPower")){
                add(squad,narrow?second:BOW);
                run.flag("HardRoute");
            }
        }
        return squad;
    }
}
