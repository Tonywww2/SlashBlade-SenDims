package com.tonywww.slashblade_sendims.client.astralgem;

import com.tonywww.deeprealm4th.astral.data.GemPayload.Affix;
import com.tonywww.deeprealm4th.astral.data.GemPayload.Stat;
import com.tonywww.slashblade_sendims.astralgem.AstralGems;
import com.tonywww.slashblade_sendims.astralgem.GemData;
import com.tonywww.slashblade_sendims.astralgem.GemProcessing;
import com.tonywww.slashblade_sendims.astralgem.GemRule;
import com.tonywww.slashblade_sendims.astralgem.GemRules;
import com.tonywww.slashblade_sendims.client.astralgem.GemDraw.Seg;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** 提示框里的一行。width 是自身至少需要的宽度，画的时候会拿到整个提示框的宽度。 */
record GemRow(float width, float height, Painter painter) {

    interface Painter {
        void draw(GemDraw d, float x, float y, float width);
    }

    /** 5×5 示意图里能读到的格子，用 列 + 行 × 5 表示；中心是自身。镜像另画。 */
    private static final Map<GemRule.Reach, List<Integer>> MAPS = new EnumMap<>(Map.of(
            GemRule.Reach.ADJACENT, List.of(7, 11, 13, 17),
            GemRule.Reach.DIAGONAL, List.of(6, 8, 16, 18),
            GemRule.Reach.GAP, List.of(2, 10, 14, 22),
            GemRule.Reach.RAYS, List.of(2, 7, 10, 11, 13, 14, 17, 22),
            GemRule.Reach.SQUARES, List.of(6, 7, 8, 11, 13, 16, 17, 18),
            GemRule.Reach.MIRROR, List.of(18)));

    static GemRow gap(float height) {
        return new GemRow(0, height, (d, x, y, width) -> {});
    }

    static GemRow text(List<Seg> segs) {
        return new GemRow(GemDraw.width(segs), 10, (d, x, y, width) -> d.text(segs, x, y));
    }

    static GemRow text(String text, int color) {
        return text(List.of(new Seg(text, color)));
    }

    static GemRow say(String text) {
        return text(GemText.say(text));
    }

    static GemRow paragraph(String text, float room) {
        List<List<Seg>> lines = GemText.wrap(text, room);
        return new GemRow(0, lines.size() * 10, (d, x, y, width) -> {
            for (int i = 0; i < lines.size(); i++) d.text(lines.get(i), x, y + i * 10);
        });
    }

    static GemRow line() {
        return new GemRow(0, 5, (d, x, y, width) -> d.fill(x, y + 2, x + width, y + 3, GemDraw.WHITE, 0.13F));
    }

    static GemRow section(String title) {
        return new GemRow(GemDraw.width(title), 12, (d, x, y, width) -> {
            float used = d.text(title, x, y + 1, GemDraw.HEAD);
            d.fill(x + used + 4, y + 5, x + width, y + 6, GemDraw.WHITE, 0.13F);
        });
    }

    // ---- 分数流向 ----

    /** 一组分数，写法同 GemRules：字母画图标和名字，其余取 flow 文案。d 为 null 时只量宽度，返回宽度。 */
    static float scores(GemDraw d, String text, float x, float y) {
        String sign = text.contains("x") ? "×" : text.contains("/") ? "／" : "＋";
        float at = x;
        for (String token : text.isEmpty() ? new String[0] : text.split("[+x/]")) {
            if (at > x) {
                if (d != null) d.text(sign, at, y, GemDraw.MUTE);
                at += GemDraw.width(sign);
            }
            int score = GemRules.score(token);
            String name = score < 0 ? GemText.get("flow", token) : GemText.name(score);
            if (score >= 0) {
                if (d != null) d.icon(score, at, y - 0.5F);
                at += 11;
            }
            if (d != null) d.text(name, at, y, score < 0 ? GemDraw.TEXT : GemDraw.color(score));
            at += GemDraw.width(name);
        }
        return at - x;
    }

    /** 输入、箭头、产出；没有输入时只有产出。 */
    static float flow(GemDraw d, String in, String out, float x, float y) {
        float at = x + scores(d, in, x, y);
        if (!in.isEmpty()) {
            if (d != null) d.arrow(at + 4, y);
            at += 15;
        }
        return at + scores(d, out, at, y) - x;
    }

    static GemRow flow(GemRule rule) {
        float width = flow(null, rule.in, rule.out, 0, 0);
        return new GemRow(width, 10.5F, (d, x, y, room) -> flow(d, rule.in, rule.out, x, y));
    }

    static GemRow flow(GemRule.Channel channel) {
        StringBuilder in = new StringBuilder();
        for (int score : channel.scores()) in.append(in.isEmpty() ? "" : "+").append(GemRules.LETTERS.charAt(score));
        String scores = in.toString(), name = GemText.get("attribute", channel.label());
        float room = flow(null, scores, "", 0, 0);
        return new GemRow(room + GemDraw.width(name), 10.5F, (d, x, y, width) -> {
            flow(d, scores, "", x, y);
            d.text(name, x + room, y, GemDraw.TEXT);
        });
    }

    // ---- 一颗宝石的数值 ----

    /** 三维三角图。marks 按三维顺序给出主属性下划线的颜色，0 表示不画。 */
    static GemRow radar(GemData gem, int[] marks) {
        return new GemRow(78, 68, (d, x, y, width) -> {
            float cx = x + 39, cy = y + 41;
            float[] dx = {0, 21.65F, -21.65F}, dy = {-25, 12.5F, 12.5F};
            for (int ring = 1; ring <= 3; ring++) {
                float r = ring / 3F, alpha = ring == 3 ? 0.6F : 0.2F;
                for (int i = 0; i < 3; i++) {
                    int j = (i + 1) % 3;
                    d.line(cx + dx[i] * r, cy + dy[i] * r, cx + dx[j] * r, cy + dy[j] * r, 0.5F, GemDraw.WHITE, alpha);
                }
            }
            float[] px = new float[3], py = new float[3];
            for (Stat stat : Stat.values()) {
                int i = stat.ordinal();
                float value = (float) Math.min(1.2, gem.fraction(stat));
                d.line(cx, cy, cx + dx[i], cy + dy[i], 0.4F, GemDraw.WHITE, 0.2F);
                px[i] = cx + dx[i] * value;
                py[i] = cy + dy[i] * value;
            }
            d.triangle(new float[]{px[0], px[2], px[1]}, new float[]{py[0], py[2], py[1]}, 0x8FB8FF, 0.42F);
            for (int i = 0; i < 3; i++) d.line(px[i], py[i], px[(i + 1) % 3], py[(i + 1) % 3], 0.8F, 0xBFD6FF, 1);
            float[] labelX = {cx, cx + 21, cx - 20}, labelY = {y + 2, y + 56, y + 56};
            for (Stat stat : Stat.values()) {
                int i = stat.ordinal();
                d.fill(px[i] - 1, py[i] - 1, px[i] + 1, py[i] + 1, GemDraw.color(stat), 1);
                String name = GemText.name(stat) + " ", value = GemText.stat(gem.effective(stat));
                float wide = GemDraw.width(name + value), left = labelX[i] - wide / 2, top = labelY[i];
                float used = d.text(name, left, top, GemDraw.color(stat));
                d.text(value, left + used, top, GemDraw.WHITE);
                if (marks[i] != 0) d.fill(left, top + 9.3F, left + wide, top + 10.3F, marks[i], 1);
            }
        });
    }

    static GemRow efficiency(double value, int color) {
        String name = GemText.card("efficiency"), percent = GemText.percent(value);
        return new GemRow(90, 10, (d, x, y, width) -> {
            float used = d.text(name, x, y, GemDraw.TEXT);
            d.right(percent, x + width, y, GemDraw.NUMBER);
            d.gauge((float) value, x + used + 4, y, width - used - 28, color);
        });
    }

    static String enhanced(GemData gem) {
        return gem.enhanced + "/" + GemProcessing.maxEnhancements;
    }

    static GemRow enhancements(GemData gem) {
        return new GemRow(90, 10, (d, x, y, width) -> {
            float used = d.text(GemText.card("enhanced"), x, y, GemDraw.TEXT);
            d.pips(gem.enhanced, GemProcessing.maxEnhancements, x + used + 4, y);
            d.right(enhanced(gem), x + width, y, GemDraw.WHITE);
        });
    }

    /** 词条、强化：标题后面接一排标签，放不下就换行。 */
    static GemRow affixes(String name, List<Affix> affixes, float room) {
        List<Seg> chips = affixes.stream().map(GemText::affix).toList();
        float[] lefts = new float[chips.size()], tops = new float[chips.size()];
        float at = 22, top = 0;
        for (int i = 0; i < chips.size(); i++) {
            float wide = Mth.ceil(GemDraw.width(chips.get(i).text())) + 6;
            if (at + wide > room && at > 22) {
                at = 22;
                top += 12;
            }
            lefts[i] = at;
            tops[i] = top;
            at += wide + 3;
        }
        return new GemRow(0, top + 12, (d, x, y, width) -> {
            d.text(name, x, y, GemDraw.HEAD);
            for (int i = 0; i < chips.size(); i++) {
                Seg chip = chips.get(i);
                float left = x + lefts[i], up = y + tops[i], wide = Mth.ceil(GemDraw.width(chip.text())) + 6;
                d.fill(left, up - 1, left + wide, up + 10, chip.color(), 0.15F);
                d.text(chip.text(), left + 3, up + 0.5F, chip.color());
            }
        });
    }

    // ---- 版式 ----

    /** 左栏三角图，右栏逐行排列，中间一条竖线。 */
    static GemRow columns(GemRow left, List<GemRow> right) {
        float height = 0, room = 0;
        for (GemRow row : right) {
            height += row.height;
            room = Math.max(room, row.width);
        }
        float full = Math.max(left.height, height);
        return new GemRow(Math.max(GemCards.WIDTH, GemCards.RIGHT + room), full, (d, x, y, width) -> {
            left.painter.draw(d, x, y, 78);
            d.fill(x + 82, y + 1, x + 83, y + full - 1, GemDraw.WHITE, 0.16F);
            float top = y;
            for (GemRow row : right) {
                row.painter.draw(d, x + GemCards.RIGHT, top, width - GemCards.RIGHT);
                top += row.height;
            }
        });
    }

    static GemRow chips(List<Seg> chips, int solid, String big) {
        float used = 0;
        for (Seg chip : chips) used += Mth.ceil(GemDraw.width(chip.text())) + 9;
        return new GemRow(used + (big.isEmpty() ? 0 : GemDraw.width(big) * 1.4F + 4), 13, (d, x, y, width) -> {
            float at = x;
            for (int i = 0; i < chips.size(); i++) {
                at += d.chip(chips.get(i).text(), at, y + 1.5F, chips.get(i).color(), i < solid) + 3;
            }
            d.big(big, x + width - GemDraw.width(big) * 1.4F, y + 0.3F, GemDraw.NUMBER, 1.4F);
        });
    }

    /** 读取范围：左边位置示意，右边位置名与能读的宝石。 */
    static GemRow reads(GemRule rule, float room) {
        List<GemRule> readable = rule.readable(), others = new ArrayList<>();
        for (GemRule other : readable) if (other.role != GemRule.Role.PRODUCER) others.add(other);
        boolean producers = others.size() < readable.size(), many = others.size() > 40;
        String kinds = GemText.card(!many ? "producers" : producers ? "any_filler" : "readers");
        List<ItemStack> icons = many ? List.of()
                : others.stream().map(other -> new ItemStack(AstralGems.item(other.item))).toList();
        int perLine = (int) ((room - 36) / 18), color = GemDraw.color(rule.role);
        boolean titled = many || producers;
        float height = Math.max(31, 10 + (titled ? 10 : 0) + Mth.ceil((float) icons.size() / perLine) * 18 + 2);
        return new GemRow(0, height, (d, x, y, width) -> {
            map(d, rule.reach, x, y + 1, color);
            d.text(GemText.get("reach", rule.reach.name().toLowerCase(Locale.ROOT)), x + 36, y + 1, GemDraw.TEXT);
            float top = y + 11;
            if (titled) {
                float used = d.text(kinds, x + 36, top, many ? GemDraw.TEXT : GemDraw.color(GemRule.Role.PRODUCER));
                if (!icons.isEmpty()) d.text(GemText.card("and"), x + 36 + used, top, GemDraw.TEXT);
                top += 10;
            }
            for (int i = 0; i < icons.size(); i++) {
                float left = x + 36 + i % perLine * 18, row = top + i / perLine * 18;
                d.fill(left, row, left + 17, row + 17, GemDraw.WHITE, 0.07F);
                d.item(icons.get(i), left, row);
                d.letter(others.get(i).letter(), left + 11, row + 9);
            }
        });
    }

    private static void map(GemDraw d, GemRule.Reach reach, float x, float y, int color) {
        boolean mirror = reach == GemRule.Reach.MIRROR;
        int self = mirror ? 6 : 12;
        for (int i = 0; i < 25; i++) {
            float left = x + i % 5 * 6, top = y + i / 5 * 6;
            if (i == self) {
                d.fill(left, top, left + 5, top + 5, color, 1);
                d.fill(left + 1, top + 1, left + 4, top + 4, GemDraw.WHITE, 0.85F);
            } else if (MAPS.get(reach).contains(i)) {
                d.fill(left, top, left + 5, top + 5, color, 0.42F);
                d.frame(left, top, left + 5, top + 5, color, 0.9F);
            } else {
                d.fill(left, top, left + 5, top + 5, GemDraw.WHITE, 0.09F);
            }
        }
        if (mirror) d.fill(x + 14, y + 14, x + 15, y + 15, GemDraw.WHITE, 0.8F);
    }
}
