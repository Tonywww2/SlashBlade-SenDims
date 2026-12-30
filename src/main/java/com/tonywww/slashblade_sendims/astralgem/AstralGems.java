package com.tonywww.slashblade_sendims.astralgem;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.tonywww.deeprealm4th.astral.AstralFillers;
import com.tonywww.deeprealm4th.astral.EffectScope;
import com.tonywww.deeprealm4th.astral.FillerContext;
import com.tonywww.deeprealm4th.astral.FillerDefinition;
import com.tonywww.deeprealm4th.astral.ScoreType;
import com.tonywww.deeprealm4th.astral.data.GemPayload.Stat;
import com.tonywww.deeprealm4th.astral.node.FillerNode;
import com.tonywww.deeprealm4th.astral.process.AstralDataPredicates;
import com.tonywww.deeprealm4th.astral.process.AstralTransforms;
import com.tonywww.deeprealm4th.astral.score.BigScoreSheet;
import com.tonywww.deeprealm4th.astral.tooltip.FillerPresentations;
import com.tonywww.slashblade_sendims.client.astralgem.GemClient;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 星界宝石系统的入口：接收 KubeJS 启动脚本给出的目录、数值与加工配置，并向 DeepRealmTheForth 注册填充物与徽章。
 * 三个配置方法按 catalog、balance、processing 的顺序调用；重载启动脚本后立即生效。
 */
public final class AstralGems {
    public static final String FILLER = "kubejs:astral_gem_filler", BADGE = "kubejs:astral_gem_badge";
    public static final List<String> TIERS = List.of("low", "mid", "high");
    static final List<String> PRIMARIES = List.of("alpha", "beta", "gamma", "delta");

    /** 徽章加成 = coefficient × ln(1 + 分数 / scoreScale) × 效率修正 × 属性系数；两条以上加成时再乘 multiFactor。 */
    record BadgeFormula(double coefficient, double scoreScale, double referenceEfficiency, double efficiencyPower,
                        double multiFactor) {}

    private static BadgeFormula formula;
    private static Item filler, badge;

    private AstralGems() {}

    public static void init(IEventBus bus) {
        bus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(AstralGems::register));
        MinecraftForge.EVENT_BUS.register(GemInteractions.class);
        MinecraftForge.EVENT_BUS.register(GemStatePacket.class);
        MinecraftForge.EVENT_BUS.register(GemCommand.class);
        if (FMLEnvironment.dist.isClient()) GemClient.init(bus);
    }

    private static void register() {
        AstralFillers.register(FILLER, FillerDefinition.builder().readOnlySnapshot()
                .node(AstralGems::fillerNode).build());
        AstralFillers.register(BADGE, FillerDefinition.builder().readOnlySnapshot().node(AstralGems::badgeNode)
                .effectGroup("sdbf:astral_gem_badge", EffectScope.PLAYER).bigMedal(AstralGems::applyBadge).build());
        for (String item : GemRules.BY_ITEM.keySet()) {
            FillerPresentations.registerFoil(item, stack -> GemData.tag(stack) != null);
        }
        // 组合锻造里不比对 NBT 的材料必须带一个数据条件；物品本身已由 stack 核对，这里一律通过。
        AstralDataPredicates.register("sdbf:any_data", stack -> true);
        AstralTransforms.register("sdbf:astral_container_upgrade", context -> true,
                context -> AstralTransforms.previewItem(upgrade(context)),
                context -> AstralTransforms.producedItem(upgrade(context)));
    }

    private static ItemStack upgrade(AstralTransforms.ProcessContext context) {
        return ContainerUpgrade.upgrade(context.source("body"), context.template());
    }

    private static FillerNode fillerNode(FillerContext context) {
        GemData gem = GemData.read(context.filler());
        if (gem == null) return FillerNode.invalid("invalid_gem");
        GemRule rule = gem.rule;
        return FillerNode.builder().kindKey(rule.item).variantKey(rule.primary)
                .ruleKey("sdbf:gem/" + rule.number + "/" + rule.primary).role(rule.role.name().toLowerCase(Locale.ROOT))
                .intrinsic((ctx, data, out) -> GemCalc.intrinsic(gem, ctx, out))
                .reads((ctx, data) -> GemCalc.reads(rule, ctx))
                .calculate((ctx, data, inputs, out) -> GemCalc.run(gem, ctx, inputs, out)).build();
    }

    private static FillerNode badgeNode(FillerContext context) {
        GemData gem = GemData.read(context.filler());
        if (gem == null) return FillerNode.invalid("invalid_gem");
        return FillerNode.builder().kindKey(BADGE).variantKey(gem.payload.identity()).ruleKey("sdbf:gem_badge")
                .role("badge").build();
    }

    private static void applyBadge(FillerContext context, BigScoreSheet scores, FillerDefinition.AttributeWriter out) {
        GemData gem = GemData.read(context.filler());
        for (GemRule.Channel channel : gem.rule.badge) {
            double score = 0;
            for (int type : channel.scores()) score += scores.get(ScoreType.values()[type]).toFiniteDouble();
            double bonus = badgeBonus(gem, channel, score);
            if (channel.multiply()) out.multiplyTotal(channel.attribute(), bonus);
            else out.add(channel.attribute(), bonus);
        }
    }

    public static double badgeBonus(GemData gem, GemRule.Channel channel, double score) {
        double quality = Math.log1p(gem.efficiency(gem.rule.badgeMain)) / Math.log1p(formula.referenceEfficiency);
        double bonus = formula.coefficient * Math.log1p(score / formula.scoreScale)
                * Math.pow(quality, formula.efficiencyPower) * channel.factor();
        return gem.rule.badge.size() > 1 ? bonus * formula.multiFactor : bonus;
    }

    // ---- 供 KubeJS 启动脚本调用 ----

    /** 编号: [物品, 阶级, 各字母的徽章]，徽章写作 '主属性 分数>属性 分数+分数>属性'。 */
    public static void catalog(JsonObject gems) {
        Map<String, List<GemRule>> items = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> entry : gems.entrySet()) {
            JsonArray row = entry.getValue().getAsJsonArray();
            String item = row.get(0).getAsString();
            List<GemRule> rules = new ArrayList<>();
            for (int i = 2; i < row.size(); i++) {
                GemRule rule = rule(entry.getKey() + ":" + PRIMARIES.get(i - 2));
                rule.item = item;
                rule.tier = TIERS.indexOf(row.get(1).getAsString()) + 1;
                rule.badgeText = row.get(i).getAsString();
                rules.add(rule);
            }
            items.put(item, rules);
        }
        GemRules.TABLE.forEach((key, rule) -> {
            if (rule.item.isEmpty() || rule.tier == 0) throw new IllegalArgumentException("catalog 缺少 " + key);
        });
        GemRules.BY_ITEM = items;
    }

    public static void balance(JsonObject config) {
        JsonObject overrides = config.getAsJsonObject("overrides"), attributes = config.getAsJsonObject("attributes");
        overrides.keySet().forEach(AstralGems::rule);
        for (GemRule rule : GemRules.TABLE.values()) {
            JsonObject numbers = config.getAsJsonObject("rules").deepCopy();
            JsonObject own = overrides.getAsJsonObject(rule.key);
            if (own != null) own.entrySet().forEach(entry -> numbers.add(entry.getKey(), entry.getValue()));
            rule.p = parse(numbers, GemRule.Params.class);
            rule.numbers = numbers;
            String[] words = rule.badgeText.split(" ");
            rule.badgeMain = stat(words[0]);
            rule.badge = Arrays.stream(words).skip(1).map(text -> channel(text, attributes)).toList();
        }
        formula = parse(config.getAsJsonObject("badge"), BadgeFormula.class);
    }

    public static void processing(JsonObject config) {
        GemProcessing.configure(config);
    }

    private static GemRule.Channel channel(String text, JsonObject attributes) {
        String label = text.substring(text.indexOf('>') + 1);
        if (!attributes.has(label)) throw new IllegalArgumentException("balance.attributes 缺少 " + label);
        JsonArray attribute = attributes.getAsJsonArray(label);
        int[] scores = text.substring(0, text.indexOf('>')).chars().filter(c -> c != '+')
                .map(GemRules.LETTERS::indexOf).toArray();
        return new GemRule.Channel(scores, label, attribute.get(0).getAsString(),
                attribute.get(1).getAsString().equals("multiply"), attribute.get(2).getAsDouble());
    }

    private static GemRule rule(String key) {
        GemRule rule = GemRules.TABLE.get(key);
        if (rule == null) throw new IllegalArgumentException("没有这条规则：" + key);
        return rule;
    }

    static Stat stat(String name) {
        return Stat.valueOf(name.toUpperCase(Locale.ROOT));
    }

    /** 配置的键必须与字段一一对应，漏写或写错时直接报出来。 */
    static <T extends Record> T parse(JsonObject json, Class<T> type) {
        Set<String> names = Arrays.stream(type.getRecordComponents()).map(RecordComponent::getName)
                .collect(Collectors.toSet());
        if (!json.keySet().equals(names)) {
            throw new IllegalArgumentException(type.getSimpleName() + " 需要 " + names + "，实际是 " + json.keySet());
        }
        return new Gson().fromJson(json, type);
    }

    // ---- 物品 ----

    public static Item filler() {
        return filler == null ? filler = item(FILLER) : filler;
    }

    public static Item badge() {
        return badge == null ? badge = item(BADGE) : badge;
    }

    public static Item item(String id) {
        return BuiltInRegistries.ITEM.get(new ResourceLocation(id));
    }

    public static String id(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    /** 加工过的宝石、填充物、徽章的物品名：宝石名加字母。与本系统无关时为 null。 */
    public static Component name(ItemStack stack) {
        CompoundTag tag = GemData.tag(stack);
        GemRule rule = tag == null ? null : GemRules.find(tag.getString("source_item"), tag.getString("primary"));
        if (rule == null) return null;
        String kind = stack.is(filler()) ? "filler" : stack.is(badge()) ? "badge" : "gem";
        return Component.translatable("name.sdbf_astral." + kind, item(rule.item).getDescription(), rule.letter());
    }
}
