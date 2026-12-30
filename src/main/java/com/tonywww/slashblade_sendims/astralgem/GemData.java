package com.tonywww.slashblade_sendims.astralgem;

import com.tonywww.deeprealm4th.astral.data.GemPayload;
import com.tonywww.deeprealm4th.astral.data.GemPayload.Affix;
import com.tonywww.deeprealm4th.astral.data.GemPayload.Operation;
import com.tonywww.deeprealm4th.astral.data.GemPayload.Stat;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** 一颗加工过的宝石：散件、填充物、徽章里的都一样。 */
public final class GemData {
    public static final String GEM = "sdbf.astral_gem", BADGE = "sdbf.astral_badge";
    private static final double[] LIMITS = {500, 200, 100};

    public final GemRule rule;
    public final GemPayload payload;
    /** 已强化次数。 */
    public final int enhanced;
    private final double[] effective = new double[3];

    private GemData(GemRule rule, GemPayload payload, int enhanced) {
        this.rule = rule;
        this.payload = payload;
        this.enhanced = enhanced;
        for (Stat stat : Stat.values()) effective[stat.ordinal()] = payload.effective(stat);
    }

    /** 物品上的宝石数据；没有时为 null。徽章取镶嵌的那颗。直接返回物品里的标签，只读。 */
    public static CompoundTag tag(ItemStack stack) {
        CompoundTag root = stack.getTag();
        if (root == null) return null;
        if (root.contains(GEM, Tag.TAG_COMPOUND)) return root.getCompound(GEM);
        CompoundTag badge = root.getCompound(BADGE);
        return badge.contains("gem", Tag.TAG_COMPOUND) ? badge.getCompound("gem") : null;
    }

    /** 没有宝石数据，或数据不合法，都返回 null。 */
    public static GemData read(ItemStack stack) {
        GemData gem = decode(tag(stack));
        if (gem == null || stack.is(AstralGems.filler()) || stack.is(AstralGems.badge())) return gem;
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals(gem.rule.item) ? gem : null;
    }

    public static GemData decode(CompoundTag tag) {
        GemPayload payload = GemPayload.decode(tag).value();
        if (payload == null) return null;
        GemRule rule = GemRules.find(payload.sourceItem(), payload.primary());
        CompoundTag extensions = tag.getCompound("extensions");
        int enhanced = extensions.getInt("enhancement_uses");
        boolean valid = !extensions.contains("enhancement_uses")
                || extensions.contains("enhancement_uses", Tag.TAG_INT) && enhanced >= 0;
        return rule == null || !valid ? null : new GemData(rule, payload, enhanced);
    }

    public static double limit(Stat stat) {
        return LIMITS[stat.ordinal()];
    }

    public double effective(Stat stat) {
        return effective[stat.ordinal()];
    }

    /** 相对上限的比例，可以超过 1。 */
    public double fraction(Stat stat) {
        return effective[stat.ordinal()] / LIMITS[stat.ordinal()];
    }

    public double highest() {
        return Math.max(fraction(Stat.SIZE), Math.max(fraction(Stat.PURITY), fraction(Stat.POLISH)));
    }

    public double lowest() {
        return Math.min(fraction(Stat.SIZE), Math.min(fraction(Stat.PURITY), fraction(Stat.POLISH)));
    }

    public int overLimit() {
        int count = 0;
        for (Stat stat : Stat.values()) if (fraction(stat) > 1) count++;
        return count;
    }

    /** 主属性占 70%，另两项各占 15%。 */
    public double efficiency(Stat main) {
        double sum = 0;
        for (Stat stat : Stat.values()) sum += fraction(stat) * (stat == main ? 0.7 : 0.15);
        return sum;
    }

    public List<Affix> affixes() {
        return payload.affixes();
    }

    public int positiveAffixes() {
        return payload.positiveNaturalAffixCount();
    }

    public int positiveAffixes(Operation operation) {
        int count = 0;
        for (Affix affix : payload.affixes()) if (affix.operation() == operation && affix.value() > 0) count++;
        return count;
    }

    public int negativeAffixes() {
        int count = 0;
        for (Affix affix : payload.affixes()) if (affix.value() < 0) count++;
        return count;
    }
}
