package com.tonywww.slashblade_sendims.client.bladetooltip;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.shadowsoffire.apotheosis.adventure.client.SocketTooltipRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/** 提示框的绘图。坐标以界面像素为单位，可以带小数；颜色不含透明度。 */
final class Draw {
    static final int TEXT = 0xD5DAE1, MUTE = 0x8A93A1, DIM = 0x7E858F, HEAD = 0xA9C7E8, WHITE = 0xFFFFFF;
    static final int GRAY = 0xAAAAAA, RED = 0xFF5555, NUMBER = 0xFFE27A, GOOD = 0x7FE08A, BAD = 0xFF8080;
    private static final int INK = 0x15171C;

    /** 带底色的标签。 */
    record Chip(Component text, int color, boolean solid) {
        float width() {
            return Mth.ceil(Draw.width(text)) + 6;
        }
    }

    final GuiGraphics g;

    Draw(GuiGraphics g) {
        this.g = g;
    }

    // ---- 图形 ----

    private void point(float x, float y, int color, float alpha) {
        VertexConsumer out = g.bufferSource().getBuffer(RenderType.gui());
        out.vertex(g.pose().last().pose(), x, y, 0).color(Math.round(alpha * 255) << 24 | color).endVertex();
    }

    /** 从左到右改变透明度。 */
    void fade(float x0, float y0, float x1, float y1, int color, float left, float right) {
        point(x0, y0, color, left);
        point(x0, y1, color, left);
        point(x1, y1, color, right);
        point(x1, y0, color, right);
    }

    void fill(float x0, float y0, float x1, float y1, int color, float alpha) {
        fade(x0, y0, x1, y1, color, alpha, alpha);
    }

    /** 四角各缺 1 像素的矩形，outline 为真时只画 1 像素边框。 */
    private void box(float x0, float y0, float x1, float y1, int color, float alpha, boolean outline) {
        if (outline) {
            fill(x0 + 1, y0, x1 - 1, y0 + 1, color, alpha);
            fill(x0 + 1, y1 - 1, x1 - 1, y1, color, alpha);
        } else {
            fill(x0 + 1, y0, x1 - 1, y1, color, alpha);
        }
        fill(x0, y0 + 1, x0 + 1, y1 - 1, color, alpha);
        fill(x1 - 1, y0 + 1, x1, y1 - 1, color, alpha);
    }

    void bar(float x, float y, float width, float height, float ratio, int color) {
        fill(x, y, x + width, y + height, WHITE, 0.14F);
        if (ratio > 0) fill(x, y, x + Math.max(1, Math.min(1, ratio) * width), y + height, color, 0.95F);
    }

    /** 返回标签宽度，方便接着往后排。 */
    float chip(Chip chip, float x, float y) {
        float width = chip.width();
        box(x, y - 1, x + width, y + 10, chip.color, chip.solid ? 0.92F : 0.16F, false);
        if (!chip.solid) box(x, y - 1, x + width, y + 10, chip.color, 0.55F, true);
        int color = 0xFF000000 | (chip.solid ? INK : chip.color);
        g.drawString(font(), chip.text.getVisualOrderText(), x + 3, y + 0.5F, color, !chip.solid);
        return width;
    }

    void item(ItemStack stack, float x, float y, float size) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(size / 16, size / 16, size / 16);
        g.renderFakeItem(stack, 0, 0);
        g.pose().popPose();
    }

    /** 神话的镶孔，里面可以放一颗宝石。 */
    void socket(ItemStack gem, float x, float y) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(11 / 9F, 11 / 9F, 1);
        g.blit(SocketTooltipRenderer.SOCKET, 0, 0, 0, 0, 0, 9, 9, 9, 9);
        g.pose().popPose();
        if (!gem.isEmpty()) item(gem, x + 1.5F, y + 1.5F, 8);
    }

    // ---- 文字 ----

    static Font font() {
        return Minecraft.getInstance().font;
    }

    static float width(FormattedText text) {
        return font().getSplitter().stringWidth(text);
    }

    /** 放不下时截掉末尾。 */
    static Component trim(Component text, float width) {
        if (width(text) <= width) return text;
        return Component.literal(font().plainSubstrByWidth(text.getString(), (int) width - font().width("…")) + "…");
    }

    /** 文字自带的颜色优先；返回文字宽度。 */
    float text(Component text, float x, float y, int color) {
        g.drawString(font(), text.getVisualOrderText(), x, y, 0xFF000000 | color, true);
        return width(text);
    }
}
