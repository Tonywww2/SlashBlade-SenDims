package com.tonywww.slashblade_sendims.tutorial;

import com.google.gson.Gson;
import mods.flammpfeil.slashblade.item.ItemSlashBlade;
import mods.flammpfeil.slashblade.item.SwordType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;
import se.mickelus.tetra.items.modular.IModularItem;
import top.theillusivec4.curios.api.CuriosApi;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.IntConsumer;

/** Wire indices are zero-based. Save keys are always namespaced lesson/scene IDs. */
final class AutoRules {
    record Entry(int index, String target, boolean ponder, boolean attached, int[] related,
                 String[] items, String[] zh, String[] en, int group, int order,
                 int steps, boolean manual, boolean confirm) {
        ResourceLocation id() { return Objects.requireNonNull(ResourceLocation.tryParse(target)); }
    }

    static final Entry[] ALL;
    static final Map<String, Integer> BY_ID = new HashMap<>();
    static final Map<String, int[]> ITEMS = new HashMap<>();

    static {
        try (var in = new InputStreamReader(Objects.requireNonNull(AutoRules.class
                .getResourceAsStream("/assets/sdbf_guide/auto.json")), StandardCharsets.UTF_8)) {
            ALL = new Gson().fromJson(in, Entry[].class);
            Map<String, List<Integer>> byItem = new HashMap<>();
            for (int i = 0; i < ALL.length; i++) {
                Entry e = ALL[i];
                if (i != e.index || BY_ID.put(e.target, i) != null) throw new IllegalStateException(e.target);
                for (String item : e.items) {
                    byItem.computeIfAbsent(item, ignored -> new ArrayList<>()).add(i);
                }
            }
            byItem.forEach((k, list) -> ITEMS.put(k, list.stream().mapToInt(Integer::intValue).toArray()));
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }

    static int idIndex(String target) {
        Integer n = BY_ID.get(target);
        if (n == null) throw new IllegalStateException("Missing guide in auto.json: " + target);
        return n;
    }

    // Named guide indices resolved directly from auto.json (never hardcoded integers).
    static final int
        QUEST_BOOK = idIndex("sdbf:quest_book"),
        AZALEA_TREE = idIndex("sdbf:azalea_tree"),
        ISLAND_HARVEST = idIndex("sdbf:island_harvest"),
        JEI_BASICS = idIndex("sdbf:jei_basics"),
        BONSAI_POT = idIndex("bonsaitrees3:bonsaipot"),
        VILLAGER_PICKUP = idIndex("sdbf:villager_pickup"),
        BREEDER = idIndex("sdbf:breeder"),
        TOFU_STONE = idIndex("sdbf:tofu_stone"),
        TOFU_METAL = idIndex("sdbf:tofu_metal"),
        TOWN_GUIDE = idIndex("sdbf:town_guide"),
        TERRA_INTRO = idIndex("sdbf:terra_intro"),
        VACANT_ROOM = idIndex("sdbf:vacant_room"),
        TOWN_MERCHANT = idIndex("sdbf:town_merchant"),
        TOWN_NURSE = idIndex("sdbf:town_nurse"),
        TERRA_COINS = idIndex("sdbf:terra_coins"),
        TOWN_GOBLIN = idIndex("sdbf:town_goblin"),
        TERRA_FISHING = idIndex("sdbf:terra_fishing"),
        ANGLER_DAILY = idIndex("sdbf:angler_daily"),
        TETRA_WORKBENCH = idIndex("tetra:basic_workbench"),
        FIND_ITEMS = idIndex("sdbf:find_items"),
        JEI_NEARBY = idIndex("sdbf:jei_nearby"),
        STORAGE_BARREL = idIndex("sdbf:storage_barrel"),
        STORAGE_CHEST = idIndex("sdbf:storage_chest"),
        STORAGE_TERMINAL = idIndex("integratedterminals:part_terminal_storage"),
        AE_ACCESS = idIndex("sdbf:ae_access"),
        INDUSTRIAL_PLATFORM = idIndex("industrial_platform:industrial_platform"),
        SPAWNER = idIndex("minecraft:spawner"),
        TOOLBELT = idIndex("sdbf:toolbelt"),
        HOLOSPHERE = idIndex("sdbf:holosphere"),
        PNEUMATIC_ARMOR = idIndex("sdbf:pneumatic_armor"),
        SHIMMER = idIndex("confluence:bottomless_shimmer_bucket"),
        TETRA_BLADE = idIndex("slashblade_sendims:tetra_blade"),
        BLADE_STAMINA = idIndex("sdbf:blade_stamina"),
        BLADE_MOVES = idIndex("sdbf:blade_moves"),
        BLADE_COMBO_A = idIndex("sdbf:blade_combo_a"),
        BLADE_COMBO_B = idIndex("sdbf:blade_combo_b"),
        BLADE_COMBO_C = idIndex("sdbf:blade_combo_c"),
        BLADE_LEADER = idIndex("sdbf:blade_leader"),
        CERT_BASICS = idIndex("sdbf:certificate_basics"),
        BLADE_PHANTOM = idIndex("sdbf:blade_phantom"),
        BLADE_SUMMON = idIndex("sdbf:blade_summon"),
        BLADE_ARTS = idIndex("sdbf:blade_arts"),
        BLADE_RESEARCH = idIndex("sdbf:blade_research"),
        BLADE_SPECIAL = idIndex("sdbf:blade_special"),
        BLADE_AERIAL = idIndex("sdbf:blade_aerial"),
        NAMELESS_PATHS = idIndex("sdbf:nameless_paths"),
        TETRA_ARMOR = idIndex("sdbf:tetra_armor"),
        ARMOR_MATH = idIndex("sdbf:armor_math"),
        ANVIL_REFINE = idIndex("sdbf:anvil_refine"),
        UMA_INTRO = idIndex("sdbf:uma_intro"),
        UMA_PEDESTAL = idIndex("umapyoi:silver_uma_pedestal"),
        UMA_SUMMON = idIndex("sdbf:uma_summon"),
        UMA_GODDESS_PONDER = idIndex("umapyoi:three_goddess"),
        UMA_GODDESS = idIndex("sdbf:uma_goddess"),
        UMA_TRAINING = idIndex("sdbf:uma_training"),
        UMA_FINALIZE = idIndex("sdbf:uma_finalize"),
        UMA_SKILL = idIndex("sdbf:uma_skill"),
        UMA_BOOKS = idIndex("sdbf:uma_books"),
        UMA_FACTORS = idIndex("sdbf:uma_factors"),
        CERT_UPGRADE = idIndex("sdbf:certificate_upgrade"),
        ESTUS = idIndex("sdbf:estus"),
        BLADE_SOUL = idIndex("sdbf:blade_soul"),
        SOUL_EXTRACTION = idIndex("sdbf:soul_extraction"),
        DEEP_SURVEY = idIndex("sdbf:deep_survey"),
        DEEP_ONE_PONDER = idIndex("biomemakeover:cracked_bricks"),
        RETURN_RITUAL = idIndex("minecraft:crying_obsidian"),
        SKELETRON = idIndex("sdbf:skeletron"),
        EVIL_BIOME = idIndex("confluence:demon_altar"),
        LIFE_CRYSTAL = idIndex("sdbf:life_crystal"),
        DEEP_DUNGEON = idIndex("sdbf:deep_dungeon"),
        TWILIGHT_PORTAL = idIndex("minecraft:diamond"),
        TWILIGHT_MINOSHROOM = idIndex("sdbf:twilight_minoshroom"),
        CLOUD_MINER = idIndex("sdbf:cloud_miner"),
        CASTLE_ROUTES = idIndex("kubejs:castle_rune_shard_violet"),
        CASTLE_KEYS = idIndex("sdbf:castle_keys"),
        AETHER_PORTAL = idIndex("aether:cold_aercloud"),
        RIFT_PLACER_PONDER = idIndex("midnight:rift_placer"),
        RIFT_PLACER_USE = idIndex("sdbf:rift_placer"),
        END_PONDER = idIndex("slashblade_sendims:blessing_petals"),
        ENTER_END = idIndex("sdbf:enter_end_realm"),
        BUMBLE_PONDER = idIndex("slashblade_sendims:the_nectar_quest"),
        ENTER_BUMBLE = idIndex("sdbf:enter_bumble"),
        BEE_SANCTUM = idIndex("sdbf:bee_sanctum"),
        BEE_SAPLING = idIndex("minecraft:bee_nest"),
        ROCKET_OXYGEN = idIndex("sdbf:rocket_oxygen"),
        COAL_POWER = idIndex("sdbf:coal_power"),
        COAL_PONDER = idIndex("ad_astra:coal_generator"),
        ELECTRIC_STEEL = idIndex("sdbf:electric_steel"),
        OXYGEN_LOADER = idIndex("sdbf:oxygen_loader"),
        OXYGEN_PONDER = idIndex("ad_astra:oxygen_loader"),
        SPACE_BREATHING = idIndex("sdbf:space_breathing"),
        ROCKET_FUEL = idIndex("sdbf:rocket_fuel"),
        POWDER_STEEL = idIndex("sdbf:powder_steel"),
        METEORITE_PONDER = idIndex("confluence:meteorite_ingot"),
        LUNAR_METEORITE = idIndex("sdbf:lunar_meteorite"),
        SCANNER = idIndex("sdbf:scanner"),
        STARGATE_DIAL = idIndex("sgjourney:sandstone_cartouche"),
        ABYDOS = idIndex("sdbf:abydos"),
        PRESSURE_STEEL = idIndex("sdbf:pressure_steel"),
        TITAN_ROUTES = idIndex("sdbf:titan_routes"),
        WORMHOLE_COORDS = idIndex("sdbf:wormhole_coords"),
        AE_INSCRIBER = idIndex("sdbf:inscriber"),
        MAHJONG_ALTAR = idIndex("riichi_mahjong_forge:mahjong_altar");

    // Internal readiness flags (never valid guide indices).
    static final int TIMER_WORLD_5M = 250, TIMER_TOFU_2M = 251;

    // Guides whose inventory/combo readiness needs server-side inventory scanning.
    static final BitSet INVENTORY_MASK = new BitSet();
    static final BitSet CURIOS_MASK = new BitSet();

    static {
        for (Entry e : ALL) {
            if (e.items().length > 0) INVENTORY_MASK.set(e.index());
        }
        for (int n : new int[]{
            TETRA_WORKBENCH, TETRA_BLADE, BLADE_STAMINA, BLADE_ARTS, TOWN_MERCHANT, TERRA_COINS,
            TWILIGHT_PORTAL, BEE_SAPLING, POWDER_STEEL, STARGATE_DIAL, ABYDOS
        }) INVENTORY_MASK.set(n);

        for (int n : new int[]{
            CERT_BASICS, DEEP_ONE_PONDER, TOOLBELT, END_PONDER, ENTER_END,
            BUMBLE_PONDER, ENTER_BUMBLE
        }) CURIOS_MASK.set(n);
    }

    static boolean valid(int i) { return i >= 0 && i < ALL.length; }
    static int index(ResourceLocation id) { return id == null ? -1 : BY_ID.getOrDefault(id.toString(), -1); }

    static String id(ItemStack s) {
        return s.isEmpty() ? "" : String.valueOf(ForgeRegistries.ITEMS.getKey(s.getItem()));
    }

    static boolean tagged(ItemStack s, String tag) {
        return s.getTags().anyMatch(t -> t.location().toString().equals(tag));
    }

    static boolean hammer(ItemStack s) {
        if (!id(s).equals("tetra:modular_double") || !s.hasTag()) return false;
        var n = s.getTag();
        return n.getString("double/head_left").contains("hammer") || n.getString("double/head_right").contains("hammer")
            || n.getString("double/head_left_material").contains("hammer") || n.getString("double/head_right_material").contains("hammer");
    }

    static boolean blade(ItemStack s) {
        return !s.isEmpty() && s.getCapability(ItemSlashBlade.BLADESTATE).isPresent();
    }

    static boolean hasPowerBlade(ItemStack s) {
        return blade(s) && EnchantmentHelper.getItemEnchantmentLevel(Enchantments.POWER_ARROWS, s) > 0;
    }

    static boolean isEnchantedOrBewitchedBlade(ItemStack s) {
        if (!blade(s)) return false;
        EnumSet<SwordType> types = SwordType.from(s);
        return types.contains(SwordType.ENCHANTED) || types.contains(SwordType.BEWITCHED);
    }

    static boolean hasThousandKillBlade(ItemStack s) {
        if (s.isEmpty()) return false;
        var state = s.getCapability(ItemSlashBlade.BLADESTATE).orElse(null);
        return state != null && state.getKillCount() >= 1000;
    }

    static boolean canExtractSoul(ItemStack s) {
        if (s.isEmpty() || !id(s).equals("slashbladetetra:slashblade")) return false;
        var tag = s.getTag();
        if (tag == null || tag.getString("slashblade/soul").isEmpty()) return false;
        var state = s.getCapability(ItemSlashBlade.BLADESTATE).orElse(null);
        return state != null && state.getProudSoulCount() > 0 && IModularItem.isHoneable(s);
    }

    static boolean spaceBreathing(ItemStack stack) {
        return stack.hasTag() && EnchantmentHelper.getEnchantments(stack).entrySet().stream()
            .anyMatch(e -> e.getValue() > 0 && "ad_astra_giselle_addon:space_breathing"
                .equals(String.valueOf(ForgeRegistries.ENCHANTMENTS.getKey(e.getKey()))));
    }

    static boolean isStargateId(String k) {
        return k.startsWith("sgjourney:") && k.endsWith("_stargate");
    }

    static boolean isCartoucheId(String k) {
        return k.startsWith("sgjourney:") && k.endsWith("_cartouche");
    }

    static boolean isPressureChamberBlock(String k) {
        return k.equals("pneumaticcraft:pressure_chamber_wall")
            || k.equals("pneumaticcraft:pressure_chamber_glass")
            || k.equals("pneumaticcraft:pressure_chamber_valve")
            || k.equals("pneumaticcraft:pressure_chamber_interface");
    }

    static boolean isBarrel(ItemStack s, String k) {
        return k.equals("minecraft:barrel")
            || k.startsWith("sophisticatedstorage:") && (k.endsWith(":barrel") || k.endsWith("_barrel")
                 || k.matches("sophisticatedstorage:limited_(?:copper_|iron_|gold_|diamond_|netherite_)?barrel_[1-4]"))
            || tagged(s, "forge:barrels") || tagged(s, "forge:barrels/wooden");
    }

    static boolean isChest(ItemStack s, String k) {
        return k.equals("minecraft:chest") || k.equals("minecraft:trapped_chest")
            || k.startsWith("sophisticatedstorage:") && (k.endsWith(":chest") || k.endsWith("_chest"))
            || tagged(s, "forge:chests") || tagged(s, "forge:chests/wooden");
    }

    static boolean isUmaBook(String k) {
        return k.equals("umapyoi:skill_book")
            || k.startsWith("umapyoi:") && (k.endsWith("_low_item") || k.endsWith("_mid_item") || k.endsWith("_high_item"));
    }

    private static void emit(int n, BitSet needed, IntConsumer out) {
        if (valid(n) && (needed == null || needed.get(n))) out.accept(n);
    }

    private static void emitAll(int[] list, BitSet needed, IntConsumer out) {
        if (list == null) return;
        for (int n : list) emit(n, needed, out);
    }

    /** Emit every guide index matched directly by this stack, skipping guides not in {@code needed}. */
    static void matchItems(ItemStack s, BitSet needed, IntConsumer out) {
        if (s == null || s.isEmpty()) return;
        String k = id(s);
        emitAll(ITEMS.get(k), needed, out);

        var tag = s.getTag();
        if (k.equals("midnight:rift_placer") && tag != null && tag.getBoolean("sdbf.midnight")) {
            emit(RIFT_PLACER_USE, needed, out);
        }
        if (k.equals("minecraft:filled_map") && tag != null
                && "sdbf:deep_realm_1/dungeon".equals(tag.getCompound("sbsdQuillTarget").getString("structure"))) {
            emit(DEEP_DUNGEON, needed, out);
        }
        if ((needed == null || needed.get(ESTUS)) && k.startsWith("slashblade_sendims:estus_flask_")) {
            emit(ESTUS, needed, out);
        }
        if ((needed == null || needed.get(TERRA_FISHING)) && k.startsWith("confluence:")
                && (k.endsWith("_fishing_pole") || k.endsWith("_fishing_rod") || k.endsWith("_fishing_hook"))) {
            emit(TERRA_FISHING, needed, out);
        }
        if ((needed == null || needed.get(STORAGE_BARREL)) && isBarrel(s, k)) {
            emit(STORAGE_BARREL, needed, out);
        }
        if ((needed == null || needed.get(STORAGE_CHEST)) && isChest(s, k)) {
            emit(STORAGE_CHEST, needed, out);
        }
        if ((needed == null || needed.get(UMA_BOOKS)) && isUmaBook(k)) {
            emit(UMA_BOOKS, needed, out);
        }
        if ((needed == null || needed.get(CERT_UPGRADE)) && s.getTags().anyMatch(
                t -> t.location().getNamespace().equals("slashblade_sendims")
                     && (t.location().getPath().startsWith("drc_health_material")
                         || t.location().getPath().startsWith("drc_damage_material")))) {
            emit(CERT_UPGRADE, needed, out);
        }
        if ((needed == null || needed.get(STARGATE_DIAL) || needed.get(ABYDOS)) && isStargateId(k)) {
            emit(STARGATE_DIAL, needed, out);
            emit(ABYDOS, needed, out);
        } else if ((needed == null || needed.get(STARGATE_DIAL)) && isCartoucheId(k)) {
            emit(STARGATE_DIAL, needed, out);
        }
    }

    static final class Inventory {
        final Set<Integer> ready = new HashSet<>();
        private final BitSet needed;
        private boolean hasHammer, hasTable, hasFlower, hasSapling, hasIronDust, hasCharcoalDust, hasDiamond;
        private long copper, silver, gold, platinum;

        Inventory(BitSet needed) {
            this.needed = needed;
        }

        void add(ItemStack s) {
            if (s == null || s.isEmpty()) return;
            matchItems(s, needed, ready::add);
            String k = id(s);
            if (needed.get(TETRA_WORKBENCH)) {
                if (k.equals("minecraft:crafting_table")) hasTable = true;
                else if (!hasHammer && hammer(s)) hasHammer = true;
            }
            if (needed.get(TETRA_BLADE) && !ready.contains(TETRA_BLADE) && tagged(s, "slashbladetetra:replacement")) {
                ready.add(TETRA_BLADE);
            }
            if (needed.get(BLADE_STAMINA) && !ready.contains(BLADE_STAMINA) && blade(s)) {
                ready.add(BLADE_STAMINA);
            }
            if (needed.get(BLADE_ARTS) && !ready.contains(BLADE_ARTS) && isEnchantedOrBewitchedBlade(s)) {
                ready.add(BLADE_ARTS);
            }
            if (needed.get(TWILIGHT_PORTAL) && !hasDiamond && k.equals("minecraft:diamond")) {
                hasDiamond = true;
            }
            if (needed.get(BEE_SAPLING)) {
                if (!hasFlower && tagged(s, "minecraft:flowers")) hasFlower = true;
                if (!hasSapling && tagged(s, "minecraft:saplings")) hasSapling = true;
            }
            if (needed.get(POWDER_STEEL)) {
                if (k.equals("thermal:iron_dust")) hasIronDust = true;
                else if (k.equals("nuclearcraft:charcoal_dust")) hasCharcoalDust = true;
            }
            if (needed.get(TOWN_MERCHANT) || needed.get(TERRA_COINS)) {
                switch (k) {
                    case "confluence:copper_coin" -> copper += s.getCount();
                    case "confluence:silver_coin" -> silver += s.getCount();
                    case "confluence:gold_coin" -> gold += s.getCount();
                    case "confluence:platinum_coin" -> platinum += s.getCount();
                    default -> {}
                }
            }
        }

        Set<Integer> finish(Player p) {
            if (needed.get(TETRA_WORKBENCH) && hasHammer && hasTable) ready.add(TETRA_WORKBENCH);
            if (needed.get(TWILIGHT_PORTAL) && hasDiamond && p.level().dimension() == Level.OVERWORLD) {
                ready.add(TWILIGHT_PORTAL);
            }
            if (needed.get(BEE_SAPLING) && hasFlower && hasSapling) ready.add(BEE_SAPLING);
            if (needed.get(POWDER_STEEL) && hasIronDust && hasCharcoalDust) ready.add(POWDER_STEEL);
            if (needed.get(TOWN_MERCHANT) || needed.get(TERRA_COINS)) {
                long money = net.minecraftforge.fml.ModList.get().isLoaded("confluence") ? Coins.bank(p) : 0L;
                money += copper + 100L * silver + 10000L * gold + 1000000L * platinum;
                if (needed.get(TERRA_COINS) && money >= 100L) ready.add(TERRA_COINS);
                if (needed.get(TOWN_MERCHANT) && money >= 5000L) ready.add(TOWN_MERCHANT);
            }
            return ready;
        }
    }

    // Keep Confluence classes out of the guide runtime on installations without the mod.
    private static final class Coins {
        static long bank(Player p) {
            return org.confluence.mod.common.attachment.PlayerPiggyBankContainer.of(p).getTotalMoney();
        }
        static void add(Player p, Inventory inventory) {
            org.confluence.mod.common.attachment.ExtraInventory.of(p).getAllCoins().forEach(inventory::add);
        }
    }

    /** Scan only the guides still in {@code needed}. Returns empty immediately when nothing remains to watch. */
    static Set<Integer> scan(Player p, BitSet needed) {
        if (needed == null || needed.isEmpty()) return Set.of();
        Inventory result = new Inventory(needed);
        var inv = p.getInventory();
        for (int n = 0; n < inv.getContainerSize(); n++) result.add(inv.getItem(n));
        if ((needed.get(TOWN_MERCHANT) || needed.get(TERRA_COINS))
                && net.minecraftforge.fml.ModList.get().isLoaded("confluence")) {
            Coins.add(p, result);
        }
        if (needed.intersects(CURIOS_MASK)) {
            CuriosApi.getCuriosInventory(p).ifPresent(h -> {
                var worn = h.getEquippedCurios();
                for (int i = 0; i < worn.getSlots(); i++) result.add(worn.getStackInSlot(i));
            });
        }
        return result.finish(p);
    }
}
