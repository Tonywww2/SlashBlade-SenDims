package com.tonywww.slashblade_sendims.client.bladetooltip;

import net.minecraft.client.resources.language.I18n;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.registries.ForgeRegistries;
import net.yiran.sbtetra.item.ISlashBladeTetra;
import se.mickelus.tetra.data.DataManager;
import se.mickelus.tetra.module.ItemModule;
import se.mickelus.tetra.module.ItemModuleMajor;
import se.mickelus.tetra.module.data.ImprovementData;
import se.mickelus.tetra.module.data.MaterialColors;
import se.mickelus.tetra.module.data.MaterialData;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * 模块化刀的一个部件。
 *
 * @param title    “材料 部位”，材料带颜色
 * @param color    材料颜色；无名部件为 MUTE
 * @param icon     材料物品，没有时为空物品
 */
record BladePart(String slot, Component title, Component material, int color, ItemStack icon,
                 List<Component> enchantments, List<Component> improvements) {
    private static final int IMPROVEMENT = 0xB79AD6;
    /** 详情里的排列顺序，其余部位排在后面。 */
    private static final List<String> ORDER = List.of("slashblade/blade", "slashblade/tsuba", "slashblade/handle",
            "slashblade/scabbard");

    static List<BladePart> read(ItemStack stack, ISlashBladeTetra tetra) {
        List<BladePart> parts = new ArrayList<>();
        for (ItemModule module : tetra.getMajorModules(stack)) if (module != null) parts.add(of(stack, tetra, module));
        for (ItemModule module : tetra.getMinorModules(stack)) if (module != null) parts.add(of(stack, tetra, module));
        parts.sort(Comparator.comparingInt(part -> ORDER.indexOf(part.slot) & Integer.MAX_VALUE));
        return parts;
    }

    /** 没有分给任何部件的附魔。 */
    static List<Component> loose(ItemStack stack, List<BladePart> parts) {
        List<Component> loose = new ArrayList<>();
        enchantments(stack).forEach((enchantment, level) -> {
            String slot = slot(stack, enchantment);
            if (parts.stream().noneMatch(part -> part.slot.equals(slot))) loose.add(enchantment.getFullname(level));
        });
        return loose;
    }

    private static BladePart of(ItemStack stack, ISlashBladeTetra tetra, ItemModule module) {
        String slot = module.getSlot(), variant = module.getVariantData(stack).key;
        String key = variant.substring(variant.indexOf('/') + 1), prefix = "tetra.material." + key + ".prefix";
        MaterialData data = material(key);
        Component material = I18n.exists(prefix) ? Component.translatable(prefix) : Component.empty();
        int color = data == null ? Draw.MUTE : readable(data.tints);
        ItemStack[] icons = data == null || data.material == null ? new ItemStack[0]
                : data.material.getApplicableItemStacks();

        List<Component> enchantments = new ArrayList<>(), improvements = new ArrayList<>();
        enchantments(stack).forEach((enchantment, level) -> {
            if (slot(stack, enchantment).equals(slot)) enchantments.add(enchantment.getFullname(level));
        });
        if (module instanceof ItemModuleMajor major) {
            Component settled = null;
            for (ImprovementData improvement : major.getImprovements(stack)) {
                boolean last = improvement.key.equals(ItemModuleMajor.settleImprovement);
                String name = tetra.getImprovementTooltip(improvement.key, improvement.level, true);
                Component line = Text.colored("- " + name, last ? Draw.DIM : IMPROVEMENT);
                if (last) settled = line;
                else improvements.add(line);
            }
            if (settled != null) improvements.add(settled);
        }
        Component title = title(module.getName(stack), data == null ? "" : material.getString(), color);
        return new BladePart(slot, title, material, color, icons.length == 0 ? ItemStack.EMPTY : icons[0],
                enchantments, improvements);
    }

    /** 只给名字里的材料上色。 */
    private static Component title(String name, String material, int color) {
        MutableComponent title = Component.literal("» ");
        int at = material.isEmpty() ? -1 : name.indexOf(material);
        if (at < 0) return title.append(name);
        return title.append(name.substring(0, at)).append(Text.colored(material, color))
                .append(name.substring(at + material.length()));
    }

    /** 按附魔写入的顺序排列。 */
    private static Map<Enchantment, Integer> enchantments(ItemStack stack) {
        return EnchantmentHelper.deserializeEnchantments(stack.getEnchantmentTags());
    }

    private static String slot(ItemStack stack, Enchantment enchantment) {
        CompoundTag mapping = stack.getTagElement("EnchantmentMapping");
        if (mapping == null) return "";
        return mapping.getString(String.valueOf(ForgeRegistries.ENCHANTMENTS.getKey(enchantment)));
    }

    @Nullable
    private static MaterialData material(String key) {
        for (MaterialData data : DataManager.instance.materialData.getData().values()) {
            if (key.equals(data.key)) return data;
        }
        return null;
    }

    /** 材料颜色太暗时提亮，保证在深色底上看得清。 */
    private static int readable(@Nullable MaterialColors tints) {
        int color = tints == null ? Draw.WHITE : (tints.glyph == -1 ? tints.texture : tints.glyph) & 0xFFFFFF;
        int red = color >> 16, green = color >> 8 & 255, blue = color & 255;
        float light = (0.3F * red + 0.59F * green + 0.11F * blue) / 255;
        float mix = light < 0.5F ? (0.5F - light) / (1 - light) : 0;
        return lift(red, mix) << 16 | lift(green, mix) << 8 | lift(blue, mix);
    }

    private static int lift(int channel, float mix) {
        return Math.round(channel + (255 - channel) * mix);
    }
}
