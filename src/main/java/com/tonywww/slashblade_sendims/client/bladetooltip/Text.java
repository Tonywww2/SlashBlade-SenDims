package com.tonywww.slashblade_sendims.client.bladetooltip;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.StringDecomposer;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 一段文字，放不下就折行：数字和英文单词不拆开，行首不放标点。 */
final class Text implements Block {
    private static final Pattern WORD = Pattern.compile("([+\\-−×]?\\d[\\d,]*(?:[.:]\\d+)?%?)|[A-Za-z]+|\\n|.");
    private static final String CLOSING = "，。；：、）」』】！？,.;:!?)]", OPENING = "（「『【([";

    private record Word(String text, Style style, float width) {}

    private final Component text;
    private final int color;
    /** 说明文字：数字单独着色，宽度完全听外面的。 */
    private final boolean prose;
    private final float natural;
    private List<Word> words;
    private List<Component> lines;
    private float wrapped = -1;

    private Text(Component text, int color, boolean prose) {
        this.text = text;
        this.color = color;
        this.prose = prose;
        this.natural = prose ? 0 : Draw.width(text);
    }

    static Text line(Component text, int color) {
        return new Text(text, color, false);
    }

    static Text prose(Component text, int color) {
        return new Text(text, color, true);
    }

    static MutableComponent lang(String key, Object... args) {
        return Component.translatable("tooltip.slashblade_sendims.blade." + key, args);
    }

    static MutableComponent colored(Component text, int color) {
        return text.copy().withStyle(style -> style.withColor(color));
    }

    static MutableComponent colored(String text, int color) {
        return colored(Component.literal(text), color);
    }

    /** 去掉文字自带的颜色和粗体。 */
    static MutableComponent plain(Component text) {
        return Component.literal(ChatFormatting.stripFormatting(text.getString()));
    }

    @Override
    public float width() {
        return natural;
    }

    @Override
    public float height(float width) {
        return lines(width).size() * LINE;
    }

    @Override
    public void draw(Draw draw, float x, float y, float width) {
        for (Component line : lines(width)) {
            draw.text(line, x, y, color);
            y += LINE;
        }
    }

    private List<Component> lines(float width) {
        if (wrapped != width) {
            wrapped = width;
            lines = !prose && natural <= width + 0.5F ? List.of(text) : wrap(width);
        }
        return lines;
    }

    private List<Component> wrap(float width) {
        if (words == null) words = split();
        List<Component> lines = new ArrayList<>();
        List<Word> line = new ArrayList<>();
        float used = 0;
        for (Word word : words) {
            boolean paragraph = word.text.equals("\n");
            if (!line.isEmpty() && (paragraph || used + word.width > width)) {
                Word last = line.get(line.size() - 1);
                boolean carry = !paragraph && line.size() > 1
                        && (CLOSING.contains(word.text) || OPENING.contains(last.text));
                if (carry) line.remove(line.size() - 1);
                lines.add(join(line));
                line.clear();
                if (carry) line.add(last);
                used = carry ? last.width : 0;
                if (!carry && word.text.isBlank()) continue;
            }
            if (paragraph) continue;
            line.add(word);
            used += word.width;
        }
        if (!line.isEmpty()) lines.add(join(line));
        return lines;
    }

    private List<Word> split() {
        StringBuilder plain = new StringBuilder();
        List<Style> styles = new ArrayList<>();
        text.visit((style, part) -> {
            StringDecomposer.iterateFormatted(part, style, (at, shown, point) -> {
                plain.appendCodePoint(point);
                for (int i = Character.charCount(point); i > 0; i--) styles.add(shown);
                return true;
            });
            return Optional.empty();
        }, Style.EMPTY);
        List<Word> words = new ArrayList<>();
        Matcher matcher = WORD.matcher(plain);
        while (matcher.find()) {
            Style style = styles.get(matcher.start());
            if (style.getColor() == null) {
                style = style.withColor(prose && matcher.group(1) != null ? Draw.NUMBER : color);
            }
            words.add(new Word(matcher.group(), style, Draw.width(FormattedText.of(matcher.group(), style))));
        }
        return words;
    }

    /** 相邻的同色文字合成一段。 */
    private static Component join(List<Word> words) {
        MutableComponent line = Component.empty();
        StringBuilder run = new StringBuilder();
        for (int i = 0; i < words.size(); i++) {
            Style style = words.get(i).style;
            run.append(words.get(i).text);
            if (i + 1 == words.size() || !words.get(i + 1).style.equals(style)) {
                line.append(Component.literal(run.toString()).setStyle(style));
                run.setLength(0);
            }
        }
        return line;
    }
}
