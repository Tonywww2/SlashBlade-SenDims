package com.tonywww.slashblade_sendims.worldgen.mega;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;

import java.util.LinkedHashMap;
import java.util.Map;

/** All the guards of one point, boss or Leader first. Changes in party size never reroll a room. */
final class MegaCombatWaves {
    static final String APOTH = "apoth";
    static final String HARBINGER = "cataclysm:the_harbinger";
    static final String WARDEN = "slashblade_sendims:twilight_blade_warden";
    static final String KNIGHT = "block_factorys_bosses:underworld_knight";
    static final String QUEEN = "confluence:queen_bee";
    static final String GUARDIAN = "undergarden:forgotten_guardian";
    static final String SAMURAI = "final_samurai:samurai";
    static final String ENDER = "cataclysm:ender_guardian";

    private static final String ZOMBIE = "minecraft:zombie", ARCHER = "minecraft:skeleton";
    static final String CRAWLER = "ad_astra:star_crawler", LUNAR = "ad_astra:corrupted_lunarian";
    private static final String DROWNED = "minecraft:drowned", RAIDER = "minecraft:pillager";
    private static final String ROT = "undergarden:rotling", WALKER = "undergarden:rotwalker", BRUTE = "undergarden:brute";
    private static final String SLIME = "the_bumblezone:honey_slime", ROOT = "the_bumblezone:rootmin";
    private static final String CREW = "cataclysm:draugr", ELITE = "cataclysm:elite_draugr";

    private MegaCombatWaves() {}

    static long seed(ServerLevel level, MegaRoom room) {
        return level.getSeed() ^ room.id() ^ (room.slot() + 1L) * 0x9E3779B97F4A7C15L ^ room.kind().hashCode();
    }

    static Map<String, String> plan(ServerLevel level, MegaRoom room, MegaRun run, boolean party) {
        if (room.battle()) return ExpanseCombat.plan(room, run, party);
        Map<String, String> squad = new LinkedHashMap<>();
        RandomSource random = RandomSource.create(seed(level, room));
        if (room.airside()) return AirfieldWaves.plan(room,run,random,party);
        if (room.role().equals("arena") && validBoss(room)) {
            add(squad, room.boss());
            if (room.site().equals("wax") && run.has("alternate")) add(squad, SLIME, ROOT, SLIME);
        } else if (room.role().equals("fight")) {
            boolean reinforce = party && random.nextBoolean();
            switch (room.site()) {
                case "well" -> {
                    CompoundTag rooms = run.data().getCompound("Combat");
                    if (rooms.getAllKeys().stream().noneMatch(k -> !rooms.getCompound(k).getBoolean("Major"))) {
                        add(squad, ZOMBIE, ZOMBIE);
                    } else add(squad, ZOMBIE, ARCHER, ZOMBIE);
                }
                case "port" -> add(squad, LUNAR, CRAWLER, random.nextBoolean() ? CRAWLER : LUNAR);
                case "tide" -> add(squad, DROWNED, RAIDER, random.nextBoolean() ? RAIDER : DROWNED);
                case "rain" -> add(squad, ROT, WALKER, random.nextBoolean() ? ROT : BRUTE);
                case "wax" -> add(squad, SLIME, ROOT, random.nextBoolean() ? ROOT : SLIME);
                case "ring" -> {
                    if (random.nextBoolean()) add(squad, CRAWLER, CRAWLER, CRAWLER);
                    else add(squad, CRAWLER, CRAWLER);
                }
                case "dock" -> add(squad, CREW, ELITE, random.nextBoolean() ? CREW : ELITE);
                default -> add(squad, ZOMBIE, ZOMBIE);
            }
            if (reinforce && !room.site().equals("well")) add(squad, squad.get("0"), squad.get("1"));
        } else {
            switch (room.site()) {
                case "well" -> {
                    leader(squad, ZOMBIE);
                    add(squad, ARCHER, ARCHER);
                    if (party) add(squad, ZOMBIE, ZOMBIE);
                }
                case "port" -> {
                    leader(squad, LUNAR, CRAWLER);
                    add(squad, CRAWLER, LUNAR, CRAWLER);
                    if (party) add(squad, LUNAR, LUNAR);
                }
                case "tide" -> {
                    leader(squad, DROWNED, RAIDER, RAIDER);
                    if (party) add(squad, DROWNED, DROWNED);
                }
                case "rain" -> {
                    leader(squad, BRUTE, WALKER);
                    if (run.has("isolate_crops")) add(squad, BRUTE, ROT, WALKER);
                    if (party) add(squad, ROT, WALKER);
                }
                case "wax" -> {
                    leader(squad, ROOT, SLIME);
                    if (run.has("alternate")) add(squad, SLIME, ROOT, SLIME);
                    if (party) add(squad, ROOT, SLIME);
                }
                case "ring" -> {
                    leader(squad, CRAWLER, CRAWLER);
                    add(squad, CRAWLER, CRAWLER);
                    if (party) add(squad, CRAWLER, CRAWLER, CRAWLER);
                }
                case "dock" -> {
                    leader(squad, ELITE);
                    add(squad, CREW, ELITE, ELITE, CREW, party ? ELITE : CREW);
                }
                default -> leader(squad, ZOMBIE);
            }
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
