package com.tonywww.slashblade_sendims.astralgem;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.tonywww.deeprealm4th.astral.data.GemPayload;
import com.tonywww.deeprealm4th.astral.data.GemPayload.Affix;
import com.tonywww.deeprealm4th.astral.data.GemPayload.Operation;
import com.tonywww.deeprealm4th.astral.data.GemPayload.Stat;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 加工、强化与镶嵌的结果。只生成新物品，不动背包。 */
public final class GemProcessing {

    /** 三维与词条的抽取参数。range 越大，接近上限的概率越低。 */
    record Roll(double range, double luckScale, double luckBonus, double negativePower, int version) {}

    /** 一种加工剂。extraAffix 是第 2 到 5 条词条各自出现的概率。 */
    public record Agent(String tier, double baseSuccess, double extraAffix, double positiveAffix, double affixPower) {
        public int rank() {
            return AstralGems.TIERS.indexOf(tier) + 1;
        }

        /** 三维相对上限的平均值。 */
        public double average() {
            double sum = 0;
            for (int i = 0; i < 1000; i++) sum += dimension(this, 0, (i + 0.5) / 1000);
            return sum / 1000;
        }
    }

    /** 一种强化剂。stat 为 null 时移除全部负面词条。 */
    public record Enhancer(Stat stat, double value) {}

    public static int maxEnhancements;
    public static final Map<String, Agent> AGENTS = new LinkedHashMap<>();
    public static final Map<String, Enhancer> ENHANCERS = new LinkedHashMap<>();
    private static Roll roll;

    private GemProcessing() {}

    static void configure(JsonObject config) {
        maxEnhancements = config.get("maxEnhancements").getAsInt();
        roll = AstralGems.parse(config.getAsJsonObject("roll"), Roll.class);
        AGENTS.clear();
        ENHANCERS.clear();
        for (Map.Entry<String, JsonElement> agent : config.getAsJsonObject("agents").entrySet()) {
            AGENTS.put(agent.getKey(), AstralGems.parse(agent.getValue().getAsJsonObject(), Agent.class));
        }
        for (Map.Entry<String, JsonElement> enhancer : config.getAsJsonObject("enhancers").entrySet()) {
            JsonArray effect = enhancer.getValue().getAsJsonArray();
            ENHANCERS.put(enhancer.getKey(), effect.isEmpty() ? new Enhancer(null, 0)
                    : new Enhancer(AstralGems.stat(effect.get(0).getAsString()), effect.get(1).getAsDouble()));
        }
    }

    /** 0 到 1 之间的一次三维抽取，draw 是均匀随机数。 */
    private static double dimension(Agent agent, double luck, double draw) {
        double success = Math.log(agent.baseSuccess + roll.luckBonus * luck / (roll.luckScale + Math.abs(luck)));
        double lower = Math.exp(success * (roll.range - 1) / 2);
        double target = Math.log(lower + (1 - lower) * draw) / success;
        return (Math.sqrt(1 + 8 * roll.range * target) - 1) / (2 * (roll.range - 1));
    }

    /** 把一颗原矿加工成随机的星界宝石。 */
    public static ItemStack process(ItemStack gem, Agent agent, double luck, RandomSource random) {
        List<GemRule> rules = GemRules.BY_ITEM.get(AstralGems.id(gem));
        String primary = rules.get(random.nextInt(rules.size())).primary;
        double[] natural = new double[3];
        for (Stat stat : Stat.values()) {
            double limit = GemData.limit(stat), drawn = dimension(agent, luck, random.nextDouble());
            natural[stat.ordinal()] = Math.min(limit, 1 + Math.floor(limit * drawn));
        }
        int count = 1;
        for (int i = 0; i < 4; i++) if (random.nextDouble() < agent.extraAffix) count++;
        List<Affix> affixes = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Stat stat = Stat.values()[random.nextInt(3)];
            Operation operation = random.nextBoolean() ? Operation.FLAT : Operation.PERCENT;
            boolean positive = random.nextDouble() < agent.positiveAffix;
            double bound = operation == Operation.PERCENT ? 0.25 : GemData.limit(stat) / 10;
            double size = Math.pow(1 - random.nextDouble(), positive ? agent.affixPower : roll.negativePower);
            affixes.add(new Affix(stat, operation, bound * size * (positive ? 1 : -0.5)));
        }
        CompoundTag extensions = new CompoundTag();
        extensions.putBoolean("processed", true);
        extensions.putString("processing_tier", agent.tier);
        extensions.putInt("probability_version", roll.version);
        extensions.putInt("enhancement_uses", 0);
        return write(gem, new GemPayload(AstralGems.id(gem), primary,
                new GemPayload.Natural(natural[0], natural[1], natural[2]), affixes, List.of(), extensions));
    }

    /** 强化一次后的宝石；不能强化时由调用方先行判断。 */
    public static GemPayload enhance(GemData gem, Enhancer enhancer) {
        GemPayload old = gem.payload;
        List<Affix> affixes = old.affixes();
        List<Affix> reinforcements = new ArrayList<>(old.reinforcements());
        if (enhancer.stat == null) affixes = affixes.stream().filter(affix -> affix.value() >= 0).toList();
        else reinforcements.add(new Affix(enhancer.stat, Operation.FLAT, enhancer.value));
        CompoundTag extensions = old.extensions();
        extensions.putInt("enhancement_uses", gem.enhanced + 1);
        return new GemPayload(old.sourceItem(), old.primary(), old.natural(), affixes, reinforcements, extensions);
    }

    /** 把宝石数据写进一件物品的副本：徽章写进镶嵌位，其余直接写入。 */
    public static ItemStack write(ItemStack stack, GemPayload gem) {
        ItemStack out = stack.copyWithCount(1);
        if (out.is(AstralGems.badge())) out.getOrCreateTagElement(GemData.BADGE).put("gem", gem.encode());
        else out.getOrCreateTag().put(GemData.GEM, gem.encode());
        return out;
    }

    /** 拆下宝石后的空徽章。旧徽章把宝石名写死在物品名里，一并清掉。 */
    static ItemStack emptied(ItemStack badge) {
        ItemStack out = badge.copyWithCount(1);
        out.removeTagKey(GemData.BADGE);
        CompoundTag display = out.getTagElement("display");
        if (display != null && display.getString("Name").contains("name.sdbf_astral.badge")) out.resetHoverName();
        return out;
    }
}
