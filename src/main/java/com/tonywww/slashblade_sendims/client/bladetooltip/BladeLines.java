package com.tonywww.slashblade_sendims.client.bladetooltip;

import com.mojang.datafixers.util.Either;
import dev.shadowsoffire.apotheosis.adventure.client.SocketTooltipRenderer.SocketComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraftforge.common.ForgeMod;
import net.yiran.sbtetra.item.ISlashBladeTetra;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** 原提示框里的文字。认得的行搬进卡片，其余的按原来的顺序留在卡片下面。 */
final class BladeLines {
    /** Quark 的属性图标，按类名认，不依赖 Quark。 */
    private static final String QUARK =
            "org.violetmoon.quark.content.client.tooltip.AttributeTooltips$AttributeComponent";

    /** 妖、印、封。 */
    final List<Component> types = new ArrayList<>();
    final List<Component> enchantments = new ArrayList<>();
    /** 主手属性：攻击伤害在前，其次是攻击距离；没有攻速。 */
    final List<Component> attributes = new ArrayList<>();
    final List<Either<FormattedText, TooltipComponent>> rest = new ArrayList<>();
    @Nullable Component soul, kill, refine, hand;
    @Nullable Object[] tofu;
    boolean crafter, id;
    /** 脚本写在末尾的编号；没有时为空。 */
    final String blade;

    /** 能原样重算出来的行：模块化刀的整段说明、附魔。 */
    private final List<String> known = new ArrayList<>();
    private int damageLines, reachLines;
    private boolean found;

    BladeLines(ItemStack stack, String blade, TooltipFlag flag,
               List<Either<FormattedText, TooltipComponent>> elements) {
        this.blade = blade;
        List<Component> names = new ArrayList<>(), modular = new ArrayList<>();
        ItemStack.appendEnchantmentNames(names, stack.getEnchantmentTags());
        if (stack.getItem() instanceof ISlashBladeTetra tetra) modular.addAll(tetra.getTooltip(stack, null, flag));
        modular.forEach(line -> known.add(line.getString()));
        names.forEach(line -> known.add(line.getString()));

        boolean attribute = false;
        for (Either<FormattedText, TooltipComponent> element : elements.subList(1, elements.size())) {
            Component line = element.left().orElse(null) instanceof Component component ? component : null;
            attribute = line != null && attribute && attribute(line);
            if (attribute) continue;
            if (line == null ? !replaced(element) : !take(line)) {
                rest.add(element);
                continue;
            }
            found = true;
            attribute = line != null && line == hand;
        }
        // 没被隐藏的附魔才搬进来；模块化刀总会列出附魔。
        for (Component name : names) if (!modular.isEmpty() || !known.remove(name.getString())) enchantments.add(name);
    }

    boolean isEmpty() {
        return !found;
    }

    /** 列表里有没有合计后的攻击伤害。 */
    boolean attack() {
        return damageLines > 0;
    }

    /** 补一行已经并进合计的攻击加成，排在攻击距离后面。 */
    void addAttack(Component line) {
        if (attack()) attributes.add(damageLines + reachLines, Component.literal(" ").append(line));
    }

    private static boolean replaced(Either<FormattedText, TooltipComponent> element) {
        TooltipComponent component = element.right().orElse(null);
        return component instanceof SocketComponent
                || component != null && component.getClass().getName().equals(QUARK);
    }

    private boolean take(Component line) {
        TranslatableContents contents = translation(line);
        switch (contents == null ? "" : contents.getKey()) {
            case "slashblade.sword_type.bewitched", "slashblade.sword_type.enchanted",
                 "slashblade.sword_type.noname" -> types.add(line);
            case "slashblade.tooltip.proud_soul" -> soul = line;
            case "slashblade.tooltip.killcount" -> kill = line;
            case "slashblade.tooltip.refine" -> refine = line;
            case "tooltip.tofucraft.energy" -> tofu = contents.getArgs();
            case "tooltip.slashblade_sendims.crafter" -> crafter = true;
            case "slashblade.tooltip.slash_art", "slashblade.tooltip.special_effect", "item.durability",
                 "text.apotheosis.dot_prefix", "tip.energyblade.energy_info",
                 "tip.energyblade.forge_energy_info" -> {}
            case "item.modifiers.mainhand" -> {
                hand = line;
                // 属性列表前面有一行空行。
                if (!rest.isEmpty() && blank(rest.get(rest.size() - 1))) rest.remove(rest.size() - 1);
            }
            default -> {
                String text = line.getString();
                if (!id && !blade.isEmpty() && text.equals(blade)) return id = true;
                return known.remove(text);
            }
        }
        return true;
    }

    private static boolean blank(Either<FormattedText, TooltipComponent> element) {
        return element.left().filter(text -> text.getString().isEmpty()).isPresent();
    }

    /** 属性列表里的一行；不是属性就说明列表结束了。 */
    private boolean attribute(Component line) {
        String text = line.getString();
        if (text.startsWith(" ┇ ")) return true;
        TranslatableContents contents = translation(line);
        if (contents == null || !contents.getKey().startsWith("attribute.modifier.")
                && !contents.getKey().startsWith("attributeslib.modifier.")) return false;
        if (names(contents, Attributes.ATTACK_SPEED.getDescriptionId())) return true;
        Component indented = text.startsWith(" ") ? line : Component.literal(" ").append(line);
        if (names(contents, Attributes.ATTACK_DAMAGE.getDescriptionId())) {
            attributes.add(damageLines++, indented);
        } else if (names(contents, ForgeMod.ENTITY_REACH.get().getDescriptionId())) {
            attributes.add(damageLines + reachLines++, indented);
        } else {
            attributes.add(indented);
        }
        return true;
    }

    private static boolean names(TranslatableContents contents, String attribute) {
        for (Object arg : contents.getArgs()) {
            if (arg instanceof Component component && component.getContents() instanceof TranslatableContents inner
                    && inner.getKey().equals(attribute)) return true;
        }
        return false;
    }

    /** 这一行本身或它的第一段译文。 */
    @Nullable
    private static TranslatableContents translation(Component line) {
        if (line.getContents() instanceof TranslatableContents contents) return contents;
        for (Component part : line.getSiblings()) {
            TranslatableContents contents = translation(part);
            if (contents != null) return contents;
        }
        return null;
    }
}
