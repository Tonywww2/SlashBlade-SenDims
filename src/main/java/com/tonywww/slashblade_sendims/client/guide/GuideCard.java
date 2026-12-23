package com.tonywww.slashblade_sendims.client.guide;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tonywww.slashblade_sendims.tutorial.AutoClient;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraftforge.fml.ModList;
import org.joml.Matrix4f;

import java.util.List;
import java.util.regex.Pattern;

import static com.tonywww.slashblade_sendims.client.guide.GuideOverlay.quad;

/** 锚点连线末端的只读说明。文字和按键只在内容或布局变化时重新解析和换行。 */
final class GuideCard {
    private GuideCard() {}

    static final int SIGNAL = 0xF6DF44, DONE = 0x6FDC6A;
    private static final int CHALK = 0xF7F9F7, SECONDARY = 0xCCD6D8;
    private static final int PAD = 8, LINE = 11, CHECK = 12;
    private static final Pattern EMPHASIS = Pattern.compile("\\[([^]]+)]");
    private static final Minecraft MC = Minecraft.getInstance();
    private static int view = -1, width, height, countX;
    private static float scale;
    private static boolean ready, checked, hud, hasPrevious;
    private static String language = "", count;
    private static List<FormattedCharSequence> title, body, status, hint;

    static void dispose() {
        view = -1;
    }

    /** 优先利用容器外的空白，小窗口等比缩小，避免遮挡物品栏、字幕和准星。 */
    static float prepare(GuiGraphics g, Screen screen, boolean anchored) {
        int desired = Mth.clamp(Math.round(g.guiWidth() * .30f), 150, 198);
        if (screen == null) desired = Math.min(desired, g.guiWidth() / 2 - 22);
        int space = desired;
        if (screen instanceof AbstractContainerScreen<?> panel) {
            float s = GuideAnchors.scale(panel);
            int left = Math.round(panel.getGuiLeft() * s), rightSpace = g.guiWidth() - left - Math.round(panel.getXSize() * s);
            space = (anchored ? left : rightSpace) - 16;
        }
        int w = Math.min(desired, Math.max(140, space));
        String lang = MC.getLanguageManager().getSelected();
        boolean done = GuideRuntime.checked(), enabled = !GuideRuntime.holding() && GuideRuntime.canAdvance();
        boolean previous = AutoClient.hasPreviousGuide();
        if (view != GuideRuntime.view() || w != width || ready != enabled || checked != done || hasPrevious != previous
                || !language.equals(lang) || hud != (screen == null)) {
            view = GuideRuntime.view();
            checked = done;
            language = lang;
            width = w;
            hud = screen == null;
            ready = enabled;
            hasPrevious = previous;
            layout();
        }
        int reserve = hud ? (anchored ? 56 : 96) : 12;
        scale = Mth.clamp((g.guiHeight() - reserve) / (float)height, .1f, 1f);
        if (space < w) scale = Math.min(scale, Math.max(.67f, space / (float)w));
        return scale * height;
    }

    static float width() { return scale * width; }

    private static void layout() {
        Font font = MC.font;
        var guide = GuideRuntime.guide();
        var step = GuideRuntime.shownStep();
        boolean last = GuideRuntime.shownIndex() >= guide.steps.size() - 1;
        boolean review = GuideRuntime.isReviewMode(), prior = GuideRuntime.isReviewingStep();
        int available = width - 2 * PAD;
        count = (GuideRuntime.shownIndex() + 1) + "/" + guide.steps.size();
        countX = width - PAD - font.width(count);
        String name = guide.title.resolve() + (review ? I18n.get("sdbf_guide.review_tag") : "");
        title = font.split(Component.literal(name).withStyle(style -> style.withBold(true)), countX - PAD - 5);
        body = font.split(emphasize(replaceLabels(AutoClient.opener(step.text.resolve()))), available);

        // 逐步确认只在满足条件后提示 →，手册及回看则始终允许翻页。
        String next = I18n.get(last ? "sdbf_guide.prompt.finish" : "sdbf_guide.prompt.next");
        String note;
        if (GuideRuntime.holding()) note = I18n.get(last ? "sdbf_guide.card.done_last" : "sdbf_guide.card.done");
        else if (review) note = next;
        else if (prior) note = I18n.get("sdbf_guide.prompt.forward");
        else if (guide.confirm) {
            if (!ready) note = I18n.get("sdbf_guide.card.wait");
            else if (step.done == null) note = next;
            else note = I18n.get("sdbf_guide.card.ready") + " · " + next;
        } else if (step.advanceKey) {
            note = replaceLabels(step.prompt.resolve());
            if (note.isBlank()) note = next;
        } else note = I18n.get("sdbf_guide.card.auto");
        status = font.split(Component.literal(note), checked ? available - CHECK : available);

        String skipKey = GuideKeys.SKIP.getTranslatedKeyMessage().getString();
        String actions;
        if (GuideRuntime.shownIndex() > 0) {
            actions = I18n.get(review ? "sdbf_guide.hint.review_step_back" : "sdbf_guide.hint.step_back", skipKey);
        } else if (hasPrevious) {
            actions = I18n.get(review ? "sdbf_guide.hint.review_prev" : "sdbf_guide.hint.prev",
                    GuideKeys.PREV.getTranslatedKeyMessage().getString(), skipKey);
        } else {
            actions = I18n.get(review ? "sdbf_guide.hint.review" : "sdbf_guide.hint", skipKey);
        }
        hint = font.split(Component.literal(actions), available);
        height = PAD * 2 + LINE * (title.size() + body.size() + status.size() + hint.size()) + 14;
    }

    private static Component emphasize(String text) {
        var result = Component.empty();
        var matcher = EMPHASIS.matcher(text);
        int start = 0;
        while (matcher.find()) {
            result.append(text.substring(start, matcher.start()));
            result.append(Component.literal(matcher.group(1)).withStyle(style -> style.withColor(SIGNAL)));
            start = matcher.end();
        }
        return result.append(text.substring(start));
    }

    static void draw(GuiGraphics g, float x, float y, float alpha) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1f);
        Matrix4f m = g.pose().last().pose();
        VertexConsumer vc = g.bufferSource().getBuffer(RenderType.gui());
        int a = Math.max(5, Math.round(alpha * 255)) << 24;
        int track = PAD + LINE * title.size() + 1;
        quad(vc, m, 2, 2, width + 2, height + 2, 0x10161C, .14f * alpha);
        quad(vc, m, 0, 0, width, height, 0x181E20, .84f * alpha);
        GuideOverlay.outline(vc, m, 0, 0, width, height, CHALK, .36f * alpha);
        quad(vc, m, 0, 0, 2, height, checked ? DONE : SIGNAL, alpha);
        int steps = GuideRuntime.guide().steps.size();
        float segment = (width - 2 * PAD + 2f) / steps;
        for (int i = 0; i < steps; i++) {
            float x0 = PAD + i * segment;
            quad(vc, m, x0, track, x0 + segment - Math.min(2, segment * .25f), track + 1,
                    i > GuideRuntime.shownIndex() ? 0x636969 : checked && i == GuideRuntime.shownIndex() ? DONE : SIGNAL, alpha);
        }
        if (checked) {
            // 完成提示：绿色底条加勾；停留的时间沿卡片底边走完
            int sy = track + 6 + LINE * body.size() + 4;
            quad(vc, m, 2, sy - 3, width, sy + LINE * status.size(), DONE, .2f * alpha);
            GuideOverlay.check(vc, m, PAD, sy + 1, DONE, GuideRuntime.checkedMs() / (float) GuideOverlay.CHECK_MS, alpha);
            if (GuideRuntime.holding()) quad(vc, m, 2, height - 1, 2 + (width - 2) * GuideRuntime.holdProgress(MC.getFrameTime()), height, DONE, alpha);
        }
        g.flush();
        MC.font.drawInBatch(count, countX, PAD, a | (checked ? DONE : SIGNAL), false, m, g.bufferSource(),
                Font.DisplayMode.NORMAL, 0, 0xF000F0);
        lines(g, title, PAD, PAD, a | CHALK);
        int ty = lines(g, body, PAD, track + 6, a | CHALK);
        ty = lines(g, status, checked ? PAD + CHECK : PAD, ty + 4, a | (checked ? DONE : ready ? SIGNAL : SECONDARY));
        lines(g, hint, PAD, ty + 3, a | SECONDARY);
        g.flush();
        g.pose().popPose();
    }

    private static int lines(GuiGraphics g, List<FormattedCharSequence> lines, int x, int y, int color) {
        for (FormattedCharSequence line : lines) {
            MC.font.drawInBatch(line, x, y, color, false, g.pose().last().pose(),
                    g.bufferSource(), Font.DisplayMode.NORMAL, 0, 0xF000F0);
            y += LINE;
        }
        return y;
    }

    private static String replaceLabels(String text) {
        if (text == null || text.isEmpty()) return "";
        if (text.contains("{bind:")) {
            for (KeyMapping key : MC.options.keyMappings) {
                String token = "{bind:" + key.getName() + "}";
                if (!text.contains(token)) continue;
                String label = key.isUnbound() ? I18n.get(key.getName()) : key.getTranslatedKeyMessage().getString();
                text = text.replace(token, label);
                if (!text.contains("{bind:")) break;
            }
            text = text.replaceAll("\\{bind:([^}]+)\\}", "$1");
        }
        if (text.contains("{jei:") && ModList.get().isLoaded("jei")) text = JeiGuideAdapter.replaceKeyLabels(text);
        return text;
    }
}
