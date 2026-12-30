package com.tonywww.slashblade_sendims.worldgen.mega;

import com.tonywww.slashblade_sendims.worldgen.mega.airport.FlightRoute;
import dev.shadowsoffire.apotheosis.adventure.loot.LootRarity;
import dev.shadowsoffire.apotheosis.adventure.loot.RarityClamp;
import dev.shadowsoffire.apotheosis.adventure.loot.RarityRegistry;
import dev.shadowsoffire.apotheosis.adventure.socket.gem.Gem;
import dev.shadowsoffire.apotheosis.adventure.socket.gem.GemRegistry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/** MegaEvents verifies participation. Each interaction commits one complete main-inventory payout. */
public final class MegaRewards {
    private MegaRewards() {}

    private static final int SIDE_ROLL = 0;
    private static final int EGG_FALLBACK_ROLL = 5; // 1–3 are guaranteed, 4 is the replacement finale.
    private static final List<String> BASIC = List.of("iron", "gold", "redstone");
    private static final List<String> GEMS = List.of("ballast", "guardian", "slipstream", "breach",
        "combatant", "lunar", "solar", "splendor");
    private static final List<String> RARITIES = List.of("common", "uncommon", "rare", "epic", "mythic");

    /** Physical left/right, also used by the sample displays. Always distinct, at least one basic line. */
    public static String hiveType(long id, int choice) {
        var rng = new SplittableRandom(id ^ 0x50C0FB23D78E123BL);
        int a = rng.nextInt(3);
        int b = (a + 1 + rng.nextInt(2)) % 3;
        int basicSide = rng.nextInt(2);
        if (choice == basicSide) return BASIC.get(a);
        return rng.nextInt(3) == 0 ? "diamond" : BASIC.get(b);
    }

    private static boolean canReceive(ServerPlayer player) {
        return !(player instanceof FakePlayer) && !player.isSpectator() && player.isAlive();
    }

    public static boolean claim(ServerPlayer player, MegaRoom room, MegaRun run, int selection) {
        if (selection < 0 || selection > 1 || !room.finale() || !canReceive(player)
            || !run.cleared() || run.has("claimed")) return false;
        var progress = MegaRewardProgress.of(player);
        int tier = progress == null ? 0 : progress.tier(room.site());
        if (tier == 0) return false;

        var goods = new ArrayList<ItemStack>(18);
        var rng = new SplittableRandom(room.id() ^ 0x73AC92E5E173C036L);
        boolean alternate = run.has("alternate");
        int choice = run.number("choice");
        switch (room.site()) {
            case "well" -> {
                goods.add(item("ae2:certus_quartz_crystal", rng.nextInt(6, 11)));
                goods.add(progress.charger() ? item("ae2:charger", 1) : new ItemStack(Items.IRON_INGOT, 5));
            }
            case "port" -> {
                goods.add(item("ad_astra:desh_plate", rng.nextInt(2, 5)));
                goods.add(item("ad_astra:desh_ingot", rng.nextInt(3, 6)));
                goods.add(item("ad_astra:steel_plate", rng.nextInt(6, 11)));
                goods.add(item("thermal:iron_gear", rng.nextInt(2, 5)));
            }
            case "tide" -> {
                String type = selection == 0 ? "iron" : "gold";
                if (alternate && progress.beekeeper() && progress.canBreed(type)) goods.add(cage(type, 1));
                else beeKit(goods, progress);
            }
            case "rain" -> {
                if (run.has("isolate_crops")) {
                    goods.add(item("undergarden:gloomgourd_seeds", 4));
                    goods.add(item("nuclearcraft:radaway", 3));
                    goods.add(centrifugeOrIron(progress));
                } else if (progress.oreSamples()) {
                    goods.add(item("undergarden:raw_cloggrum", rng.nextInt(10, 17)));
                    goods.add(item("undergarden:regalium_crystal", rng.nextInt(2, 5)));
                } else {
                    goods.add(item("nuclearcraft:radaway", 4));
                }
            }
            case "wax" -> {
                int side = alternate ? selection : choice;
                String type = hiveType(room.id(), side);
                if (!progress.beekeeper()) beeKit(goods, progress);
                else {
                    if (!progress.canBreed(type)) {
                        // Prefer the other displayed basic lineage over an undisplayed replacement.
                        String other = hiveType(room.id(), 1 - side);
                        type = BASIC.contains(other) && progress.canBreed(other) ? other
                            : BASIC.stream().filter(progress::canBreed).findFirst().orElse(null);
                    }
                    if (type == null) beeKit(goods, progress);
                    else goods.add(cage(type, type.equals("diamond") ? 1 : 2));
                }
                if (alternate) goods.add(item("productivebees:bee_cage", 1));
            }
            case "ring" -> {
                String machine = progress.machine(choice == 1, alternate && selection != choice);
                if (machine == null) {
                    goods.add(item("ad_astra:steel_plate", 6));
                    goods.add(item("nuclearcraft:graphite_ingot", 8));
                } else {
                    goods.add(item("pneumaticcraft:" + machine, machine.equals("refinery_output") ? 2 : 1));
                }
            }
            case "dock" -> {
                goods.add(progress.crystallizer() ? item("thermal:machine_crystallizer", 1)
                    : item("ad_astra:steel_plate", 8));
                if (alternate && selection == 1 && progress.embryo()) goods.add(item("kubejs:frost_crystal_embryo", 2));
                else if (progress.dust()) goods.add(item("kubejs:permafrost_crystal_dust", rng.nextInt(12, 19)));
                else goods.add(item("ad_astra:ice_shard", 8));
            }
            default -> { return false; }
        }
        int rolls = room.role().equals("arena") ? 4 : 3;
        for (int roll = 1; roll <= rolls; roll++) {
            if (!addStandard(goods, room.id(), tier, roll)) return false;
        }
        addWorkshop(goods, room, progress, 1, 2);
        MegaGuardLoot.addMaterials(goods, player, room, run);
        if (!addEgg(goods, room, progress, tier) || !deliver(player, goods)) return false;
        run.flag("claimed");
        return true;
    }

    private static ItemStack item(String id, int count) {
        var item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
        return item == null || item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item, count);
    }

    private static ItemStack centrifugeOrIron(MegaRewardProgress progress) {
        return progress.centrifuge() ? item("productivebees:centrifuge", 1) : new ItemStack(Items.IRON_INGOT, 7);
    }

    private static void beeKit(List<ItemStack> goods, MegaRewardProgress progress) {
        goods.add(centrifugeOrIron(progress));
        goods.add(item("productivebees:bee_cage", 2));
        goods.add(item("productivebees:honey_treat", 4));
    }

    private static ItemStack cage(String type, int count) {
        ItemStack stack = item("productivebees:bee_cage", count);
        if (stack.isEmpty()) return stack;
        // Productive Bees 12.6 reads the root tag. A released bee gets a fresh UUID and no hive position.
        var tag = stack.getOrCreateTag();
        tag.putString("entity", "productivebees:configurable_bee");
        tag.putString("type", "productivebees:" + type);
        tag.putString("name", "entity.productivebees." + type + "_bee");
        tag.putBoolean("is_localized_name", true);
        tag.putBoolean("isProductiveBee", true);
        tag.putString("mod", "ProductiveBees");
        tag.putString("bee_type", "hive");
        tag.putInt("Age", 0);
        tag.putFloat("Health", 10.0F);
        tag.putFloat("MaxHealth", 10.0F);
        tag.putInt("bee_productivity", 0);
        tag.putInt("bee_endurance", 1);
        tag.putInt("bee_temper", 1);
        tag.putInt("bee_behavior", 0);
        tag.putInt("bee_weather_tolerance", 0);
        return stack;
    }

    private static boolean addEgg(List<ItemStack> goods, MegaRoom room, MegaRewardProgress progress, int tier) {
        int chance = switch (room.site()) {
            case "well" -> 3;
            case "port" -> 4;
            case "tide" -> 5;
            case "rain" -> 6;
            case "wax" -> 7;
            case "ring", "dock" -> 8;
            default -> 0;
        };
        var rng = new SplittableRandom(room.id() ^ 0x1A2B98B044F7716EL);
        if (rng.nextInt(100) >= chance) return true;
        var pool = progress.eggs(room.site()).stream().map(id -> item("sdbf:" + id, 1))
            .filter(stack -> !stack.isEmpty()).toList();
        if (pool.isEmpty()) return addStandard(goods, room.id(), tier, EGG_FALLBACK_ROLL);
        goods.add(pool.get(rng.nextInt(pool.size())));
        return true;
    }

    // Separate RNG so retries cannot reroll stock or perturb gems, bee selection or the egg roll.
    private static void addWorkshop(List<ItemStack> goods, MegaRoom room, MegaRewardProgress progress,
                                    int roll, int draws) {
        var stock = progress.workshop(room.site());
        if (stock.isEmpty()) return;
        var random = new SplittableRandom(room.id() ^ 0x3FC819AF5D241903L ^ (0x9E3779B97F4A7C15L * roll));
        for (int i = 0; i < draws && !stock.isEmpty(); i++) {
            var batch = stock.remove(random.nextInt(stock.size()));
            goods.add(item(batch.item(), random.nextInt(batch.min(), batch.max() + 1)));
        }
    }

    static boolean cache(ServerPlayer player, MegaRoom room, MegaRun run) {
        String flag="cache"+room.slot();
        if(!room.role().equals("side")||run.has(flag)||!canReceive(player))return false;
        var progress=MegaRewardProgress.of(player);
        int tier=progress==null?0:progress.tier(room.site());
        var goods = new ArrayList<ItemStack>(4);
        int roll = 16 + room.slot();
        if (tier == 0 || !addStandard(goods, room.id(), tier, roll)) return false;
        addWorkshop(goods, room, progress, roll, 1);
        if (!deliver(player, goods)) return false;
        run.flag(flag);
        return true;
    }

    public static void bonus(ServerPlayer player, MegaRoom room, MegaRun run) {
        if (room.finale() || !room.role().equals("arena")
            || !run.has("side_victory") || run.has("side_paid")) return;

        // MegaEvents reserves side_loot before both the kill callback and the panel retry.
        // Keep the victory, but release the reservation if no complete delivery took place.
        boolean paid = false;
        try {
            if (!canReceive(player)) return;
            var progress = MegaRewardProgress.of(player);
            int tier = progress == null ? 0 : progress.tier(room.site());
            var goods = new ArrayList<ItemStack>(5);
            if (tier == 0 || !addStandard(goods, room.id(), tier, SIDE_ROLL)) return;
            addWorkshop(goods, room, progress, SIDE_ROLL, 2);
            MegaGuardLoot.addMaterials(goods, player, room, run);
            paid = deliver(player, goods);
        } finally {
            if (paid) {
                run.flag("side_paid");
                run.flag("side_loot");
            } else if (run.has("side_loot")) {
                run.data().remove("side_loot");
                run.dirty();
            }
        }
    }

    /** Small worksite supplies, independent of the single central progression cache. */
    static boolean airfield(ServerPlayer player,long id,FlightRoute.Kind kind,boolean extra) {
        if(!canReceive(player))return false;
        long seed=id^player.serverLevel().getSeed()^0x62BA165A95A281C3L;
        var rng=new SplittableRandom(seed);
        var goods=new ArrayList<ItemStack>(4);
        switch (kind) {
            case PASSENGER -> {
                goods.add(new ItemStack(Items.BREAD, rng.nextInt(3, 6)));
                goods.add(item("ad_astra:iron_rod", rng.nextInt(1, 4)));
            }
            case CARGO -> {
                goods.add(item("ad_astra:iron_plate", rng.nextInt(2, 5)));
                goods.add(item("pipez:item_pipe", rng.nextInt(1, 4)));
            }
            case SECURITY -> {
                goods.add(new ItemStack(Items.PISTON, rng.nextInt(1, 3)));
                goods.add(new ItemStack(Items.REPEATER, rng.nextInt(1, 3)));
            }
            case SCIENCE -> {
                goods.add(item("ae2:quartz_fiber", rng.nextInt(2, 5)));
                goods.add(item("ae2:certus_quartz_crystal", rng.nextInt(2, 5)));
            }
            case POWER -> {
                goods.add(item("pipez:energy_pipe", rng.nextInt(1, 4)));
                goods.add(item("thermal:copper_gear", rng.nextInt(1, 3)));
            }
            case MAINTENANCE -> {
                goods.add(item("ad_astra:steel_plate", rng.nextInt(1, 3)));
                goods.add(item("pipez:fluid_pipe", rng.nextInt(1, 4)));
            }
        }
        if (extra) goods.add(item("ad_astra:steel_rod", 2));
        // Normal-tier salvage only. No rocket parts, rare machines or extra easter-egg rolls.
        if(rng.nextInt(5)==0) {
            if(!addStandard(goods,seed,1,7))return false;
        }else{
            goods.add(item("slashblade:proudsoul",1));
            if(rng.nextBoolean())goods.add(item("apotheosis:common_material",1));
        }
        return deliver(player,goods);
    }

    /** One complete rewards(stage) from loot.py. Never publish a partial roll. */
    private static boolean addStandard(List<ItemStack> goods, long id, int tier, int roll) {
        var rng = RandomSource.create(id ^ 0x3665CCA9F432D9C4L ^ (0x9E3779B97F4A7C15L * roll));
        goods.add(item("slashblade:proudsoul", 1 + rng.nextInt(tier + 1)));
        boolean rare = rng.nextInt(5) == 0;
        String material = RARITIES.get(rare ? tier : tier - 1);
        goods.add(item("apotheosis:" + material + "_material", rare ? 1 : 1 + rng.nextInt(2)));

        // All eight core gems have weight 10, quality 0. Cap the rolled rarity before creating the stack.
        var low = RarityRegistry.byLegacyId("common");
        var high = RarityRegistry.byLegacyId(RARITIES.get(tier - 1));
        if (!low.isBound() || !high.isBound()) return false;
        var pool = new ArrayList<Gem>(tier + 4);
        for (int i = 0; i < tier + 4; i++) {
            var gem = GemRegistry.INSTANCE.getValue(new ResourceLocation("apotheosis", "core/" + GEMS.get(i)));
            if (gem != null && gem.getMinRarity().isAtMost(high.get())) pool.add(gem);
        }
        if (pool.isEmpty()) return false;
        var gem = pool.get(rng.nextInt(pool.size()));
        var rarity = LootRarity.random(rng, 0, new RarityClamp.Simple(low, high));
        if (rarity == null) return false;
        var clamped = gem.clamp(rarity);
        if (!low.get().isAtMost(clamped) || !clamped.isAtMost(high.get())) return false;
        goods.add(GemRegistry.createGemStack(gem, clamped));
        return true;
    }

    /** Simulate stacking in the main inventory. No live stack changes until the entire batch fits. */
    private static boolean deliver(ServerPlayer player, List<ItemStack> goods) {
        if (goods.isEmpty()) return false;
        var inventory = player.getInventory();
        var slots = inventory.items.toArray(ItemStack[]::new);
        for (ItemStack reward : goods) {
            if (reward.isEmpty()) return false;
            int left = reward.getCount();
            int max = Math.min(reward.getMaxStackSize(), inventory.getMaxStackSize());
            if (max <= 0) return false;
            for (int i = 0; i < slots.length && left > 0; i++) {
                ItemStack old = slots[i];
                if (old.isEmpty() || !ItemStack.isSameItemSameTags(old, reward) || !old.isStackable()) continue;
                int space = Math.min(max, old.getMaxStackSize()) - old.getCount();
                if (space <= 0) continue;
                int n = Math.min(left, space);
                slots[i] = old.copyWithCount(old.getCount() + n);
                left -= n;
            }
            for (int i = 0; i < slots.length && left > 0; i++) {
                if (!slots[i].isEmpty()) continue;
                int n = Math.min(left, max);
                slots[i] = reward.copyWithCount(n);
                left -= n;
            }
            if (left > 0) return false;
        }
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] != inventory.items.get(i)) inventory.setItem(i, slots[i]);
        }
        inventory.setChanged();
        return true;
    }
}
