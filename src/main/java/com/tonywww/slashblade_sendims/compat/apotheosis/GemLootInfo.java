package com.tonywww.slashblade_sendims.compat.apotheosis;

import com.mojang.datafixers.util.Either;
import com.tonywww.slashblade_sendims.mixin.apotheosis.GemLootPoolEntryAccessor;
import com.yanny.aci.api.NumberExpr;
import com.yanny.aci.tooltip.TooltipBuilder;
import com.yanny.aci.tooltip.TooltipNode;
import com.yanny.ali.api.AliEntrypoint;
import com.yanny.ali.api.IDataNode;
import com.yanny.ali.api.IOperation;
import com.yanny.ali.api.IServerRegistry;
import com.yanny.ali.api.IServerUtils;
import com.yanny.ali.plugin.common.NodeUtils;
import com.yanny.ali.plugin.common.nodes.AlternativesNode;
import com.yanny.ali.plugin.common.nodes.DynamicNode;
import com.yanny.ali.plugin.common.nodes.EmptyNode;
import com.yanny.ali.plugin.glm.IGlobalLootModifierPlugin;
import com.yanny.ali.plugin.glm.IPageLootModifier;
import com.yanny.ali.plugin.glm.LootPage;
import com.yanny.ali.plugin.glm.Match;
import com.yanny.ali.plugin.glm.PageMatch;
import dev.shadowsoffire.apotheosis.adventure.AdventureConfig;
import dev.shadowsoffire.apotheosis.adventure.loot.GemLootModifier;
import dev.shadowsoffire.apotheosis.adventure.loot.GemLootPoolEntry;
import dev.shadowsoffire.apotheosis.adventure.loot.LootRarity;
import dev.shadowsoffire.apotheosis.adventure.loot.RarityClamp;
import dev.shadowsoffire.apotheosis.adventure.loot.RarityRegistry;
import dev.shadowsoffire.apotheosis.adventure.socket.gem.Gem;
import dev.shadowsoffire.apotheosis.adventure.socket.gem.GemRegistry;
import dev.shadowsoffire.placebo.reload.DynamicHolder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** ALI reads this optional plugin during loot analysis. No gameplay rolls or player state are changed. */
@AliEntrypoint
public final class GemLootInfo implements IGlobalLootModifierPlugin {
    private static final String KEY = "info.slashblade_sendims.gem_loot.";

    @Override
    public String getModId() {
        return "apotheosis";
    }

    @Override
    public void registerServer(IServerRegistry registry) {
        registry.registerEntry(GemLootPoolEntry.class, GemLootInfo::entry);
        registry.registerEntryTooltip(GemLootPoolEntry.class, (utils, entry) -> describe(access(entry)));
        registry.registerValueTooltip(RarityClamp.Simple.class, (utils, limits) -> range(limits));
    }

    private static GemLootPoolEntryAccessor access(GemLootPoolEntry entry) {
        return (GemLootPoolEntryAccessor) (Object) entry;
    }

    private static Component tier(LootRarity rarity) {
        if (rarity == null) return Component.translatable(KEY + "open");
        return Component.translatable("item.apotheosis.gem." + RarityRegistry.INSTANCE.getKey(rarity),
                Component.translatable(KEY + "gem"));
    }

    private static TooltipBuilder range(RarityClamp limits) {
        LootRarity min = limits.getMinRarity(), max = limits.getMaxRarity();
        return TooltipBuilder.component(min != null && min == max ? tier(min)
                : Component.translatable(KEY + "range", tier(min), tier(max)));
    }

    private static TooltipBuilder describe(GemLootPoolEntryAccessor entry) {
        boolean random = entry.sendims$gems().isEmpty();
        TooltipBuilder tip = TooltipBuilder.component(Component.translatable(KEY + (random ? "dynamic" : "pool")));
        if (entry.sendims$rarityLimit() != null) tip.add(range(entry.sendims$rarityLimit()));
        else tip.add(TooltipBuilder.component(Component.translatable(KEY + "dimension")));
        return tip;
    }

    private static IDataNode entry(IServerUtils utils, GemLootPoolEntry entry, NumberExpr chance, NumberExpr total,
                                   List<TooltipNode> chanceConditions, List<LootItemFunction> functions,
                                   List<LootItemCondition> conditions) {
        var access = access(entry);
        var limits = access.sendims$rarityLimit();
        var tip = describe(access).build();
        // Without an explicit pool or rarity clamp the real result needs the opener's level and stages.
        if (access.sendims$gems().isEmpty() || limits == null) {
            var base = NodeUtils.getChance(utils, entry, chance, total, chanceConditions);
            var actual = NodeUtils.getChance(utils, NodeUtils.getAllConditions(entry, conditions), base);
            return new DynamicNode(NodeUtils.toFloat(actual.value()), tip);
        }

        // The pool first chooses a gem, then rolls a rarity across the entire registry. Clamp afterwards.
        // Collapse rolls that lead to the same result before indexing them in JEI.
        List<Gem> gems = access.sendims$gems().stream().filter(DynamicHolder::isBound)
                .map(DynamicHolder::get).filter(gem -> gem.getWeight() > 0).toList();
        int gemWeight = gems.stream().mapToInt(Gem::getWeight).sum();
        Map<LootRarity, Integer> rarityWeights = new LinkedHashMap<>();
        for (var holder : RarityRegistry.INSTANCE.getOrderedRarities()) {
            LootRarity rarity = holder.get();
            if (rarity.getWeight() > 0) rarityWeights.merge(limits.clamp(rarity), rarity.getWeight(), Integer::sum);
        }
        int rarityWeight = rarityWeights.values().stream().mapToInt(Integer::intValue).sum();
        if (gemWeight == 0 || rarityWeight == 0) return new EmptyNode(0, tip);

        List<IDataNode> choices = new ArrayList<>();
        for (Gem gem : gems) {
            Map<LootRarity, Integer> outcomes = new LinkedHashMap<>();
            rarityWeights.forEach((rarity, weight) -> outcomes.merge(gem.clamp(rarity), weight, Integer::sum));
            outcomes.forEach((rarity, weight) -> {
                double share = (double) gem.getWeight() / gemWeight * weight / rarityWeight;
                choices.add(NodeUtils.getItemNode(utils, entry,
                        ignored -> Either.left(GemRegistry.createGemStack(gem, rarity)),
                        NumberExpr.mul(chance, NumberExpr.constant(share)), total, chanceConditions, functions, conditions));
            });
        }
        return new AlternativesNode(choices, tip);
    }

    @Override
    public void registerGlobalLootModifier(IRegistry registry) {
        registry.registerGlobalLootModifier(GemLootModifier.class, (utils, modifier) -> Optional.of(new GemTables()));
    }

    private static final class GemTables implements IPageLootModifier {
        // Apotheosis stops at the first matching rule, even when the rule disables the drop.
        private static float chance(LootPage page) {
            if (page.tableId() == null) return 0;
            for (var rule : AdventureConfig.GEM_LOOT_RULES) {
                if (rule.matches(page.tableId())) return rule.chance();
            }
            return 0;
        }

        @Override
        public PageMatch test(LootPage page) {
            return chance(page) > 0 ? new PageMatch(Match.YES, List.of()) : PageMatch.NO;
        }

        @Override
        public List<IOperation> getOperations(LootPage page, PageMatch match) {
            float chance = chance(page);
            if (chance <= 0) return List.of();
            var tip = TooltipBuilder.component(Component.translatable(KEY + "dynamic")).build();
            return List.of(new IOperation.AddOperation(stack -> true, new DynamicNode(chance, tip)));
        }
    }
}
