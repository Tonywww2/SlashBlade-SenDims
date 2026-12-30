package com.tonywww.slashblade_sendims.client.bladetooltip;

import com.google.common.collect.Multimap;
import dev.shadowsoffire.apotheosis.adventure.affix.AffixHelper;
import dev.shadowsoffire.apotheosis.adventure.affix.AffixInstance;
import dev.shadowsoffire.attributeslib.api.IFormattableAttribute;
import dev.shadowsoffire.attributeslib.api.client.GatherSkippedAttributeTooltipsEvent;
import dev.shadowsoffire.attributeslib.client.AttributesLibClient;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraftforge.common.MinecraftForge;
import net.yiran.sbtetra.item.ISlashBladeTetra;
import se.mickelus.tetra.module.ItemModule;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** 攻击伤害由哪些部分组成；合计等于提示框里“攻击伤害”那一行的数字。 */
final class AttackSources {
    enum Source {
        BASE(0x93A0B2), PARTS(0x6FB7E8), SOUL(0xB58CFF), REFINE(0xFFC46B),
        SHARPNESS(0x7FE08A), PREFIX(0x4FD8D0), AFFIX(0xE45CE4), OTHER(0x7F8896);

        final int color;

        Source(int color) {
            this.color = color;
        }

        MutableComponent label() {
            return Text.lang("source." + name().toLowerCase(Locale.ROOT));
        }
    }

    /** 模块化刀的精炼加成用的编号，见 ISlashBladeTetra。 */
    private static final UUID MODULAR_REFINE = UUID.nameUUIDFromBytes(new byte[]{127, 0, 0, 11, 45, 14});

    private AttackSources() {}

    /** 算法同 AttributesLibClient 合并攻击伤害的一段；算不出来时为空。 */
    static Map<Source, Double> read(BladeInfo info, @Nullable ISlashBladeTetra tetra, TooltipFlag flag) {
        Map<Source, Double> amounts = new EnumMap<>(Source.class);
        ItemStack stack = info.stack;
        Player player = Minecraft.getInstance().player;
        IFormattableAttribute damage = (IFormattableAttribute) Attributes.ATTACK_DAMAGE;
        if (player == null || info.broken) return amounts;
        Set<UUID> skipped = new HashSet<>();
        MinecraftForge.EVENT_BUS.post(new GatherSkippedAttributeTooltipsEvent(stack, player, skipped, flag));
        List<AttributeModifier> modifiers = new ArrayList<>(AttributesLibClient
                .getSortedModifiers(stack, EquipmentSlot.MAINHAND).get(Attributes.ATTACK_DAMAGE));
        modifiers.removeIf(modifier -> skipped.contains(modifier.getId()));
        AttributeModifier weapon = null;
        for (AttributeModifier modifier : modifiers) {
            if (modifier.getId().equals(damage.getBaseUUID())) weapon = modifier;
        }
        if (weapon == null) return amounts;

        double hand = player.getAttributeBaseValue(Attributes.ATTACK_DAMAGE), total = weapon.getAmount() + hand;
        if (tetra != null) {
            double soul = Math.min(weapon.getAmount(), soul(info, tetra));
            add(amounts, Source.BASE, hand);
            add(amounts, Source.SOUL, soul);
            add(amounts, Source.PARTS, weapon.getAmount() - soul);
        } else {
            double base = Math.min(total, info.state.getBaseAttackModifier());
            add(amounts, Source.BASE, base);
            add(amounts, Source.REFINE, total - base);
        }

        Map<UUID, Source> owners = owners(info, tetra);
        double base = total;
        for (AttributeModifier modifier : modifiers) {
            if (modifier == weapon) continue;
            Operation operation = modifier.getOperation();
            double before = total, amount = modifier.getAmount();
            total += operation == Operation.ADDITION ? amount
                    : amount * (operation == Operation.MULTIPLY_BASE ? base : total);
            if (operation == Operation.ADDITION) base = total;
            if (total >= before) {
                add(amounts, owners.getOrDefault(modifier.getId(), Source.OTHER), total - before);
            } else {
                // 减少的部分按比例从已有来源里扣。
                double left = Math.max(0, total / before);
                amounts.replaceAll((source, value) -> value * left);
            }
        }
        add(amounts, Source.SHARPNESS, damage.getBonusBaseValue(stack));
        amounts.values().removeIf(amount -> amount < 0.05);
        return amounts;
    }

    private static void add(Map<Source, Double> amounts, Source source, double amount) {
        amounts.merge(source, amount, Double::sum);
    }

    /** 刀条从原来那把刀继承的伤害，算法同 ISlashBladeTetra.getModuleAttributes。 */
    private static double soul(BladeInfo info, ISlashBladeTetra tetra) {
        ItemModule blade = tetra.getModuleFromSlot(info.stack, "slashblade/blade");
        String variant = blade == null ? "" : blade.getVariantData(info.stack).key;
        double base = info.state.getBaseAttackModifier();
        if (variant.startsWith("soul_blade/")) return 0;
        return variant.equals("blade/unnamed") ? base : Math.max(0, base - 4);
    }

    private static Map<UUID, Source> owners(BladeInfo info, @Nullable ISlashBladeTetra tetra) {
        Map<UUID, Source> owners = new HashMap<>();
        if (tetra != null) {
            Multimap<Attribute, AttributeModifier> parts = tetra.getAttributeModifiersCached(info.stack);
            if (parts != null) own(owners, Source.PARTS, parts);
        }
        owners.put(MODULAR_REFINE, Source.REFINE);
        if (info.prefix != null) own(owners, Source.PREFIX, info.prefix.modifiers());
        for (AffixInstance affix : AffixHelper.getAffixes(info.stack).values()) {
            if (!affix.isValid()) continue;
            affix.addModifiers(EquipmentSlot.MAINHAND,
                    (attribute, modifier) -> owners.put(modifier.getId(), Source.AFFIX));
        }
        return owners;
    }

    private static void own(Map<UUID, Source> owners, Source source,
                            Multimap<Attribute, AttributeModifier> modifiers) {
        for (AttributeModifier modifier : modifiers.get(Attributes.ATTACK_DAMAGE)) {
            owners.put(modifier.getId(), source);
        }
    }

    /** 最多一位小数。 */
    static String number(double value) {
        String text = String.format(Locale.ROOT, "%.1f", value);
        return text.endsWith(".0") ? text.substring(0, text.length() - 2) : text;
    }
}
