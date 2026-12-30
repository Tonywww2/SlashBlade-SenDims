package com.tonywww.slashblade_sendims.client.astralgem;

import com.tonywww.deeprealm4th.astral.ScoreType;
import com.tonywww.deeprealm4th.astral.data.GemPayload.Affix;
import com.tonywww.deeprealm4th.astral.data.GemPayload.Operation;
import com.tonywww.deeprealm4th.astral.data.GemPayload.Stat;
import com.tonywww.deeprealm4th.astral.score.AstralCurioAttributes;
import com.tonywww.deeprealm4th.astral.score.ScoreSheet;
import com.tonywww.deeprealm4th.menu.AstralMenu;
import com.tonywww.deeprealm4th.platform.curios.AstralEquippedContainers;
import com.tonywww.slashblade_sendims.astralgem.AstralGems;
import com.tonywww.slashblade_sendims.astralgem.GemCalc;
import com.tonywww.slashblade_sendims.astralgem.GemData;
import com.tonywww.slashblade_sendims.astralgem.GemProcessing;
import com.tonywww.slashblade_sendims.astralgem.GemRule;
import com.tonywww.slashblade_sendims.astralgem.GemRules;
import com.tonywww.slashblade_sendims.client.astralgem.GemDraw.Seg;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** 各种物品的提示框内容。宝石、填充物、徽章用左边三角图、右边说明的双栏版式，按住 Shift 在下面展开细节。 */
final class GemCards {
    /** 双栏的总宽、右栏的起点、不带三角图的提示框宽度。 */
    static final int WIDTH = 206, RIGHT = 87, PLAIN = 190;
    private static final int[] SAMPLES = {1_000, 10_000, 100_000, 1_000_000};

    private GemCards() {}

    /** 与本系统无关的物品返回 null。 */
    static GemTooltip of(ItemStack stack) {
        boolean detail = Screen.hasShiftDown();
        String id = AstralGems.id(stack);
        if (GemProcessing.AGENTS.containsKey(id)) return agent(GemProcessing.AGENTS.get(id), detail);
        if (GemProcessing.ENHANCERS.containsKey(id)) return enhancer(GemProcessing.ENHANCERS.get(id));
        if (GemData.tag(stack) == null) {
            if (stack.is(AstralGems.badge())) return note("empty_badge");
            return GemRules.BY_ITEM.containsKey(id) ? raw(GemRules.BY_ITEM.get(id), id, detail) : null;
        }
        GemData gem = GemData.read(stack);
        if (gem == null) return note("invalid");
        if (stack.is(AstralGems.badge())) return badge(gem, detail);
        if (!stack.is(AstralGems.filler())) return gem(gem, detail);
        GemCalc calc = GemLive.hovered();
        return calc != null && !detail ? live(gem, calc) : filler(gem, detail);
    }

    private static GemTooltip note(String name) {
        return new GemTooltip(List.of(GemRow.text(GemText.card(name), GemDraw.MUTE)));
    }

    // ---- 加工过的宝石、填充物、徽章 ----

    private static int[] marks(Stat stat, int color) {
        int[] marks = new int[3];
        marks[stat.ordinal()] = color;
        return marks;
    }

    private static GemTooltip gem(GemData gem, boolean detail) {
        GemRule rule = gem.rule;
        int[] marks = marks(rule.role.main, GemDraw.FILLER);
        marks[rule.badgeMain.ordinal()] = GemDraw.BADGE;
        GemRow radar = GemRow.radar(gem, marks);
        GemRow left = new GemRow(78, 78, (d, x, y, width) -> {
            radar.painter().draw(d, x, y, width);
            float used = d.text(GemText.card("enhanced"), x, y + 69, GemDraw.TEXT);
            d.text(GemRow.enhanced(gem), x + used + 4, y + 69, GemDraw.WHITE);
        });
        List<GemRow> right = new ArrayList<>(List.of(
                GemRow.chips(List.of(new Seg(GemText.card("filler"), GemDraw.FILLER), role(rule)), 1, ""),
                GemRow.flow(rule), GemRow.paragraph(GemText.rule("fx", rule, gem), WIDTH - RIGHT),
                GemRow.efficiency(gem.efficiency(rule.role.main), GemDraw.FILLER), GemRow.line(),
                GemRow.chips(List.of(new Seg(GemText.card("badge"), GemDraw.BADGE)), 1, "")));
        for (GemRule.Channel channel : rule.badge) right.add(GemRow.flow(channel));
        right.add(GemRow.efficiency(gem.efficiency(rule.badgeMain), GemDraw.BADGE));
        return card(left, right, detail ? List.of(formula(gem), affixes(gem)) : List.of());
    }

    private static GemTooltip filler(GemData gem, boolean detail) {
        GemRule rule = gem.rule;
        double efficiency = gem.efficiency(rule.role.main);
        String power = rule.role == GemRule.Role.PRODUCER ? GemText.score(rule.p.producerBase() * efficiency)
                : multiplier(gem);
        List<GemRow> right = List.of(GemRow.chips(List.of(role(rule)), 1, power), GemRow.flow(rule),
                GemRow.paragraph(GemText.rule("fx", rule, gem), WIDTH - RIGHT), GemRow.gap(2),
                GemRow.efficiency(efficiency, GemDraw.color(rule.role)), GemRow.enhancements(gem));
        List<GemRow> reads = rule.ports.isEmpty() || rule.role == GemRule.Role.PRODUCER ? List.of()
                : List.of(GemRow.section(GemText.card("reads")), GemRow.reads(rule, WIDTH));
        return card(GemRow.radar(gem, marks(rule.role.main, GemDraw.NUMBER)), right,
                detail ? List.of(reads, formula(gem), affixes(gem)) : List.of());
    }

    private static GemTooltip badge(GemData gem, boolean detail) {
        double[] scores = scores();
        List<GemRow> right = new ArrayList<>();
        Set<String> current = new LinkedHashSet<>();
        for (GemRule.Channel channel : gem.rule.badge) {
            double score = 0;
            for (int type : channel.scores()) score += scores == null ? 0 : scores[type];
            double shown = scores == null ? SAMPLES[1] : score;
            right.add(GemRow.flow(channel));
            right.add(new GemRow(0, 14, (d, x, y, width) ->
                    d.big(GemText.bonus(gem, channel, shown), x, y, GemDraw.GOOD, 1.5F)));
            current.add(names(channel) + (scores == null ? GemText.card("sample") : " " + GemText.score(score)));
        }
        String line = String.join("　", current);
        right.add(GemRow.say(scores == null ? line : GemText.card("current") + line));
        right.add(GemRow.gap(2));
        right.add(GemRow.efficiency(gem.efficiency(gem.rule.badgeMain), GemDraw.BADGE));
        right.add(GemRow.enhancements(gem));
        return card(GemRow.radar(gem, marks(gem.rule.badgeMain, GemDraw.NUMBER)), right, detail ? List.of(curve(gem),
                affixes(gem), List.of(GemRow.text(GemText.card("once"), GemDraw.MUTE))) : List.of());
    }

    /** 双栏，下面接按住 Shift 时展开的各部分；没有展开时换成一行提示。 */
    private static GemTooltip card(GemRow left, List<GemRow> right, List<List<GemRow>> details) {
        List<GemRow> rows = new ArrayList<>(List.of(GemRow.gap(1), GemRow.columns(left, right)));
        rows.add(details.isEmpty() ? GemRow.text(GemText.card("hint"), GemDraw.MUTE) : GemRow.gap(2));
        details.forEach(rows::addAll);
        return new GemTooltip(rows);
    }

    /** 词条逐条列出；强化按三维合计。 */
    private static List<GemRow> affixes(GemData gem) {
        List<Affix> enhanced = new ArrayList<>();
        for (Stat stat : Stat.values()) {
            for (Operation operation : Operation.values()) {
                double sum = 0;
                for (Affix affix : gem.payload.reinforcements()) {
                    if (affix.stat() == stat && affix.operation() == operation) sum += affix.value();
                }
                if (sum != 0) enhanced.add(new Affix(stat, operation, sum));
            }
        }
        List<GemRow> rows = new ArrayList<>();
        if (!gem.affixes().isEmpty()) rows.add(GemRow.affixes(GemText.card("affixes"), gem.affixes(), WIDTH));
        if (!enhanced.isEmpty()) rows.add(GemRow.affixes(GemText.card("enhanced"), enhanced, WIDTH));
        return rows;
    }

    private static Seg role(GemRule rule) {
        return new Seg(GemText.name(rule.role), GemDraw.color(rule.role));
    }

    private static String multiplier(GemData gem) {
        return String.format(Locale.ROOT, "×%.2f", gem.rule.p.multiplier() * gem.efficiency(gem.rule.role.main));
    }

    private static List<GemRow> formula(GemData gem) {
        GemRule rule = gem.rule;
        double efficiency = gem.efficiency(rule.role.main);
        String share = " × " + GemText.card("efficiency") + " " + GemText.stat(efficiency * 100) + "% = ";
        List<GemRow> rows = new ArrayList<>(List.of(GemRow.section(GemText.card("formula"))));
        String own = GemText.rule("calc", rule, gem);
        if (rule.role == GemRule.Role.PRODUCER) {
            double base = rule.p.producerBase();
            rows.add(GemRow.say(GemText.score(base) + share + GemText.score(base * efficiency)));
        } else {
            if (!own.isEmpty()) rows.add(GemRow.say(own));
            String multiplier = GemText.card("multiplier") + " " + GemText.stat(rule.p.multiplier());
            rows.add(GemRow.say(multiplier + share + multiplier(gem)));
        }
        rows.add(GemRow.line());
        return rows;
    }

    // ---- 徽章加成 ----

    private static String names(GemRule.Channel channel) {
        List<String> names = new ArrayList<>();
        for (int score : channel.scores()) names.add(GemText.name(score));
        return String.join("＋", names);
    }

    /** 徽章此刻能用上的六种分数：打开的容器界面优先，其次是已装备的容器；都没有时为 null。 */
    private static double[] scores() {
        double[] scores = new double[6];
        Player player = Minecraft.getInstance().player;
        if (player != null && player.containerMenu instanceof AstralMenu menu) {
            for (ScoreType type : ScoreType.values()) scores[type.ordinal()] = menu.score(type);
            return scores;
        }
        if (player == null) return null;
        for (AstralEquippedContainers.Equipped worn : AstralEquippedContainers.list(player)) {
            ScoreSheet sheet = AstralCurioAttributes.scoreSnapshot(worn.stack());
            if (sheet == null) continue;
            for (ScoreType type : ScoreType.values()) scores[type.ordinal()] = sheet.get(type);
            return scores;
        }
        return null;
    }

    /** 几档分数各对应多少加成；两条加成数值相同时并成一行。 */
    private static List<GemRow> curve(GemData gem) {
        List<List<String>> table = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        Set<String> names = new LinkedHashSet<>();
        for (GemRule.Channel channel : gem.rule.badge) {
            List<String> values = new ArrayList<>();
            for (int score : SAMPLES) values.add(GemText.bonus(gem, channel, score));
            names.add(names(channel));
            if (table.contains(values)) continue;
            table.add(values);
            labels.add(GemText.get("attribute", channel.label()));
        }
        boolean named = table.size() > 1;
        String[] heads = GemText.card("samples").split("\\|");
        int color = named ? GemDraw.TEXT : GemDraw.color(gem.rule.badge.get(0).scores()[0]);
        GemRow grid = new GemRow(0, 11 * (table.size() + 1) + 1, (d, x, y, width) -> {
            float left = named ? 50 : 0, cell = (width - left) / SAMPLES.length;
            for (int row = 0; row <= table.size(); row++) {
                float top = y + row * 11;
                if (named && row > 0) d.text(labels.get(row - 1), x, top + 0.8F, GemDraw.TEXT);
                for (int i = 0; i < SAMPLES.length; i++) {
                    float at = x + left + i * cell;
                    String text = row == 0 ? heads[i] : table.get(row - 1).get(i);
                    d.fill(at + 0.5F, top, at + cell - 0.5F, top + 10, GemDraw.WHITE, row == 0 ? 0.1F : 0.05F);
                    d.text(text, at + (cell - GemDraw.width(text)) / 2, top + 0.8F, row == 0 ? color : GemDraw.GOOD);
                }
            }
        });
        return List.of(GemRow.section(String.join("、", names) + GemText.card("curve")), grid, GemRow.gap(2));
    }

    // ---- 放进容器后的实时结果 ----

    private static GemTooltip live(GemData gem, GemCalc calc) {
        GemRule rule = gem.rule;
        ItemStack icon = new ItemStack(AstralGems.item(rule.item));
        String value = GemText.score(calc.result());
        int score = GemRules.score(rule.out);
        String caption = score < 0 ? GemText.card("current_total") : GemText.card("current") + GemText.name(score);
        float chip = Mth.ceil(GemDraw.width(GemText.name(rule.role))) + 6;
        float room = 25 + Math.max(chip + GemDraw.width(value) * 1.5F + 6,
                GemRow.flow(null, rule.in, rule.out, 0, 0) + GemDraw.width(caption) + 5);
        GemRow head = new GemRow(Math.max(PLAIN, room), 23, (d, x, y, width) -> {
            int color = GemDraw.color(rule.role);
            d.fill(x, y + 1, x + 20, y + 21, GemDraw.WHITE, 0.07F);
            d.frame(x, y + 1, x + 20, y + 21, color, 0.75F);
            d.item(icon, x + 2, y + 3);
            d.chip(GemText.name(rule.role), x + 25, y + 1.5F, color, true);
            GemRow.flow(d, rule.in, rule.out, x + 25, y + 12.5F);
            d.big(value, x + width - GemDraw.width(value) * 1.5F, y + 0.5F, GemDraw.NUMBER, 1.5F);
            d.right(caption, x + width, y + 12.5F, GemDraw.MUTE);
        });
        List<GemRow> rows = new ArrayList<>(List.of(GemRow.gap(1), head, GemRow.gap(2),
                GemRow.paragraph(GemText.rule("fx", rule, gem), PLAIN)));
        if (!calc.uses.isEmpty()) rows.add(GemRow.section(GemText.card("reading")));
        for (GemCalc.Use use : calc.uses) rows.add(source(calc.board.rules[use.cell()], use));
        if (rule.role != GemRule.Role.PRODUCER && calc.uses.isEmpty()) rows.add(inactive(calc.missing()));
        rows.add(GemRow.line());
        rows.add(new GemRow(PLAIN, 10, (d, x, y, width) -> {
            float used = d.text(GemText.card("efficiency") + " ", x, y, GemDraw.TEXT);
            d.text(GemText.percent(gem.efficiency(rule.role.main)), x + used, y, GemDraw.NUMBER);
            String count = GemRow.enhanced(gem), name = GemText.card("enhanced");
            float pips = x + width - GemDraw.width("10/10") - 4 - GemProcessing.maxEnhancements * 4;
            d.right(count, x + width, y, GemDraw.WHITE);
            d.pips(gem.enhanced, GemProcessing.maxEnhancements, pips, y);
            d.right(name, pips - 4, y, GemDraw.TEXT);
        }));
        rows.add(GemRow.text(GemText.card("hint"), GemDraw.MUTE));
        return new GemTooltip(rows);
    }

    private static GemRow source(GemRule from, GemCalc.Use use) {
        ItemStack icon = new ItemStack(AstralGems.item(from.item));
        String name = GemText.gemName(from) + " " + from.letter(), value = GemText.score(use.value());
        String token = switch (use.kind()) {
            case GemRules.TOTAL -> "total";
            case GemRules.BASE -> "base";
            case GemRules.GAIN -> "gain";
            default -> GemRules.LETTERS.substring(use.kind(), use.kind() + 1);
        };
        float kind = GemRow.scores(null, token, 0, 0);
        return new GemRow(20 + GemDraw.width(name) + 8 + kind + 4 + GemDraw.width(value), 17.5F, (d, x, y, width) -> {
            d.item(icon, x, y);
            d.text(name, x + 20, y + 4, GemDraw.TEXT);
            d.right(value, x + width, y + 4, GemDraw.WHITE);
            GemRow.scores(d, token, x + width - GemDraw.width(value) - 4 - kind, y + 4);
        });
    }

    private static GemRow inactive(List<String> missing) {
        if (missing.isEmpty()) return GemRow.text(GemText.card("unmet"), GemDraw.BAD);
        List<Seg> segs = new ArrayList<>(List.of(new Seg(GemText.card("missing"), GemDraw.BAD)));
        for (String token : missing) {
            int score = GemRules.score(token);
            if (segs.size() > 1) segs.add(new Seg("、", GemDraw.BAD));
            segs.add(score < 0 ? new Seg(GemText.get("flow", token), GemDraw.TEXT)
                    : new Seg(GemText.name(score), GemDraw.color(score)));
        }
        segs.add(new Seg(GemText.card("inactive"), GemDraw.BAD));
        return GemRow.text(segs);
    }

    // ---- 原矿与药剂 ----

    private static GemTooltip raw(List<GemRule> rules, String item, boolean detail) {
        if (!detail) {
            return new GemTooltip(List.of(GemRow.text(List.of(new Seg(GemText.get("raw", "gem"), GemDraw.TEXT),
                    new Seg("　" + GemText.get("raw", "hint"), GemDraw.MUTE)))));
        }
        int tier = rules.get(0).tier;
        ItemStack agent = ItemStack.EMPTY;
        for (Map.Entry<String, GemProcessing.Agent> entry : GemProcessing.AGENTS.entrySet()) {
            if (entry.getValue().rank() == tier) agent = new ItemStack(AstralGems.item(entry.getKey()));
        }
        ItemStack icon = agent;
        List<GemRow> rows = new ArrayList<>(List.of(GemRow.gap(1), new GemRow(PLAIN, 18, (d, x, y, width) -> {
            d.item(icon, x, y);
            d.text(GemText.get("raw", "agent." + AstralGems.TIERS.get(tier - 1)), x + 20, y, GemDraw.TEXT);
            d.text(GemText.get("raw", "kinds").replace("{n}", "" + rules.size()), x + 20, y + 9.5F, GemDraw.MUTE);
        })));
        for (GemRule rule : rules) {
            rows.add(GemRow.line());
            rows.add(new GemRow(PLAIN, 11.5F, (d, x, y, width) -> {
                d.big(rule.letter(), x, y, GemDraw.WHITE, 1.1F);
                float at = x + GemDraw.width(rule.letter()) * 1.1F + 5;
                at += d.chip(GemText.name(rule.role), at, y, GemDraw.color(rule.role), false) + 4;
                GemRow.flow(d, rule.in, rule.out, at, y + 0.5F);
            }));
            rows.add(GemRow.paragraph(GemText.rule("fx", rule, null), PLAIN));
            for (GemRule.Channel channel : rule.badge) {
                GemRow flow = GemRow.flow(channel);
                rows.add(new GemRow(PLAIN, 10.5F, (d, x, y, width) ->
                        flow.painter().draw(d, x + d.text(GemText.card("badge"), x, y, GemDraw.BADGE) + 5, y, width)));
            }
        }
        return new GemTooltip(rows);
    }

    private static GemTooltip agent(GemProcessing.Agent agent, boolean detail) {
        List<GemRow> rows = new ArrayList<>(List.of(GemRow.text(GemText.get("agent", "use"), GemDraw.TEXT),
                GemRow.text(GemText.get("agent", agent.tier()), GemDraw.TEXT)));
        if (!detail) {
            rows.add(GemRow.text(GemText.get("raw", "hint"), GemDraw.MUTE));
            return new GemTooltip(rows);
        }
        rows.add(GemRow.line());
        rows.add(GemRow.say(GemText.get("agent", "stats").replace("{n%}", GemText.percent(agent.average()))));
        rows.add(GemRow.say(GemText.get("agent", "affixes").replace("{n}", GemText.stat(1 + 4 * agent.extraAffix()))
                .replace("{good%}", GemText.percent(agent.positiveAffix()))));
        return new GemTooltip(rows);
    }

    private static GemTooltip enhancer(GemProcessing.Enhancer enhancer) {
        String use = enhancer.stat() == null ? GemText.get("enhancer", "cleanse") : GemText.get("enhancer", "stat")
                .replace("{stat}", GemText.name(enhancer.stat())).replace("{n}", GemText.stat(enhancer.value()));
        String cost = GemText.get("enhancer", "cost").replace("{n}", "" + GemProcessing.maxEnhancements);
        return new GemTooltip(List.of(GemRow.say(use), GemRow.text(GemText.say(cost, GemDraw.MUTE))));
    }
}
