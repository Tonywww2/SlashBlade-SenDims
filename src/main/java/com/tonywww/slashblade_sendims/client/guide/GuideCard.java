package com.tonywww.slashblade_sendims.client.guide;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix4f;

import java.util.List;

/**
 * 文本卡：Tetra 的提示面板做底，上面是标题（教程名 · 第几步）、正文和底部提示。
 * 文字优先用 ApricityUI 排版的离屏贴图；不可用或还没就绪时用原版字体，内容只在换步骤时重新折行。
 */
final class GuideCard {
    private GuideCard() {
    }

    /** 和 Tetra 提示面板等宽，横向不拉伸。 */
    static final int WIDTH = GuideSprites.PANEL_W;
    static final int PAD_X = 8, PAD_TOP = 7, PAD_BOTTOM = 7;
    static final int TEXT_W = WIDTH - PAD_X * 2;
    private static final int LINE = 10;
    /** ApricityUI 文字最多等这么久，超时先用原版字体顶上。 */
    private static final long AUI_WAIT_MS = 300;

    /** 颜色取自 Tetra 的 GuiColors：hover、normal、muted。 */
    static final int TITLE = 0xFFFFCC, BODY = 0xFFFFFF, HINT = 0x7F7F7F;
    private static final int PLAIN_BG = 0x000000, PLAIN_BORDER = 0xAEAEAE;

    private static final AuiGuideCard AUI = new AuiGuideCard();
    private static int version = -1;
    private static long contentTime;
    private static String title = "", body = "", hint = "";
    private static List<FormattedCharSequence> titleLines = List.of(), bodyLines = List.of();
    private static FormattedCharSequence hintLine = FormattedCharSequence.EMPTY;
    private static float plainTextH;
    /** 本帧文字用哪种：0 不画卡片，1 原版字体，2 ApricityUI。 */
    private static int mode;
    private static float textH;

    /** 每帧在画任何东西之前调用。返回卡片总高度；0 表示这一帧先不画卡片。 */
    static float prepare(GuiGraphics g) {
        int v = GuideRuntime.version();
        if (v != version) {
            version = v;
            contentTime = Util.getMillis();
            GuideDefinition def = GuideRuntime.guide();
            GuideDefinition.Step step = GuideRuntime.step();
            String name = def.title.resolve();
            title = (name.isEmpty() ? "" : name + "  ·  ") + (GuideRuntime.stepIndex() + 1) + "/" + def.steps.size();
            body = step.text.resolve();
            if (body.contains("{jei:") && net.minecraftforge.fml.ModList.get().isLoaded("jei")) {
                body = JeiGuideAdapter.replaceKeyLabels(body);
            }
            hint = I18n.get("sdbf_guide.hint", GuideKeys.SKIP.getTranslatedKeyMessage().getString());
            Font font = Minecraft.getInstance().font;
            titleLines = font.split(Component.literal(title), TEXT_W);
            bodyLines = font.split(Component.literal(body), TEXT_W);
            hintLine = Component.literal(hint).getVisualOrderText();
            plainTextH = titleLines.size() * LINE + 3 + bodyLines.size() * LINE + 4 + 8;
        }
        if (AuiGuideCard.available() && AUI.prepare(g, version, title, body, hint)) {
            mode = 2;
            textH = AUI.height();
        } else if (AuiGuideCard.available() && Util.getMillis() - contentTime < AUI_WAIT_MS) {
            mode = 0;
            return 0f;
        } else {
            mode = 1;
            textH = plainTextH;
        }
        return Math.max(GuideSprites.PANEL_TOP + GuideSprites.PANEL_BOTTOM + 4, PAD_TOP + textH + PAD_BOTTOM);
    }

    /** 没有 Tetra 时，在引导那一批纯色四边形里画一个简单面板。 */
    static void drawPlainPanel(VertexConsumer vc, Matrix4f m, float x, float y, float h, float alpha) {
        GuideOverlay.quad(vc, m, x, y, x + WIDTH, y + h, PLAIN_BG, 0.8f * alpha);
        GuideOverlay.outline(vc, m, x + 1, y + 1, WIDTH - 2, h - 2, PLAIN_BORDER, alpha);
    }

    /** 面板画完以后调用：文字。 */
    static void drawText(GuiGraphics g, float x, float y, float alpha) {
        float tx = x + PAD_X, ty = y + PAD_TOP;
        if (mode == 2) {
            AUI.blit(g, tx, ty, alpha);
            return;
        }
        if (mode != 1) return;
        int a = Math.max(5, (int) (alpha * 255f)) << 24;
        Font font = Minecraft.getInstance().font;
        int ix = Math.round(tx);
        int iy = Math.round(ty);
        for (FormattedCharSequence line : titleLines) {
            font.drawInBatch(line, ix, iy, a | TITLE, false, g.pose().last().pose(), g.bufferSource(), Font.DisplayMode.NORMAL, 0, 0xF000F0);
            iy += LINE;
        }
        iy += 3;
        for (FormattedCharSequence line : bodyLines) {
            font.drawInBatch(line, ix, iy, a | BODY, false, g.pose().last().pose(), g.bufferSource(), Font.DisplayMode.NORMAL, 0, 0xF000F0);
            iy += LINE;
        }
        iy += 4;
        font.drawInBatch(hintLine, ix, iy, a | HINT, false, g.pose().last().pose(), g.bufferSource(), Font.DisplayMode.NORMAL, 0, 0xF000F0);
        g.flush();
    }

    static void dispose() {
        AUI.dispose();
        version = -1;
    }
}
