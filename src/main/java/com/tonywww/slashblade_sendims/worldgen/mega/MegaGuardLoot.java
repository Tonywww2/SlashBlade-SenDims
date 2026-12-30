package com.tonywww.slashblade_sendims.worldgen.mega;

import com.tonywww.slashblade_sendims.kubejs.events.MegaGuardLootEventJS;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.wrapper.PlayerMainInvWrapper;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static mods.flammpfeil.slashblade.registry.SlashBladeItems.PROUDSOUL;
import static mods.flammpfeil.slashblade.registry.SlashBladeItems.PROUDSOUL_TINY;

/** MegaCombat.strike calls once for the credited kill after consuming the guard's roster entry. */
final class MegaGuardLoot {
    private MegaGuardLoot() {}

    // Four tiny souls make one shard. Only the first two sites pay small elites in tiny souls.
    private record Pay(RegistryObject<Item> smallItem, int small, int elite, int boss) {}

    private static final Map<String, Pay> PAY = Map.of(
            "well", new Pay(PROUDSOUL_TINY, 2, 1, 4),
            "port", new Pay(PROUDSOUL_TINY, 3, 2, 5),
            "tide", new Pay(PROUDSOUL,      1, 2, 6),
            "rain", new Pay(PROUDSOUL,      1, 3, 7),
            "wax",  new Pay(PROUDSOUL,      1, 3, 8),
            "ring", new Pay(PROUDSOUL,      2, 4, 9),
            "dock", new Pay(PROUDSOUL,      2, 5, 10)
    );

    static void award(ServerLevel level, Entity guard, ServerPlayer winner, int tier, MegaRoom room, MegaRun run) {
        if (tier < 1 || tier > 3) return;
        String site = MegaCombat.mark(guard).getString("Site");
        Pay pay = PAY.get(site);
        if (pay == null) return;

        var inventory = new PlayerMainInvWrapper(winner.getInventory());
        if (tier == 1) {
            give(level, winner, inventory, new ItemStack(pay.smallItem().get(), pay.small()));
            return;
        }
        boolean boss = tier == 3;
        // A failed mythic spawn can be replaced by a normal miner in the same roster slot.
        if (boss && room != null && room.role().equals("arena")
                && (MegaCombatWaves.APOTH.equals(room.boss()) ? guard.getPersistentData().getBoolean("apoth.boss")
                        : room.boss().equals(String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(guard.getType()))))) {
            run.flag("arenaBossDefeated");
        }
        give(level, winner, inventory, new ItemStack(PROUDSOUL.get(), boss ? pay.boss() : pay.elite()));
        if (room != null && ModList.get().isLoaded("kubejs")) {
            for (var reward : rareLoot(level, room, run, boss)) give(level, winner, inventory, reward);
        }
        if (site.equals("well") || site.equals("port")) return;

        // One workshop line advances from ingot to sphere to crystal. For a regular elite
        // the odds fall with the 3:1 recipes, keeping the expected bonus at one shard.
        int roll = boss ? 0 : level.getRandom().nextInt(36);
        if (roll >= 9) return;
        var progress = MegaRewardProgress.of(winner);
        if (progress == null || progress.tier(site) == 0) return;
        for (var batch : progress.workshop(site)) {
            int count = switch (batch.item()) {
                case "slashblade:proudsoul_ingot" -> boss ? 2 : 1;
                case "slashblade:proudsoul_sphere" -> roll < 3 ? 1 : 0;
                case "slashblade:proudsoul_crystal" -> roll == 0 ? 1 : 0;
                // One local craft on a boss: blossoms through wax, refining supplies thereafter.
                case "last_smith:sakura", "last_smith:sakura_full",
                     "last_smith:sakura_steel_ingot", "last_smith:sakura_sphere" ->
                        boss && !site.equals("ring") && !site.equals("dock") ? batch.min() : 0;
                case "kubejs:soul_filter_matrix", "kubejs:charged_soul_filter",
                     "kubejs:condensed_proudsoul_cake", "kubejs:compressed_proudsoul_cake" ->
                        boss ? batch.min() : 0;
                default -> 0;
            };
            if (count == 0) continue;
            Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(batch.item()));
            if (item != null && item != Items.AIR) give(level, winner, inventory, new ItemStack(item, count));
        }
    }

    // Only a registered Leader or Boss reaches this method. Ordinary reinforcements,
    // children, missing guards, simulated peaceful victories and repeat deaths never roll.
    private static List<ItemStack> rareLoot(ServerLevel level, MegaRoom room, MegaRun run, boolean boss) {
        String encounter;
        int rank = 0;
        int materialRank = 0;
        if (room.airside()) {
            var point = Airfield.point(room, run);
            if (point == null) return List.of();
            encounter = point.finale() ? "finale" : "combat";
        } else if (room.site().equals("port")) {
            // A named arena boss also brings a lieutenant. Only the boss owns that room's roll.
            if (room.role().equals("arena") && !boss) return List.of();
            encounter = boss || room.finale() ? "finale" : "combat";
        } else if (room.district()) {
            if (room.role().equals("elite")) {
                encounter = "elite";
            } else if (room.role().equals("vault") && run.number("wave" + room.slot()) == 1) {
                encounter = "vault";
                // Rank by credited captain deaths, even when two parties fight in parallel.
                // The previous districts counter covers sites partially cleared before the update.
                rank = Math.max(run.number("vaultCaptains"), run.number("districts")) + 1;
                run.set("vaultCaptains", rank);
                // Legacy district completions can include peaceful clears. Count only credited kills here.
                materialRank = run.number("materialCaptains") + 1;
                run.set("materialCaptains", materialRank);
            } else return List.of();
        } else {
            // Replace the two hall barrels with two chances across the central encounters.
            int used = run.number("hallCaptains");
            if (used >= 2) return List.of();
            run.set("hallCaptains", used + 1);
            encounter = "hall";
        }
        var legacy = MegaGuardLootEventJS.roll(room.site(), encounter, rank, level.getRandom());
        if (room.site().equals("port")) {
            if (!room.airside() || !encounter.equals("finale")) return legacy;
            encounter = "captain";
        }
        var extra = materials(level, room, encounter, materialRank);
        if (extra.isEmpty()) return legacy;
        var rewards = new ArrayList<>(legacy);
        rewards.addAll(extra);
        return rewards;
    }

    static void search(ServerPlayer player, MegaRoom room) {
        var level = player.serverLevel();
        var loot = materials(level, room, "search", 0);
        if (loot.isEmpty()) return;
        var inventory = new PlayerMainInvWrapper(player.getInventory());
        for (var stack : loot) give(level, player, inventory, stack);
    }

    static void addMaterials(List<ItemStack> goods, ServerPlayer player, MegaRoom room, MegaRun run) {
        var level = player.serverLevel();
        if (room.finale()) goods.addAll(materials(level, room, "core", 0));
        if (room.role().equals("arena") && run.has("arenaBossDefeated"))
            goods.addAll(materials(level, room, "bonus", 0));
    }

    // A separate stream keeps existing rolls intact and makes inventory retries deterministic.
    private static List<ItemStack> materials(ServerLevel level, MegaRoom room, String encounter, int rank) {
        if (!ModList.get().isLoaded("kubejs")) return List.of();
        long seed = level.getSeed() ^ room.id() ^ (room.slot() + 1L) * 0x9E3779B97F4A7C15L
                ^ encounter.hashCode() * 0xD1B54A32D192ED03L ^ rank;
        return MegaGuardLootEventJS.materials(room.site(), encounter, rank,
                room.airside() ? room.kind() : "", room.slot(), seed);
    }

    private static void give(ServerLevel level, ServerPlayer winner, PlayerMainInvWrapper inventory, ItemStack stack) {
        ItemStack left = ItemHandlerHelper.insertItemStacked(inventory, stack, false);
        if (left.isEmpty()) return;

        // Guard drops are suppressed. Keep just the overflow at the winner's feet, safe from combat.
        var drop = new ItemEntity(level, winner.getX(), winner.getY() + .25, winner.getZ(), left, 0, 0, 0);
        drop.setTarget(winner.getUUID());
        drop.setInvulnerable(true);
        level.addFreshEntity(drop);
    }
}
