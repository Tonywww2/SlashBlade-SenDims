package com.tonywww.slashblade_sendims.client.bladetooltip;

import com.tonywww.slashblade_sendims.client.bladetooltip.AttackSources.Source;
import com.tonywww.slashblade_sendims.client.bladetooltip.BladeInfo.Effect;
import com.tonywww.slashblade_sendims.client.bladetooltip.BladeInfo.Power;
import com.tonywww.slashblade_sendims.client.bladetooltip.Block.Column;
import com.tonywww.slashblade_sendims.client.bladetooltip.Block.Fixed;
import com.tonywww.slashblade_sendims.client.bladetooltip.Block.Gap;
import com.tonywww.slashblade_sendims.client.bladetooltip.Block.Grid;
import com.tonywww.slashblade_sendims.client.bladetooltip.Block.Indent;
import com.tonywww.slashblade_sendims.client.bladetooltip.Block.Lines;
import com.tonywww.slashblade_sendims.client.bladetooltip.Block.Row;
import com.tonywww.slashblade_sendims.client.bladetooltip.Block.Section;
import com.tonywww.slashblade_sendims.client.bladetooltip.Block.Side;
import com.tonywww.slashblade_sendims.client.bladetooltip.Draw.Chip;
import com.tonywww.slashblade_sendims.client.bladetooltip.Mythic.Affix;
import com.tonywww.slashblade_sendims.client.bladetooltip.Mythic.Socket;
import com.tonywww.slashblade_sendims.sa.AmmoSA;
import mods.flammpfeil.slashblade.slasharts.SlashArts;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map.Entry;

/** 提示框里的各个小块。 */
final class BladeBlocks {
    private static final int AMMO = 0xFFB36B, CRAFTER = 0xE8C15A, ID = 0x6F7886;

    private BladeBlocks() {}

    static List<Block> lines(List<Component> texts) {
        List<Block> lines = new ArrayList<>();
        for (Component text : texts) lines.add(Text.line(text, Draw.GRAY));
        return lines;
    }

    // ---- 页眉、耐久、电量 ----

    /** 妖、印、封和状态标签。 */
    static Block header(BladeInfo info) {
        float width = 0;
        for (Component type : info.lines.types) width += Draw.width(type) + 5;
        for (Chip chip : info.chips) width += chip.width() + 3;
        return new Fixed(width, width == 0 ? 0 : 15, (draw, x, y, most) -> header(draw, info, x, y, most));
    }

    private static void header(Draw draw, BladeInfo info, float x, float y, float most) {
        float left = x;
        for (Component type : info.lines.types) left += draw.text(type, left, y + 2, Draw.WHITE) + 5;
        for (Chip chip : info.chips) {
            if (left > x && left + chip.width() > x + most) {
                left = x;
                y += 14;
            }
            left += draw.chip(chip, left, y + 1.5F) + 3;
        }
    }

    /** 详情顶上的一条：刀图，左上角是页眉，底边是耐久。 */
    static Block hero(BladeInfo info) {
        Block scene = new BladeScene(info, 32, 90, 40, false);
        return new Fixed(0, 38, (draw, x, y, width) -> {
            scene.draw(draw, x, y, width);
            header(draw, info, x + 4, y + 3.5F, 80);
            durability(draw, info, x, y + 37, width);
        });
    }

    /** 刀图的底边就是耐久条。 */
    static Block gauge(BladeInfo info) {
        return new Fixed(0, 4, (draw, x, y, width) -> durability(draw, info, x, y, width));
    }

    private static void durability(Draw draw, BladeInfo info, float x, float y, float width) {
        if (info.maxDurability == 0) return;
        float ratio = (float) info.durability / info.maxDurability;
        draw.bar(x, y, width, 1, ratio, ratio > 0.5F ? 0x6FD37A : ratio > 0.2F ? 0xF2C14E : 0xF06060);
    }

    static void powers(List<Block> page, BladeInfo info) {
        if (info.powers.isEmpty()) return;
        for (Power power : info.powers) {
            float label = Draw.width(power.label()) + 5, amount = Draw.width(power.amount());
            page.add(new Fixed(label + amount + 39, 11, (draw, x, y, width) -> {
                draw.text(power.label(), x, y, Draw.TEXT);
                draw.bar(x + label, y + 2, width - label - amount - 5, 5, power.ratio(), power.color());
                draw.text(power.amount(), x + width - amount, y, power.color());
            }));
        }
        page.add(new Gap(2));
    }

    // ---- 基础信息 ----

    static void count(List<Block> column, Component line) {
        if (line != null) column.add(Text.line(line, Draw.GRAY));
    }

    /** SA 一行；附魔前变暗，有弹药时接着画剩余数量。 */
    static Block art(BladeInfo info) {
        SlashArts art = info.state.getSlashArts();
        Component line = Component.translatable("slashblade.tooltip.slash_art", art.getDescription());
        if (!info.artReady()) {
            MutableComponent plain = Text.plain(line);
            return Text.line(info.sealed() ? plain : plain.append(" ").append(Text.lang("need_enchant")), Draw.DIM);
        }
        CompoundTag tag = info.stack.getOrCreateTag();
        int most = tag.getInt(AmmoSA.MAX_AMMO_PATH), left = tag.getInt(AmmoSA.AMMO_PATH);
        if (most <= 0) return Text.line(line, Draw.GRAY);
        float text = Draw.width(line) + 5;
        return new Fixed(text + Math.min(40, most * 4), Block.LINE, (draw, x, y, width) -> {
            draw.text(line, x, y, Draw.GRAY);
            if (text + most * 4 - 1 > width) {
                draw.text(Component.literal(left + "/" + most), x + text, y, AMMO);
                return;
            }
            for (int i = 0; i < most; i++) {
                float at = x + text + i * 4;
                draw.fill(at, y + 1.5F, at + 3, y + 7.5F, i < left ? AMMO : Draw.WHITE, i < left ? 1 : 0.18F);
            }
        });
    }

    /** 特殊效果的名字；等级不够时变暗，写出需要的等级。 */
    static Block effect(Effect effect, boolean detail) {
        MutableComponent line = effect.active() ? Component.empty().append(effect.name()) : Text.plain(effect.name());
        if (!effect.active()) {
            line.append(" ").append(Text.colored(Text.lang("need_level", effect.level()), Draw.RED));
        } else if (detail && effect.level() > 0) {
            line.append(" ").append(Text.colored(Text.lang("level", effect.level()), Draw.MUTE));
        }
        return Text.line(line, effect.active() ? Draw.GRAY : Draw.DIM);
    }

    /** SA 与 SE 的名字和说明。 */
    static void skills(List<Block> column, BladeInfo info) {
        column.add(art(info));
        describe(column, BladeInfo.describe(info.state.getSlashArts().getDescriptionId()), info.artReady());
        for (Effect effect : info.effects) {
            column.add(new Gap(2));
            column.add(effect(effect, true));
            describe(column, effect.description(), effect.active());
        }
    }

    private static void describe(List<Block> column, Component text, boolean active) {
        if (text != null) column.add(new Indent(Text.prose(text, active ? Draw.TEXT : Draw.MUTE), 8));
    }

    /** 属性列表；详情里攻击伤害下面写来源，其余排成两列。 */
    static void attributes(List<Block> column, BladeInfo info, boolean detail) {
        BladeLines lines = info.lines;
        if (lines.hand != null) {
            List<Block> rows = lines(lines.attributes);
            column.add(Text.line(lines.hand, Draw.GRAY));
            if (detail && lines.attack()) {
                column.add(rows.remove(0));
                if (info.sources.size() > 1) column.add(sources(info));
            }
            if (detail) column.add(new Lines(rows, 2, 4));
            else column.addAll(rows);
        }
        if (info.maxDurability == 0) return;
        column.add(Text.line(Component.translatable("item.durability", info.durability, info.maxDurability),
                info.broken ? Draw.BAD : Draw.WHITE));
    }

    /** 攻击来源：细条按比例分段，下面写最大的三项，剩下的零头是灰色。 */
    private static Block sources(BladeInfo info) {
        List<Entry<Source, Double>> top = info.sources.entrySet().stream()
                .sorted(Comparator.comparingDouble(entry -> -entry.getValue())).limit(3).toList();
        double total = info.sources.values().stream().mapToDouble(Double::doubleValue).sum();
        float natural = 0;
        for (Entry<Source, Double> entry : top) natural += legend(entry);
        return new Indent(new Fixed(natural, 15, (draw, x, y, width) -> {
            float segment = x, label = x;
            draw.fill(x, y + 1, x + width, y + 4, Source.OTHER.color, 0.6F);
            for (Entry<Source, Double> entry : top) {
                float length = (float) (entry.getValue() / total) * width;
                int color = entry.getKey().color;
                draw.fill(segment, y + 1, segment + Math.max(0.7F, length - 0.5F), y + 4, color, 1);
                segment += length;
                if (label + legend(entry) - 6 > x + width) continue;
                draw.fill(label, y + 7.5F, label + 3, y + 10.5F, color, 1);
                label += 5 + draw.text(entry.getKey().label().append(" "), label + 5, y + 5, Draw.DIM);
                label += 6 + draw.text(amount(entry), label, y + 5, Draw.GRAY);
            }
        }), 8);
    }

    private static float legend(Entry<Source, Double> entry) {
        return 11 + Draw.width(entry.getKey().label().append(" ")) + Draw.width(amount(entry));
    }

    private static Component amount(Entry<Source, Double> entry) {
        return Component.literal(AttackSources.number(entry.getValue()));
    }

    // ---- 神话 ----

    /** 默认样式：稀有度标签后面写有触发效果的词条，再下面一行镶孔。 */
    static void mythic(List<Block> page, BladeInfo info) {
        if (info.rarity != null) {
            Chip chip = new Chip(Text.plain(info.rarity.toComponent()), info.rarity.getColor().getValue(), true);
            List<Block> texts = new ArrayList<>(List.of(new Gap(1)));
            for (Affix affix : info.affixes) if (affix.effect()) texts.add(Text.prose(affix.brief(), Draw.TEXT));
            texts.add(new Gap(1));
            page.add(new Side(new Fixed(0, 12, (draw, x, y, width) -> draw.chip(chip, x, y + 1)), chip.width() + 4,
                    new Column(texts)));
        }
        if (info.sockets.isEmpty()) return;
        List<Block> sockets = new ArrayList<>();
        for (Socket socket : info.sockets) {
            sockets.add(socket(socket, 14, socket.gem().isEmpty() ? Text.line(Text.lang("socket_empty"), Draw.MUTE)
                    : Text.line(socket.bonus(), Draw.TEXT)));
        }
        Component label = Text.lang("sockets");
        page.add(new Side(new Column(List.of(new Gap(1), Text.line(label, Draw.HEAD))), Draw.width(label) + 5,
                new Row(sockets, 7)));
    }

    /** 详情：每条词条的名字和说明，每颗宝石的名字和加成。 */
    static List<Block> mythicDetail(BladeInfo info) {
        List<Block> column = new ArrayList<>();
        if (!info.affixes.isEmpty()) {
            column.add(new Section(Text.lang("affixes", Text.plain(info.rarity.toComponent()))));
            float left = 0;
            for (Affix affix : info.affixes) left = Math.max(left, Draw.width(affix.name()) + 5);
            for (Affix affix : info.affixes) {
                column.add(new Side(Text.line(affix.name(), info.rarity.getColor().getValue()), left,
                        Text.prose(affix.text(), Draw.TEXT)));
            }
        }
        if (info.sockets.isEmpty()) return column;
        column.add(new Section(Text.lang("sockets")));
        for (Socket socket : info.sockets) {
            boolean empty = socket.gem().isEmpty();
            Component line = empty ? socket.bonus()
                    : Component.empty().append(socket.name()).append("　").append(socket.bonus());
            column.add(socket(socket, 15, Text.line(line, empty ? Draw.MUTE : Draw.TEXT)));
        }
        return column;
    }

    private static Block socket(Socket socket, float left, Block text) {
        return new Side(new Fixed(0, 12, (draw, x, y, width) -> draw.socket(socket.gem(), x, y - 0.5F)), left,
                new Column(List.of(new Gap(1), text, new Gap(1))));
    }

    // ---- 部件与落款 ----

    /** 模块化刀的部件，附魔和改进写在各自的部件下面；取更矮的一种排法。 */
    static void parts(List<Block> page, BladeInfo info, float width) {
        Block wide = parts(info, 4, 1), square = parts(info, 2, 3);
        page.add(square.height(width) < wide.height(width) ? square : wide);
        List<Component> loose = BladePart.loose(info.stack, info.parts);
        if (loose.isEmpty()) return;
        Component label = Component.literal("» ").append(Text.lang("other"));
        page.add(new Gap(2));
        page.add(new Side(Text.line(label, Draw.GRAY), Draw.width(label) + 5, new Lines(lines(loose), 4, 7)));
    }

    private static Block parts(BladeInfo info, int columns, int inner) {
        List<Block> cells = new ArrayList<>();
        for (BladePart part : info.parts) {
            List<Block> items = lines(part.enchantments());
            items.addAll(lines(part.improvements()));
            cells.add(new Column(List.of(Text.line(part.title(), Draw.GRAY),
                    new Indent(new Lines(items, inner, 6), 8))));
        }
        return new Grid(cells, columns, 8);
    }

    /** 制作者和编号。 */
    static void footer(List<Block> page, BladeInfo info) {
        MutableComponent line = Component.empty();
        if (info.lines.crafter) {
            String name = info.stack.getOrCreateTag().getString("Crafter");
            line.append(Text.lang("crafter", Text.colored(name, CRAFTER))).append("　");
        }
        if (info.lines.id) line.append(Text.colored(info.lines.blade, ID));
        if (!line.getSiblings().isEmpty()) page.add(Text.line(line, Draw.MUTE));
    }
}
