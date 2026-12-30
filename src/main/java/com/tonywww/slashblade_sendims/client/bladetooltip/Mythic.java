package com.tonywww.slashblade_sendims.client.bladetooltip;

import dev.shadowsoffire.apotheosis.adventure.affix.AffixHelper;
import dev.shadowsoffire.apotheosis.adventure.affix.AffixInstance;
import dev.shadowsoffire.apotheosis.adventure.client.SocketTooltipRenderer;
import dev.shadowsoffire.apotheosis.adventure.socket.SocketHelper;
import dev.shadowsoffire.apotheosis.adventure.socket.gem.GemInstance;
import dev.shadowsoffire.attributeslib.api.IFormattableAttribute;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentContents;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** 神话的词条与镶孔。 */
final class Mythic {
    private static final String COOLDOWN = "affix.apotheosis.cooldown";

    /** effect 为真的词条有触发效果，默认样式只写这些；brief 是不带冷却的说明。 */
    record Affix(Component name, Component text, Component brief, boolean effect) {}

    /** 一个镶孔；空镶孔的 gem 为空物品。 */
    record Socket(ItemStack gem, Component name, Component bonus) {}

    private Mythic() {}

    static List<Affix> affixes(ItemStack stack, TooltipFlag flag) {
        List<Affix> affixes = new ArrayList<>();
        AffixHelper.getAffixes(stack).values().stream().filter(AffixInstance::isValid)
                .sorted(Comparator.comparingInt(affix -> affix.affix().get().getType().ordinal())).forEach(affix -> {
                    Component text = affix.getDescription();
                    boolean effect = text.getContents() != ComponentContents.EMPTY;
                    if (!effect) text = attributes(affix, flag);
                    if (text.getString().isEmpty()) return;
                    affixes.add(new Affix(affix.getName(true), cooldown(text, true), cooldown(text, false), effect));
                });
        return affixes;
    }

    /** 纯属性词条没有说明，从属性里拼出来。 */
    private static Component attributes(AffixInstance affix, TooltipFlag flag) {
        MutableComponent text = Component.empty();
        affix.addModifiers(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
            if (!text.getSiblings().isEmpty()) text.append("，");
            text.append(nameFirst(IFormattableAttribute.toComponent(attribute, modifier, flag)));
        });
        return text;
    }

    static List<Socket> sockets(ItemStack stack) {
        List<Socket> sockets = new ArrayList<>();
        if (SocketHelper.getSockets(stack) == 0) return sockets;
        for (GemInstance gem : SocketHelper.getGems(stack)) {
            boolean filled = gem.isValid();
            sockets.add(new Socket(filled ? gem.gemStack() : ItemStack.EMPTY,
                    filled ? gem.gemStack().getHoverName() : Component.empty(),
                    nameFirst(cooldown(SocketTooltipRenderer.getSocketDesc(gem), true))));
        }
        return sockets;
    }

    /** “+18 冰霜伤害”改写成“冰霜伤害 +18”。 */
    private static Component nameFirst(Component text) {
        if (!(text.getContents() instanceof TranslatableContents contents) || contents.getArgs().length < 2
                || !(contents.getArgs()[0] instanceof Component value)
                || !(contents.getArgs()[1] instanceof Component name)) return text;
        boolean plus = contents.getKey().equals("attributeslib.modifier.plus");
        if (!plus && !contents.getKey().equals("attributeslib.modifier.take")) return text;
        return Component.empty().append(name.copy()).append(" ")
                .append(Text.colored(Component.literal(plus ? "+" : "-").append(value), plus ? Draw.GOOD : Draw.BAD));
    }

    /** 把接在后面的冷却写成“，冷却 0:15”，或者去掉。 */
    private static Component cooldown(Component text, boolean keep) {
        List<Component> parts = text.getSiblings();
        for (int i = 0; i < parts.size(); i++) {
            if (!(parts.get(i).getContents() instanceof TranslatableContents contents)
                    || !contents.getKey().equals(COOLDOWN)) continue;
            MutableComponent result = MutableComponent.create(text.getContents()).setStyle(text.getStyle());
            for (int k = 0; k < parts.size(); k++) {
                boolean space = k == i - 1 && parts.get(k).getString().isBlank();
                if (k == i && keep) result.append(Text.lang("cooldown", contents.getArgs()));
                if (k != i && !space) result.append(parts.get(k));
            }
            return result;
        }
        return text;
    }
}
