package com.tonywww.slashblade_sendims.compat.jei;

import com.tonywww.deeprealm4th.astral.data.GemPayload;
import com.tonywww.deeprealm4th.astral.data.GemPayload.Affix;
import com.tonywww.deeprealm4th.astral.data.GemPayload.Operation;
import com.tonywww.deeprealm4th.astral.data.GemPayload.Stat;
import com.tonywww.slashblade_sendims.astralgem.AstralGems;
import com.tonywww.slashblade_sendims.astralgem.GemProcessing;
import com.tonywww.slashblade_sendims.astralgem.GemRule;
import com.tonywww.slashblade_sendims.astralgem.GemRules;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** 星界宝石的右键操作。目标与产物列出全部宝石轮流显示，查任意一种都能找到。 */
final class GemDisplays {
    private static final String KEY = "jei.sdbf_astral.";

    private GemDisplays() {}

    static List<StackData> all() {
        List<StackData> displays = new ArrayList<>();
        List<ItemStack> gems = new ArrayList<>(), fillers = new ArrayList<>(), badges = new ArrayList<>();
        List<List<ItemStack>> raw = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        for (List<GemRule> rules : GemRules.BY_ITEM.values()) {
            GemRule rule = rules.get(0);
            ItemStack item = new ItemStack(AstralGems.item(rule.item));
            if (item.isEmpty()) continue;
            GemPayload sample = new GemPayload(rule.item, rule.primary, new GemPayload.Natural(250, 100, 50),
                    List.of(new Affix(Stat.SIZE, Operation.FLAT, -10)), List.of(), new CompoundTag());
            raw.get(rule.tier - 1).add(item);
            gems.add(GemProcessing.write(item, sample));
            fillers.add(GemProcessing.write(new ItemStack(AstralGems.filler()), sample));
            badges.add(GemProcessing.write(new ItemStack(AstralGems.badge()), sample));
        }
        for (int tier = 1; tier <= raw.size(); tier++) {
            int least = tier;
            Ingredient agents = Ingredient.of(GemProcessing.AGENTS.entrySet().stream()
                    .filter(agent -> agent.getValue().rank() >= least)
                    .map(agent -> new ItemStack(AstralGems.item(agent.getKey()))));
            displays.add(new StackData(KEY + "process", agents, raw.get(tier - 1), raw.get(tier - 1)));
        }
        GemProcessing.ENHANCERS.forEach((id, enhancer) -> {
            Stat stat = enhancer.stat();
            String key = stat == null ? "cleanse" : "enhance." + stat.name().toLowerCase(Locale.ROOT);
            displays.add(new StackData(KEY + key, Ingredient.of(AstralGems.item(id)), gems, gems));
        });
        displays.add(new StackData(KEY + "filler", Ingredient.of(Items.PAPER), gems, fillers));
        displays.add(new StackData(KEY + "embed", Ingredient.of(AstralGems.badge()), gems, badges));
        displays.add(new StackData(KEY + "extract", Ingredient.of(badges.stream()), List.of(), gems));
        return displays;
    }
}
