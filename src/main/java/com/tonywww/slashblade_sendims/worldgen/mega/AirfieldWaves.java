package com.tonywww.slashblade_sendims.worldgen.mega;

import com.tonywww.slashblade_sendims.worldgen.mega.airport.FlightRoute.Kind;
import com.tonywww.slashblade_sendims.worldgen.mega.airport.FlightRoute.Mode;
import com.tonywww.slashblade_sendims.worldgen.mega.airport.FlightRoute.Point;
import net.minecraft.util.RandomSource;

import java.util.LinkedHashMap;
import java.util.Map;

import static com.tonywww.slashblade_sendims.worldgen.mega.MegaCombatWaves.*;

/** One ordered roster per floor objective or independent storeroom. */
final class AirfieldWaves {
    private static final String BOW="minecraft:pillager";
    private static final String CUTLASS="minecraft:vindicator";

    private AirfieldWaves(){}

    static boolean battle(MegaRoom room,MegaRun run) {
        Point point=Airfield.point(room,run);
        return point!=null&&point.node().mode().combat();
    }

    static Map<String,String> plan(MegaRoom room,MegaRun run,RandomSource rng,boolean party) {
        Point point=Airfield.point(room,run);
        Kind kind=point==null?Airfield.patrolKind(room):point.route().kind();
        Mode mode=point==null?Mode.SEARCH:point.node().mode();
        boolean narrow=point==null||point.node().radius()<=9;
        String raider=kind==Kind.CARGO || kind==Kind.SECURITY?CUTLASS:LUNAR;
        String light=kind==Kind.SCIENCE || kind==Kind.POWER?CRAWLER:LUNAR;
        Map<String,String> squad=new LinkedHashMap<>();
        if(!mode.combat()) {
            // Guarding a relay never calls for backup or changes the route reward.
            if(rng.nextInt(4)!=0)squad.put("Minor",raider);
            int count=party?8+rng.nextInt(2):6+rng.nextInt(4);
            for(int i=0;i<count;i++)
                add(squad,i%3==0?light:rng.nextBoolean()?CRAWLER:LUNAR);
            return squad;
        }

        boolean finale=point.finale();
        String lead=switch(kind){
            case PASSENGER, SCIENCE -> LUNAR;
            case CARGO, SECURITY -> CUTLASS;
            case MAINTENANCE, POWER -> rng.nextBoolean()?LUNAR:CUTLASS;
        };
        leader(squad,lead);
        squad.put("Minor",mode==Mode.CROSSFIRE?BOW:raider);
        if(finale)squad.put("Minor2",narrow?LUNAR:BOW);

        // Reserve one ordinary slot for the first powered call. Cutting power first
        // removes that guard, taking the fight first still earns the extra salvage.
        boolean relay=!finale&&!run.has("HardRoute")&&point.route().nodes().stream()
                .anyMatch(node -> node.mode()==Mode.RELAY);
        int min=(finale?18:12)+(party?2:0), max=finale?22:relay?17:18;
        int count=min+rng.nextInt(max-min+1);
        for(int i=0;i<count;i++){
            String second=rng.nextBoolean()?LUNAR:CRAWLER;
            String unit=switch(mode){
                case SWARM -> i%3==0?CRAWLER:i%3==1?light:second;
                case CROSSFIRE -> i%(narrow?5:3)==0?BOW:i%2==0?raider:second;
                case HOLD -> i%6==5&&!narrow?BOW:i%3==0?raider:second;
                case SIEGE -> i%4==3&&!narrow?BOW:i%2==0?raider:second;
                case ELITE -> i%5==4&&!narrow?BOW:i%3==0?light:second;
                default -> throw new IllegalStateException("Unexpected airfield combat mode "+mode);
            };
            add(squad,unit);
        }
        if(relay&&!run.has("CutPower")){
            add(squad,narrow?LUNAR:BOW);
            run.flag("HardRoute");
        }
        return squad;
    }
}
