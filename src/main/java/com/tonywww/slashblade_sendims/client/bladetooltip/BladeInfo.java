package com.tonywww.slashblade_sendims.client.bladetooltip;

import com.google.common.collect.Multimap;
import com.tonywww.slashblade_sendims.client.bladetooltip.AttackSources.Source;
import com.tonywww.slashblade_sendims.client.bladetooltip.Draw.Chip;
import dev.shadowsoffire.apotheosis.adventure.affix.AffixHelper;
import dev.shadowsoffire.apotheosis.adventure.loot.LootRarity;
import dev.shadowsoffire.attributeslib.api.IFormattableAttribute;
import mods.flammpfeil.slashblade.capability.slashblade.ISlashBladeState;
import mods.flammpfeil.slashblade.item.ItemSlashBlade;
import mods.flammpfeil.slashblade.item.SwordType;
import mods.flammpfeil.slashblade.registry.SpecialEffectsRegistry;
import mods.flammpfeil.slashblade.registry.specialeffects.SpecialEffect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.INBTSerializable;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;
import net.yiran.sbtetra.item.ISlashBladeTetra;
import se.mickelus.tetra.items.modular.IModularItem;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** 一把拔刀剑在提示框里要写的内容。 */
final class BladeInfo {
    /** 汇流来世的词缀。 */
    record Prefix(Component name, boolean good, Multimap<Attribute, AttributeModifier> modifiers) {}

    /** 特殊效果；level 为 0 表示没有等级要求。 */
    record Effect(Component name, @Nullable Component description, int level, boolean active) {}

    /** 电量一类的储量。 */
    record Power(Component label, Component amount, float ratio, int color) {}

    private static final boolean CONFLUENCE = ModList.get().isLoaded("confluence");

    final ItemStack stack;
    final ISlashBladeState state;
    final BladeLines lines;
    final EnumSet<SwordType> types;
    final boolean broken;
    /** 剩余耐久与上限；上限为 0 表示没有耐久。 */
    final int durability, maxDurability;
    @Nullable final LootRarity rarity;
    @Nullable final Prefix prefix;
    final List<Chip> chips = new ArrayList<>();
    final List<Power> powers = new ArrayList<>();
    final List<Effect> effects = new ArrayList<>();
    final List<BladePart> parts;
    final List<Mythic.Affix> affixes;
    final List<Mythic.Socket> sockets;
    final Map<Source, Double> sources;

    BladeInfo(ItemStack stack, ISlashBladeState state, BladeLines lines, TooltipFlag flag) {
        this.stack = stack;
        this.state = state;
        this.lines = lines;
        types = SwordType.from(stack);
        broken = types.contains(SwordType.BROKEN);
        maxDurability = stack.isDamageableItem() ? stack.getMaxDamage() : 0;
        durability = Math.max(0, maxDurability - stack.getDamageValue());
        rarity = AffixHelper.hasAffixes(stack) && AffixHelper.getRarity(stack).isBound()
                ? AffixHelper.getRarity(stack).get() : null;
        prefix = CONFLUENCE ? ConfluencePrefix.read(stack) : null;
        ISlashBladeTetra tetra = stack.getItem() instanceof ISlashBladeTetra modular ? modular : null;
        parts = tetra == null ? List.of() : BladePart.read(stack, tetra);
        affixes = rarity == null ? List.of() : Mythic.affixes(stack, flag);
        sockets = Mythic.sockets(stack);
        sources = AttackSources.read(this, tetra, flag);
        readChips(tetra != null);
        readEffects();
        if (prefix == null) return;
        // 词缀的攻击加成已经并进攻击伤害，单独再写一行。
        for (AttributeModifier modifier : prefix.modifiers.get(Attributes.ATTACK_DAMAGE)) {
            lines.addAttack(IFormattableAttribute.toComponent(Attributes.ATTACK_DAMAGE, modifier, flag));
        }
    }

    private void readChips(boolean modular) {
        IEnergyStorage energy = stack.getCapability(ForgeCapabilities.ENERGY).orElse(null);
        boolean charging = false;
        if (modular) chip("modular", 0x8FB8FF);
        if (energy != null && energy.getMaxEnergyStored() > 0) {
            chip("power", 0x5FE3B8);
            power("energy", energy.getEnergyStored(), energy.getMaxEnergyStored(), " FE", 0x3FD6A4);
            charging = energy instanceof INBTSerializable<?> saved && saved.serializeNBT() instanceof CompoundTag tag
                    && tag.getBoolean("isPowered");
        }
        ResourceLocation item = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (item != null && item.getNamespace().equals("tofucraft")) chip("tofu", 0xEFE7CF);
        if (lines.tofu != null && lines.tofu.length > 1 && lines.tofu[0] instanceof Number now
                && lines.tofu[1] instanceof Number most) {
            power("tofu_energy", now.intValue(), most.intValue(), "", 0xEFE7CF);
        }
        if (broken) chips.add(new Chip(Text.lang("broken"), Draw.BAD, true));
        if (((ItemSlashBlade) stack.getItem()).isDestructable(stack)) chip("vanish", 0xFFB86B);
        if (charging) chip("charging", 0xB6F56B);
        if (modular && IModularItem.isHoneable(stack)) chip("hone", Draw.GOOD);
    }

    private void chip(String key, int color) {
        chips.add(new Chip(Text.lang(key), color, false));
    }

    private void power(String key, int now, int most, String unit, int color) {
        Component amount = Component.literal(amount(now) + " / " + amount(most) + unit);
        powers.add(new Power(Text.lang(key), amount, most <= 0 ? 0 : (float) now / most, color));
    }

    /** 中文里十万以上写成“万”，其他语言没有这个词条，照常分节。 */
    private static String amount(int value) {
        String key = "tooltip.slashblade_sendims.blade.ten_thousand";
        if (value < 100_000 || !I18n.exists(key)) return String.format(Locale.ROOT, "%,d", value);
        return I18n.get(key, AttackSources.number(value / 10_000.0));
    }

    private void readEffects() {
        Player player = Minecraft.getInstance().player;
        for (ResourceLocation id : state.getSpecialEffects()) {
            SpecialEffect effect = SpecialEffectsRegistry.REGISTRY.get().getValue(id);
            if (effect == null) continue;
            int level = effect.getRequestLevel();
            effects.add(new Effect(effect.getDescription(), describe(effect.getDescriptionId()), level,
                    player == null || SpecialEffect.isEffective(effect, player.experienceLevel)));
        }
    }

    /** SA 与 SE 的说明写在名字词条后加 .desc 的词条里。 */
    @Nullable
    static Component describe(String key) {
        return I18n.exists(key + ".desc") ? Component.translatable(key + ".desc") : null;
    }

    /** 附过魔才能用 SA。 */
    boolean artReady() {
        return !sealed() && (types.contains(SwordType.ENCHANTED) || types.contains(SwordType.BEWITCHED));
    }

    boolean sealed() {
        return types.contains(SwordType.SEALED);
    }

    TextColor nameColor() {
        if (rarity != null) return rarity.getColor();
        return TextColor.fromRgb(types.contains(SwordType.BEWITCHED) ? 0xE99AF5
                : types.contains(SwordType.ENCHANTED) ? 0x8FEBF7 : Draw.WHITE);
    }

    /** 刀图的底色。 */
    int tint() {
        if (rarity != null) return rarity.getColor().getValue();
        if (lines.types.isEmpty()) return 0xB9A98A;
        if (types.contains(SwordType.BEWITCHED)) {
            return types.contains(SwordType.SOULEATER) && types.contains(SwordType.FIERCEREDGE) ? 0xFFC83D : 0xC79BFF;
        }
        return types.contains(SwordType.ENCHANTED) ? 0x62D0E8 : 0x98A2B0;
    }
}
