package com.tonywww.slashblade_sendims.worldgen.mega;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;

/** Snapshot the choices on first contact. Changes in party size never reroll a room. */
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
    private static final String CRAWLER = "ad_astra:star_crawler", LUNAR = "ad_astra:corrupted_lunarian";
    private static final String DROWNED = "minecraft:drowned", RAIDER = "minecraft:pillager";
    private static final String ROT = "undergarden:rotling", WALKER = "undergarden:rotwalker", BRUTE = "undergarden:brute";
    private static final String SLIME = "the_bumblezone:honey_slime", ROOT = "the_bumblezone:rootmin";
    private static final String CREW = "cataclysm:draugr", ELITE = "cataclysm:elite_draugr";

    private MegaCombatWaves() {}

    static long seed(ServerLevel level, MegaRoom room) {
        return level.getSeed() ^ room.id() ^ (room.slot() + 1L) * 0x9E3779B97F4A7C15L ^ room.kind().hashCode();
    }

    static ListTag plan(ServerLevel level, MegaRoom room, MegaRun run, boolean party) {
        ListTag waves = new ListTag();
        RandomSource random = RandomSource.create(seed(level, room));
        if (room.airside()) return AirfieldWaves.plan(room,run,random,party);
        if (room.role().equals("arena") && validBoss(room)) {
            if (room.site().equals("wax") && run.has("alternate")) add(waves, SLIME, ROOT, SLIME);
            add(waves, room.boss());
        } else if (room.role().equals("fight")) {
            boolean reinforce = party && random.nextBoolean();
            switch (room.site()) {
                case "well" -> {
                    CompoundTag rooms = run.data().getCompound("Combat");
                    if (rooms.getAllKeys().stream().noneMatch(k -> !rooms.getCompound(k).getBoolean("Major"))) {
                        add(waves, ZOMBIE, ZOMBIE);
                    } else add(waves, ZOMBIE, ARCHER, ZOMBIE);
                }
                case "port" -> add(waves, LUNAR, CRAWLER, random.nextBoolean() ? CRAWLER : LUNAR);
                case "tide" -> add(waves, DROWNED, RAIDER, random.nextBoolean() ? RAIDER : DROWNED);
                case "rain" -> add(waves, ROT, WALKER, random.nextBoolean() ? ROT : BRUTE);
                case "wax" -> add(waves, SLIME, ROOT, random.nextBoolean() ? ROOT : SLIME);
                case "ring" -> {
                    if (random.nextBoolean()) add(waves, CRAWLER, CRAWLER, CRAWLER);
                    else add(waves, CRAWLER, CRAWLER);
                }
                case "dock" -> add(waves, CREW, ELITE, random.nextBoolean() ? CREW : ELITE);
                default -> add(waves, ZOMBIE, ZOMBIE);
            }
            if (reinforce && !room.site().equals("well")) {
                CompoundTag first = waves.getCompound(0);
                add(waves, first.getString("0"), first.getString("1"));
            }
        } else {
            switch (room.site()) {
                case "well" -> {
                    add(waves, ARCHER, ARCHER);
                    if (party) add(waves, ZOMBIE, ZOMBIE);
                    leader(waves, ZOMBIE);
                }
                case "port" -> {
                    add(waves, CRAWLER, LUNAR, CRAWLER);
                    if (party) add(waves, LUNAR, LUNAR);
                    leader(waves, LUNAR, CRAWLER);
                }
                case "tide" -> {
                    if (party) add(waves, DROWNED, DROWNED);
                    leader(waves, DROWNED, RAIDER, RAIDER);
                }
                case "rain" -> {
                    if (run.has("isolate_crops")) add(waves, BRUTE, ROT, WALKER);
                    if (party) add(waves, ROT, WALKER);
                    leader(waves, BRUTE, WALKER);
                }
                case "wax" -> {
                    if (run.has("alternate")) add(waves, SLIME, ROOT, SLIME);
                    if (party) add(waves, ROOT, SLIME);
                    leader(waves, ROOT, SLIME);
                }
                case "ring" -> {
                    add(waves, CRAWLER, CRAWLER);
                    if (party) add(waves, CRAWLER, CRAWLER, CRAWLER);
                    leader(waves, CRAWLER, CRAWLER);
                }
                case "dock" -> {
                    add(waves, CREW, ELITE);
                    add(waves, ELITE, CREW, party ? ELITE : CREW);
                    leader(waves, ELITE);
                }
                default -> leader(waves, ZOMBIE);
            }
        }
        return waves;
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

    private static void add(ListTag waves, String... types) {
        CompoundTag wave = new CompoundTag();
        for (int i = 0; i < types.length; i++) wave.putString(Integer.toString(i), types[i]);
        waves.add(wave);
    }

    private static void leader(ListTag waves, String type, String... guards) {
        add(waves, guards);
        waves.getCompound(waves.size() - 1).putString("Leader", type);
    }
}
