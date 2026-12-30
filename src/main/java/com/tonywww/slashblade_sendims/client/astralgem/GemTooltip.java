package com.tonywww.slashblade_sendims.client.astralgem;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.tooltip.TooltipComponent;

import java.util.List;

/** 插在物品名下面的一整块内容。 */
final class GemTooltip implements TooltipComponent, ClientTooltipComponent {
    private final List<GemRow> rows;
    private final int width, height;

    GemTooltip(List<GemRow> rows) {
        this.rows = rows;
        float width = 0, height = 0;
        for (GemRow row : rows) {
            width = Math.max(width, row.width());
            height += row.height();
        }
        this.width = Mth.ceil(width);
        this.height = Mth.ceil(height);
    }

    @Override
    public int getWidth(Font font) {
        return width;
    }

    @Override
    public int getHeight() {
        return height;
    }

    @Override
    public void renderImage(Font font, int x, int y, GuiGraphics g) {
        GemDraw draw = new GemDraw(g, RenderType.gui());
        float top = y;
        for (GemRow row : rows) {
            row.painter().draw(draw, x, top, width);
            top += row.height();
        }
        g.flush();
    }
}
