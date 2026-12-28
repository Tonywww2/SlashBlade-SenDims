package com.tonywww.slashblade_sendims.worldgen.mega;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;

import java.util.LinkedHashMap;
import java.util.Map;

/** One ordered roster per encounter. The party and approach only affect the first draw. */
final class MegaCombatWaves {
    static final String APOTH = "apoth";
    static final String HARBINGER = "cataclysm:the_harbinger";
    static final String WARDEN = "slashblade_sendims:twilight_blade_warden";
    static final String KNIGHT = "block_factorys_bosses:underworld_knight";
    static final String QUEEN = "confluence:queen_bee";
    static final String GUARDIAN = "undergarden:forgotten_guardian";
    static final String SAMURAI = "final_samurai:samurai";
    static final String ENDER = "cataclysm:ender_guardian";

    static final String CRAWLER = "ad_astra:star_crawler", LUNAR = "ad_astra:corrupted_lunarian";

    // Every site needs a grounded captain, mobile front line and pressure on the back line.
    private record Unit(String close, String ranged, String flanker, String captain) {}
    private static final Map<String, Unit> TEAMS = Map.of(
            "well", new Unit("confluence:undead_miner", "minecraft:skeleton", "confluence:goblin_peon", "confluence:goblin_warrior"),
            "port", new Unit(LUNAR, "minecraft:pillager", CRAWLER, LUNAR),
            "tide", new Unit("minecraft:drowned", "minecraft:pillager", "minecraft:vindicator", "cataclysm:deepling_brute"),
            "rain", new Unit("undergarden:rotwalker", "minecraft:skeleton", "undergarden:rotling", "undergarden:brute"),
            "wax", new Unit("the_bumblezone:honey_slime", "the_bumblezone:rootmin", "the_bumblezone:honey_slime", "the_bumblezone:rootmin"),
            "ring", new Unit(CRAWLER, "minecraft:pillager", CRAWLER, LUNAR),
            "dock", new Unit("cataclysm:draugr", "minecraft:stray", "cataclysm:draugr", "cataclysm:royal_draugr")
    );

    private MegaCombatWaves() {}

    static long seed(ServerLevel level, MegaRoom room) {
        return level.getSeed() ^ room.id() ^ (room.slot() + 1L) * 0x9E3779B97F4A7C15L ^ room.kind().hashCode();
    }

    static boolean battle(MegaRoom room, MegaRun run) {
        return room.airside() ? AirfieldWaves.battle(room, run) : room.battle() || switch (room.role()) {
            case "fight", "core", "arena" -> true;
            default -> false;
        };
    }

    static boolean minor(String unit) {
        return unit.startsWith("Minor");
    }

    static int rank(String unit) {
        if (unit.equals("Leader") || unit.equals("Boss")) return 0;
        if (minor(unit)) return unit.equals("Minor") ? 1 : 2;
        return Integer.parseInt(unit);
    }

    static int tier(String unit) {
        if (unit.equals("Boss")) return 3;
        if (unit.equals("Leader")) return 2;
        return minor(unit) ? 1 : 0;
    }

    static Map<String, String> plan(ServerLevel level, MegaRoom room, MegaRun run, boolean party) {
        int phase = room.battle() ? run.number("wave" + room.slot()) : 0;
        RandomSource random = RandomSource.create(seed(level, room) + phase * 0xCA5A826395121157L);
        if (room.airside()) return AirfieldWaves.plan(room, run, random, party);
        Map<String, String> squad = new LinkedHashMap<>();
        Unit u = TEAMS.get(room.site());
        String role = room.role();
        if (!battle(room, run)) {
            if (random.nextInt(4) != 0) squad.put("Minor", random.nextBoolean() ? u.close : u.flanker);
            int rank = 6 + random.nextInt(4) + (party ? 2 : 0);
            for (int i = 0; i < rank; i++)
                add(squad, i % 4 == 2 ? u.ranged : random.nextBoolean() ? u.flanker : u.close);
            return squad;
        }

        boolean arena = role.equals("arena") && validBoss(room);
        boolean mythic = role.equals("vault") && room.site().equals("well") && phase == 1;
        if (arena) squad.put("Boss", room.boss());
        else if (mythic) squad.put("Boss", APOTH);
        else leader(squad, room.finale() && room.site().equals("dock") ? "cataclysm:elite_draugr" : u.captain);
        squad.put("Minor", role.equals("crossfire") ? u.ranged : u.flanker);
        if (role.equals("elite") || room.finale() || phase > 0) squad.put("Minor2", u.close);
        int count = switch (role) {
            case "ambush" -> 13;
            case "crossfire", "arena" -> 14;
            case "elite" -> 16;
            case "hold" -> 9 + phase;
            case "vault" -> 10 + phase * 2;
            case "core" -> 18;
            default -> 12;
        };
        count += random.nextInt(3) + (party ? 2 : 0);
        for (int i = 0; i < count; i++) {
            // Let the named boss take the first engagement before its lieutenant joins.
            if (arena && i == 6) leader(squad, u.captain);
            String guard = switch (role) {
                case "crossfire" -> i % 3 == 0 || i == 1 ? u.ranged : i % 2 == 0 ? u.flanker : u.close;
                case "ambush" -> i % 6 == 5 ? u.ranged : i % 3 == 2 ? u.close : u.flanker;
                case "hold" -> (i + phase) % 4 == 2 ? u.ranged : phase == 0 ? u.close : u.flanker;
                case "vault" -> (i + room.zone() + phase) % 3 == 0 ? u.ranged : i % 2 == 0 ? u.flanker : u.close;
                default -> i % 4 == 3 ? u.ranged : random.nextBoolean() ? u.flanker : u.close;
            };
            add(squad, guard);
        }
        if (room.finale()) {
            if (room.site().equals("wax") && run.has("alternate")) add(squad, u.close, u.ranged, u.close);
            if (room.site().equals("rain") && run.has("isolate_crops")) add(squad, u.captain, u.flanker, u.close);
        }
        return squad;
    }

    private static boolean validBoss(MegaRoom room) {
        return switch (room.site()) {
            case "well" -> APOTH.equals(room.boss());
            case "port" -> HARBINGER.equals(room.boss());
            case "tide" -> WARDEN.equals(room.boss());
            case "rain" -> KNIGHT.equals(room.boss());
            case "wax" -> QUEEN.equals(room.boss());
            case "ring" -> GUARDIAN.equals(room.boss());
            case "dock" -> SAMURAI.equals(room.boss()) || ENDER.equals(room.boss());
            default -> false;
        };
    }

    static void add(Map<String, String> squad, String... types) {
        for (String type : types) squad.put(Integer.toString(squad.size()), type);
    }

    static void leader(Map<String, String> squad, String type, String... guards) {
        squad.put("Leader", type);
        add(squad, guards);
    }
}
