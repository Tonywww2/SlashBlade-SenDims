package com.tonywww.slashblade_sendims.client.astralgem;

import com.tonywww.deeprealm4th.astral.ScoreType;
import com.tonywww.deeprealm4th.astral.data.GemPayload.Affix;
import com.tonywww.deeprealm4th.astral.data.GemPayload.Operation;
import com.tonywww.deeprealm4th.astral.data.GemPayload.Stat;
import com.tonywww.slashblade_sendims.astralgem.AstralGems;
import com.tonywww.slashblade_sendims.astralgem.GemCalc;
import com.tonywww.slashblade_sendims.astralgem.GemData;
import com.tonywww.slashblade_sendims.astralgem.GemRule;
import com.tonywww.slashblade_sendims.client.astralgem.GemDraw.Seg;
import net.minecraft.locale.Language;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 文案与数字：读取语言文件、代入规则参数、上色、折行。 */
final class GemText {
    private static final Pattern SLOT = Pattern.compile("\\{(\\w+)(%?)}");
    private static final String NUMBERS = "[×＋+−-]?\\d[\\d,]*(?:\\.\\d+)?(?:～\\d+)?(?:%|万|亿)?";
    private static final String NOT_FIRST = "，。；：、）！？ ";

    /** 需要上色的词：三维与六种分数的名字。随语言文件重建。 */
    private static final Map<String, Integer> COLORS = new HashMap<>();
    private static Language language;
    private static Pattern words;

    private GemText() {}

    static String get(String group, String name) {
        return Language.getInstance().getOrDefault(group + ".sdbf_astral." + name);
    }

    static String card(String name) {
        return get("card", name);
    }

    static String name(Stat stat) {
        return get("stat", stat.name().toLowerCase(Locale.ROOT));
    }

    static String name(GemRule.Role role) {
        return get("role", role.name().toLowerCase(Locale.ROOT));
    }

    static String name(int score) {
        return Language.getInstance().getOrDefault("score.deeprealm_4th." + ScoreType.values()[score].id());
    }

    static String gemName(GemRule rule) {
        return AstralGems.item(rule.item).getDescription().getString();
    }

    /** 一条规则的说明（fx）或算式（calc）。{K} 之类取自 balance.js，{K%} 写成百分比。gem 只在算式里用到。 */
    static String rule(String group, GemRule rule, GemData gem) {
        String key = group + ".sdbf_astral." + rule.number + "." + rule.primary;
        if (!Language.getInstance().has(key)) return "";
        return fill(Language.getInstance().getOrDefault(key), rule, gem);
    }

    private static String fill(String text, GemRule rule, GemData gem) {
        return SLOT.matcher(text).replaceAll(slot -> {
            if (slot.group(1).equals("item")) return Matcher.quoteReplacement(gemName(rule));
            double value = value(slot.group(1), rule, gem);
            return slot.group(2).isEmpty() ? new DecimalFormat("#,##0.##").format(value) : percent(value);
        });
    }

    private static double value(String name, GemRule rule, GemData gem) {
        GemRule.Params p = rule.p;
        return switch (name) {
            case "K2" -> p.K() * p.K();
            case "log2" -> p.bonus() * Math.log(2);
            case "seconds" -> p.periodTicks() / 20;
            case "shareStep" -> (p.maxShare() - p.share()) / 5;
            case "emptyHealth" -> p.lowHealth() - p.healthWidth() / 2;
            case "power" -> GemCalc.power(p, gem.efficiency(rule.role.main));
            default -> rule.numbers.get(name).getAsDouble();
        };
    }

    // ---- 数字 ----

    static String percent(double value) {
        return Math.round(value * 100) + "%";
    }

    static String score(double value) {
        if (value >= 1e12) return String.format(Locale.ROOT, "%.2e", value).replace("e+", "e");
        if (value >= 1e8) return String.format(Locale.ROOT, "%.2f亿", value / 1e8);
        if (value >= 1e5) return String.format(Locale.ROOT, "%.1f万", value / 1e4);
        return String.format(Locale.ROOT, "%,d", Math.round(value));
    }

    static String stat(double value) {
        return new DecimalFormat(value >= 100 ? "0" : value >= 1 ? "0.#" : "0.##").format(value);
    }

    static Seg affix(Affix affix) {
        boolean percent = affix.operation() == Operation.PERCENT, good = affix.value() > 0;
        String amount = stat(Math.abs(affix.value()) * (percent ? 100 : 1)) + (percent ? "%" : "");
        return new Seg(name(affix.stat()) + (good ? " +" : " −") + amount, good ? GemDraw.GOOD : GemDraw.BAD);
    }

    /** 徽章在某个分数下的加成。换算系数大于 1 的属性是点数，其余是百分比。 */
    static String bonus(GemData gem, GemRule.Channel channel, double score) {
        double value = AstralGems.badgeBonus(gem, channel, score);
        return "+" + (channel.factor() > 1 ? String.format(Locale.ROOT, "%.1f", value)
                : String.format(Locale.ROOT, "%.1f%%", value * 100));
    }

    // ---- 上色与折行 ----

    private static void prepare() {
        if (language == Language.getInstance()) return;
        language = Language.getInstance();
        COLORS.clear();
        for (Stat stat : Stat.values()) COLORS.put(name(stat), GemDraw.color(stat));
        for (int score = 0; score < 6; score++) COLORS.put(name(score), GemDraw.color(score));
        List<String> names = COLORS.keySet().stream().map(Pattern::quote).toList();
        words = Pattern.compile(String.join("|", names) + "|" + NUMBERS);
    }

    static List<Seg> say(String text, int color) {
        prepare();
        List<Seg> segs = new ArrayList<>();
        Matcher word = words.matcher(text);
        int from = 0;
        while (word.find()) {
            if (word.start() > from) segs.add(new Seg(text.substring(from, word.start()), color));
            segs.add(new Seg(word.group(), COLORS.getOrDefault(word.group(), GemDraw.NUMBER)));
            from = word.end();
        }
        if (from < text.length()) segs.add(new Seg(text.substring(from), color));
        return segs;
    }

    static List<Seg> say(String text) {
        return say(text, GemDraw.TEXT);
    }

    /** 名词和数字不拆开，行首不放标点和空格。 */
    static List<List<Seg>> wrap(String text, float width) {
        List<List<Seg>> lines = new ArrayList<>();
        List<Seg> line = new ArrayList<>();
        float used = 0;
        for (Seg seg : say(text)) {
            List<String> units = seg.color() != GemDraw.TEXT ? List.of(seg.text())
                    : seg.text().codePoints().mapToObj(Character::toString).toList();
            StringBuilder run = new StringBuilder();
            for (String unit : units) {
                float next = GemDraw.width(unit);
                if (used + next > width && used > 0 && !NOT_FIRST.contains(unit)) {
                    if (!run.isEmpty()) line.add(new Seg(run.toString(), seg.color()));
                    run.setLength(0);
                    lines.add(line);
                    line = new ArrayList<>();
                    used = 0;
                }
                if (used == 0 && unit.equals(" ")) continue;
                run.append(unit);
                used += next;
            }
            if (!run.isEmpty()) line.add(new Seg(run.toString(), seg.color()));
        }
        if (!line.isEmpty()) lines.add(line);
        return lines;
    }
}
