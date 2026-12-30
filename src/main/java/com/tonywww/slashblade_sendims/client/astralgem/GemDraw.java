package com.tonywww.slashblade_sendims.client.astralgem;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tonywww.deeprealm4th.astral.ScoreType;
import com.tonywww.deeprealm4th.astral.data.GemPayload.Stat;
import com.tonywww.deeprealm4th.astral.score.AstralScoreColors;
import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.astralgem.GemRule.Role;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** 提示框与容器界面共用的绘图。坐标以界面像素为单位，可以带小数。 */
final class GemDraw {
    static final int TEXT = 0xD5DAE1, MUTE = 0x8A93A1, WHITE = 0xFFFFFF, HEAD = 0xA9C7E8, NUMBER = 0xFFE27A;
    static final int GOOD = 0x7FE08A, BAD = 0xFF8080, OVER = 0xFFB020, USED = 0x8FE3FF;
    static final int FILLER = 0x9FB4FF, BADGE = 0xFFC46B;
    private static final int[] STATS = {0x87CEEB, 0x9ACD32, 0xF2F5FA}, ROLES = {0xF2C14E, 0x6FD3FF, 0xD98CFF};
    /** 六种分数的 9×9 图标，横向排列，顺序同 ScoreType。 */
    private static final ResourceLocation ICONS = SenDims.prefix("textures/gui/astral_scores.png");

    /** 一段同色文字。 */
    record Seg(String text, int color) {}

    final GuiGraphics g;
    private final RenderType layer;

    GemDraw(GuiGraphics g, RenderType layer) {
        this.g = g;
        this.layer = layer;
    }

    static int color(Stat stat) {
        return STATS[stat.ordinal()];
    }

    static int color(Role role) {
        return ROLES[role.ordinal()];
    }

    static int color(int score) {
        return AstralScoreColors.rgb(ScoreType.values()[score]);
    }

    // ---- 图形 ----

    private void point(float x, float y, int color, float alpha) {
        VertexConsumer out = g.bufferSource().getBuffer(layer);
        out.vertex(g.pose().last().pose(), x, y, 0).color(Math.round(alpha * 255) << 24 | color).endVertex();
    }

    void fill(float x0, float y0, float x1, float y1, int color, float alpha) {
        point(x0, y0, color, alpha);
        point(x0, y1, color, alpha);
        point(x1, y1, color, alpha);
        point(x1, y0, color, alpha);
    }

    /** 顶点按逆时针给出。 */
    void triangle(float[] xs, float[] ys, int color, float alpha) {
        for (int i = 0; i < 4; i++) point(xs[Math.min(i, 2)], ys[Math.min(i, 2)], color, alpha);
    }

    /** 两侧渐隐的细线，斜线不会有锯齿。 */
    void line(float x0, float y0, float x1, float y1, float width, int color, float alpha) {
        float dx = x1 - x0, dy = y1 - y0, k = width / Mth.sqrt(dx * dx + dy * dy), nx = -dy * k, ny = dx * k;
        for (int side = -1; side < 1; side++) {
            float near = side, far = side + 1;
            point(x0 + nx * near, y0 + ny * near, color, side < 0 ? 0 : alpha);
            point(x0 + nx * far, y0 + ny * far, color, side < 0 ? alpha : 0);
            point(x1 + nx * far, y1 + ny * far, color, side < 0 ? alpha : 0);
            point(x1 + nx * near, y1 + ny * near, color, side < 0 ? 0 : alpha);
        }
    }

    /** 四角各缺 1 像素的实心矩形。 */
    void box(float x0, float y0, float x1, float y1, int color, float alpha) {
        fill(x0 + 1, y0, x1 - 1, y1, color, alpha);
        fill(x0, y0 + 1, x0 + 1, y1 - 1, color, alpha);
        fill(x1 - 1, y0 + 1, x1, y1 - 1, color, alpha);
    }

    /** 与 box 同形的 1 像素边框。 */
    void frame(float x0, float y0, float x1, float y1, int color, float alpha) {
        fill(x0 + 1, y0, x1 - 1, y0 + 1, color, alpha);
        fill(x0 + 1, y1 - 1, x1 - 1, y1, color, alpha);
        fill(x0, y0 + 1, x0 + 1, y1 - 1, color, alpha);
        fill(x1 - 1, y0 + 1, x1, y1 - 1, color, alpha);
    }

    /** 贴着 16×16 格子外沿的一圈。 */
    void outline(float x, float y, int color, float alpha) {
        fill(x - 1, y - 1, x + 17, y, color, alpha);
        fill(x - 1, y + 16, x + 17, y + 17, color, alpha);
        fill(x - 1, y, x, y + 16, color, alpha);
        fill(x + 16, y, x + 17, y + 16, color, alpha);
    }

    void icon(int score, float x, float y) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.blit(ICONS, 0, 0, score * 9, 0, 9, 9, 54, 9);
        g.pose().popPose();
    }

    void item(ItemStack stack, float x, float y) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.renderFakeItem(stack, 0, 0);
        g.pose().popPose();
    }

    // ---- 文字 ----

    static Font font() {
        return Minecraft.getInstance().font;
    }

    static float width(String text) {
        return font().getSplitter().stringWidth(text);
    }

    static float width(List<Seg> segs) {
        float width = 0;
        for (Seg seg : segs) width += width(seg.text);
        return width;
    }

    /** 返回文字宽度，方便接着往后写。 */
    float text(String text, float x, float y, int color) {
        g.drawString(font(), text, x, y, 0xFF000000 | color, true);
        return width(text);
    }

    float text(List<Seg> segs, float x, float y) {
        float at = x;
        for (Seg seg : segs) at += text(seg.text, at, y, seg.color);
        return at - x;
    }

    /** 盖在物品图标上的小字。 */
    void letter(String text, float x, float y) {
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        text(text, x, y, WHITE);
        g.pose().popPose();
    }

    void right(String text, float x, float y, int color) {
        text(text, x - width(text), y, color);
    }

    void big(String text, float x, float y, int color, float scale) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1);
        text(text, 0, 0, color);
        g.pose().popPose();
    }

    /** 带底色的标签，返回宽度。 */
    float chip(String text, float x, float y, int color, boolean solid) {
        float width = Mth.ceil(width(text)) + 6;
        box(x, y - 1, x + width, y + 10, color, solid ? 0.92F : 0.16F);
        if (!solid) frame(x, y - 1, x + width, y + 10, color, 0.55F);
        g.drawString(font(), text, x + 3, y + 0.5F, solid ? 0xFF15171C : 0xFF000000 | color, !solid);
        return width;
    }

    // ---- 小部件 ----

    /** 进度条；超过 100% 的部分画在下沿。 */
    void gauge(float value, float x, float y, float width, int color) {
        fill(x, y + 2, x + width, y + 7, WHITE, 0.12F);
        fill(x, y + 2, x + Math.min(1, value) * width, y + 7, color, 0.95F);
        if (value > 1) fill(x, y + 5, x + Math.min(1, value - 1) * width, y + 7, OVER, 1);
    }

    void pips(int used, int most, float x, float y) {
        for (int i = 0; i < most; i++) {
            fill(x + i * 4, y + 1, x + i * 4 + 3, y + 7, i < used ? USED : WHITE, i < used ? 1 : 0.16F);
        }
    }

    void arrow(float x, float y) {
        fill(x, y + 4, x + 6, y + 5, MUTE, 1);
        fill(x + 4, y + 3, x + 5, y + 6, MUTE, 1);
        fill(x + 3, y + 2, x + 4, y + 7, MUTE, 1);
    }
}
