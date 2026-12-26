package com.tonywww.slashblade_sendims.worldgen.mega;

import com.google.common.collect.Iterables;
import dev.ftb.mods.ftbquests.quest.ServerQuestFile;
import dev.ftb.mods.ftbquests.quest.TeamData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.registries.ForgeRegistries;
import se.mickelus.tetra.TetraToolActions;
import se.mickelus.tetra.items.modular.IModularItem;
import se.mickelus.tetra.properties.IToolProvider;

import java.util.ArrayList;
import java.util.List;

/** Only exists during a payout. Quest IDs below refer to quests, never their item tasks. */
record MegaRewardProgress(ServerPlayer player, ServerQuestFile file, TeamData team) {
    private static final long NETHER = 0x5251AFEDB9C97974L;
    private static final long UNDERGARDEN = 0x35A8F36675442F8BL;
    private static final long BUMBLEZONE = 0x220AEBF0A8A46F7CL;
    private static final long ICE = 0x0026560C056CC8EBL;
    private static final long FRAME = 0x03405BC60C3EFA99L;
    private static final long PRESS = 0x34173BFDB4914CA8L;
    private static final String BEES = "productivebees:";

    static MegaRewardProgress of(ServerPlayer player) {
        var file = ServerQuestFile.INSTANCE;
        if (file == null) return null;
        var team = file.getOrCreateTeamData(player);
        return team == null ? null : new MegaRewardProgress(player, file, team);
    }

    private boolean done(long id) {
        var quest = file.getQuest(id);
        return quest != null && team.isCompleted(quest);
    }

    // plans.py / loot.py tiers, not chapter numbers. Zero leaves the entire payout available.
    int tier(String site) {
        return switch (site) {
            case "well" -> done(0x5BB642BD0BE40541L) ? 1 : 0;
            case "port" -> done(0x5D5BA71C5348297DL) ? 2 : 0;
            case "tide" -> done(0x3DA6E818573A9A69L) ? 2 : 0;
            case "rain" -> done(UNDERGARDEN) ? 3 : 0;
            case "wax" -> done(BUMBLEZONE) ? 4 : 0;
            case "ring" -> done(0x6035D1A1774B2FAFL) ? 3 : 0;
            case "dock" -> done(0x2E150AF7AD2E748BL) ? 4 : 0;
            default -> 0;
        };
    }

    record Batch(String item, int min, int max) {}

    // A crew can replenish only stock it has already handled. The chapter cap is
    // independent of gem tier (notably the ring and the nursery). No worldgen checks.
    List<Batch> workshop(String site) {
        if (site.equals("port")) return List.of();
        boolean early = site.equals("well");
        boolean refining = site.equals("ring") || site.equals("dock");
        boolean late = site.equals("wax") || refining;
        var stock = new ArrayList<Batch>(3);
        if (refining && done(0x4D0F49CE2720FBCDL)) stock.add(new Batch("slashblade:proudsoul_crystal", 1, 1));
        else if (late && done(0x11728C2FAEFCBBADL)) stock.add(new Batch("slashblade:proudsoul_sphere", 1, 2));
        else if (!early && done(0x41B8D629DFAC4BB8L)) stock.add(new Batch("slashblade:proudsoul_ingot", 1, 3));
        else stock.add(new Batch("slashblade:proudsoul", 4, 8));

        // The first blossom quest also requires the cherry sapling. Never dispense the research scrolls.
        if (!early && done(0x747934E571968BD3L)) {
            if (!site.equals("tide") && done(0x41AAF1E0C28F6B57L)) stock.add(new Batch("last_smith:sakura_sphere", 1, 1));
            else if (done(0x36E1D57516888F2EL)) stock.add(new Batch("last_smith:sakura_steel_ingot", 1, 2));
            else if (done(0x4CB6BD1E92147C7AL)) stock.add(new Batch("last_smith:sakura_full", 1, 2));
            else stock.add(new Batch("last_smith:sakura", 4, 8));
        }
        if (refining) {
            if (done(0x22B5BC001DF5366BL) || done(0x26224FED2B0F4494L))
                stock.add(new Batch("kubejs:compressed_proudsoul_cake", 1, 2));
            else if (done(0x4639784BBFB62790L)) stock.add(new Batch("kubejs:condensed_proudsoul_cake", 2, 3));
            else if (done(0x2DEB741FEFA6EEA6L)) stock.add(new Batch("kubejs:charged_soul_filter", 1, 2));
            else if (done(0x61F042CA1E41077AL)) stock.add(new Batch("kubejs:soul_filter_matrix", 1, 2));
        }

        // A boss or finale pays two distinct lines even before either optional craft is unlocked.
        if (stock.size() < 2) stock.add(switch (site) {
            case "well" -> new Batch("ae2:certus_quartz_dust", 3, 6);
            case "tide" -> new Batch("integrateddynamics:crystalized_menril_chunk", 6, 10);
            case "rain" -> new Batch("nuclearcraft:rad_x", 1, 2);
            case "wax" -> new Batch("the_bumblezone:honey_crystal_shards", 5, 8);
            case "ring" -> new Batch("nuclearcraft:borax_dust", 4, 8);
            case "dock" -> new Batch("ae2:quartz_fiber", 4, 8);
            default -> throw new IllegalArgumentException("Unknown workshop " + site);
        });
        return stock;
    }

    private boolean recipe(String id) {
        return player.serverLevel().getRecipeManager().byKey(new ResourceLocation(id)).isPresent();
    }

    private boolean craft(String id, String result) {
        var recipe = player.serverLevel().getRecipeManager().byKey(new ResourceLocation(id)).orElse(null);
        return recipe instanceof CraftingRecipe && !recipe.isIncomplete()
            && matches(recipe.getResultItem(player.serverLevel().registryAccess()), result);
    }

    private static boolean matches(ItemStack stack, String id) {
        return !stack.isEmpty() && id.equals(String.valueOf(ForgeRegistries.ITEMS.getKey(stack.getItem())));
    }

    // Read-only evidence. The offhand is neither an interaction trigger nor a payout slot.
    private Iterable<ItemStack> carried() {
        var inventory = player.getInventory();
        return Iterables.concat(inventory.items, inventory.offhand);
    }

    private boolean iron() {
        return done(0x73531FB69122489FL) || done(0x1DE54DDD04540738L);
    }

    boolean charger() {
        // replace.js replaces the two copper ingots with forge:gems/certus_quartz.
        return iron() && (done(0x62444D1CCEAAEE3FL) || done(0x6130B752208314B7L))
            && craft("ae2:network/blocks/crystal_processing_charger", "ae2:charger");
    }

    boolean centrifuge() {
        return iron() && craft(BEES + "centrifuge", BEES + "centrifuge");
    }

    boolean oreSamples() {
        // Stone and iron picks respectively, or evidence of both harvests in the quest book.
        return (done(0x2DFEC40399DF07ECL) && done(0x77521D83617F9CBAL)) || tools().mining() >= 4;
    }

    boolean beekeeper() {
        // Cage, advanced hive and breeding chamber. The later two breeding tutorials are checkmarks.
        return done(0x1A03FAD98ED51D7DL) && done(0x731F9081A52ED879L) && done(0x5CBF48D154C47731L)
            && done(NETHER) && craft(BEES + "bee_cage", BEES + "bee_cage");
    }

    boolean canBreed(String type) {
        String path = switch (type) {
            case "iron", "gold" -> "raw_materials/";
            case "redstone" -> "dusts/";
            case "diamond" -> "gems/";
            default -> null;
        };
        if (path == null || !recipe(BEES + "bee_breeding/" + path + type + "_bee")
            || !recipe(BEES + "bee_produce/" + path + type + "_bee")) return false;
        String spawn = BEES + "bee_spawning/";
        return switch (type) {
            case "iron", "gold" -> done(0x5189F5C67CC54B72L) && recipe(spawn + "crystalline_nether_quartz_nest")
                && recipe(spawn + (type.equals("iron") ? "ashy_mining_gravel_nest" : "mason_stone_nest"));
            case "redstone" -> recipe(spawn + "glowing_glowstone_nest") && recipe(spawn + "chocolate_mining_gravel_nest");
            case "diamond" -> done(0x0A68F5EE8F25F036L) && diamondComb() && recipe(spawn + "ender_end_stone_nest")
                && recipe(BEES + "bee_breeding/gems/lapis_bee") && canBreed("redstone")
                && (recipe(spawn + "blue_banded_acacia_wood_nest") || recipe(spawn + "blue_banded_cherry_wood_nest")
                    || recipe(spawn + "blue_banded_dark_oak_wood_nest"));
            default -> false;
        };
    }

    private boolean diamondComb() {
        // No species-specific FTB task. The anchor recipe consumes a diamond comb block.
        var shard = ForgeRegistries.ITEMS.getValue(new ResourceLocation("kubejs:anchor_shard"));
        if (shard != null && recipe("sdbf:anchor_shard_s4")
            && player.getStats().getValue(Stats.ITEM_CRAFTED.get(shard)) > 0) return true;
        for (ItemStack stack : carried()) {
            if (!matches(stack, BEES + "configurable_honeycomb") && !matches(stack, BEES + "configurable_comb")) continue;
            var entity = stack.getTagElement("EntityTag");
            if (entity != null && "productivebees:diamond".equals(entity.getString("type"))) return true;
        }
        return false;
    }

    String machine(boolean hot, boolean second) {
        if (!done(0x6E5EFB146C17C916L) || !done(0x41B3FA768C85DAECL)
            || !craft("pneumaticcraft:small_tank", "pneumaticcraft:small_tank")) return null;
        boolean nuclear = done(0x01E82FD52A60F607L) && done(0x1EF6714DB8D7D5A4L); // chassis, advanced plate
        boolean refinery = done(0x606961105725FF7CL) && done(FRAME) && done(0x7AE21FD78902B494L)
            && craft("sdbf:thermal_rf_coil", "thermal:rf_coil")
            && craft("thermal:machine_refinery", "thermal:machine_refinery")
            && craft("thermal:dynamo_magmatic", "thermal:dynamo_magmatic")
            && craft("sdbf:refinery", "pneumaticcraft:refinery");
        boolean plant = nuclear && done(0x31801D73AF59C8CBL) && done(PRESS)
            && craft("nuclearcraft:chemical_reactor", "nuclearcraft:chemical_reactor")
            && craft("sdbf:thermopneumatic_processing_plant", "pneumaticcraft:thermopneumatic_processing_plant");
        // No dedicated 16k task. A 1k component and calculation processor open the recursive cell recipe.
        boolean output = nuclear && done(0x18905E83262FFFE9L) && done(0x49F9A5BA316F6A3BL)
            && done(0x06FF629728CFB4CBL) && done(NETHER)
            && craft("nuclearcraft:centrifuge", "nuclearcraft:centrifuge")
            && craft("ae2:network/cells/item_storage_components_cell_4k_part", "ae2:cell_component_4k")
            && craft("ae2:network/cells/item_storage_components_cell_16k_part", "ae2:cell_component_16k")
            && craft("sdbf:refinery_output", "pneumaticcraft:refinery_output");
        // The S side keeps its process. Only the opposite side can offer a second eligible option.
        String coldLine = refinery ? "refinery" : null;
        String hotLine = plant ? "thermopneumatic_processing_plant" : null;
        String first = hot ? hotLine : coldLine;
        String other = hot ? coldLine : hotLine;
        if (first == null) first = other;
        if (second && output) return "refinery_output";
        if (second && other != null) return other;
        return first == null && output ? "refinery_output" : first;
    }

    boolean dust() {
        return done(0x5740D7EB5FC2CCB5L) && (done(0x6CF1E5C2D33B8465L) || done(0x136A040034DA340BL))
            && recipe("sdbf:permafrost_crystal_dust_s5");
    }

    boolean crystallizer() {
        // Frame, constantan, press and signalum cover the gears, hardened glass and plates.
        return done(FRAME) && done(0x7F97EF10FCEAA6D0L) && done(PRESS) && done(0x57C913F77C42AA19L)
            && craft("sdbf:thermal_rf_coil", "thermal:rf_coil")
            && craft("thermal:machine_crystallizer", "thermal:machine_crystallizer");
    }

    boolean embryo() {
        return done(ICE) && done(0x25BC926E4C3D8B02L) && done(0x3D45E2C3DAA7A648L)
            && done(0x693C912DB9E27674L) && dust() && recipe("sdbf:unmelting_ice_s5")
            && craft("sdbf:frost_crystal_embryo_s5", "kubejs:frost_crystal_embryo");
    }

    private boolean topDockMaterials() {
        return embryo() && crystallizer() && done(0x2E3E9722D50C0D8AL)
            && craft("sdbf:storm_hydrogen_crystal_s5", "kubejs:storm_hydrogen_crystal");
    }

    private record Tools(int mining, int forging) {
        boolean covers(int pick, int hammer) { return mining >= pick && forging >= hammer; }
    }

    private Tools tools() {
        int mining = 0, forging = 0;
        for (ItemStack stack : carried()) {
            if (stack.isEmpty() || !(stack.getItem() instanceof IToolProvider tool)) continue;
            if (tool instanceof IModularItem modular && modular.isBroken(stack)) continue;
            mining = Math.max(mining, tool.getToolLevel(stack, ToolActions.PICKAXE_DIG));
            forging = Math.max(forging, tool.getToolLevel(stack, TetraToolActions.hammer));
            if (mining >= 10 && forging >= 7) break;
        }
        return new Tools(mining, forging);
    }

    // Actual toolLevel / hammer_dig after tetra_builder.js, plus a completed peer material
    // from the combat sub-tier. Only consulted when the single egg roll already hit.
    List<String> eggs(String site) {
        Tools tools = tools();
        List<String> pool = new ArrayList<>(4);
        switch (site) {
            case "well", "port" -> {
                if ((done(0x1DDCE748A4EC157CL) || done(0x03804829281D036CL) || done(0x6AE2EFEC0F3BE4BEL))
                    && tools.covers(3, 1)) pool.add("dream_cat"); // diamond or emerald, 1.1.4
            }
            case "tide" -> {
                if (done(NETHER) && tools.covers(3, 1)) {
                    boolean netherite = done(0x6E48BFB52B9A0816L);
                    if (netherite || done(0x13E2CD4104E17D55L)) pool.add("stationary_matter"); // 1.3.1
                    if (netherite) pool.add("fantasy_bubble"); // 1.3.2
                }
            }
            case "rain", "wax", "ring", "dock" -> {
                // Glacio and Titan 4.1.4, including both material chains. No Deep IV gate fragment.
                if (site.equals("dock") && tools.covers(10, 7) && topDockMaterials())
                    return List.of("azure_crimson_gem", "frenzied_star_core", "uma_gem", "aether_tear");
                if (!site.equals("rain") && done(BUMBLEZONE) && done(0x0BE994ED14E4C64DL)
                    && tools.covers(9, 6)) pool.add("chaos_anchor"); // ancient wax, 3.2.1
                if (done(UNDERGARDEN) && tools.covers(8, 5)) {
                    boolean regalium = done(0x77521D83617F9CBAL);
                    if (!site.equals("wax") && (regalium || done(0x4384A4237A88E317L))) pool.add("flammable_ingot");
                    if ((site.equals("wax") || site.equals("rain")) && regalium) pool.add("endless_chronicle");
                }
            }
        }
        return pool;
    }
}
