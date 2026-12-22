package com.tonywww.slashblade_sendims.compat.jei;

import com.tonywww.slashblade_sendims.api.MaterialTraitPages;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

final class MaterialTraitCategory extends AbstractRecipeCategory<MaterialTraitCategory.Page> {
    static final String DLC = "sdbf_dlc3_tetra";
    static final RecipeType<Page> TYPE = RecipeType.create(DLC, "material_traits", Page.class);
    private static final int WIDTH = 176, HEIGHT = 136, PAD = 4, TEXT = WIDTH - 2 * PAD;
    private static final int TEAL = 0x006457, INK = 0x292E31, MUTED = 0x48474B;
    private static final Component HINT = Component.translatable("jei.sdbf_dlc3_tetra.material.hover");

    MaterialTraitCategory(IGuiHelper helper) {
        super(TYPE, Component.translatable("jei.sdbf_dlc3_tetra.material.title"),
                helper.createDrawableItemLike(Items.DIAMOND), WIDTH, HEIGHT);
    }

    record Page(ItemStack item, List<Line> lines) {}
    record Line(int x, int y, int width, int color, FormattedCharSequence text, boolean divider) {
        Style hit(Font font, double mx, double my) {
            if (my < y || my >= y + font.lineHeight || mx < x || mx >= x + width) return null;
            return font.getSplitter().componentStyleAtWidth(text, (int) (mx - x));
        }
    }

    private static void addLines(List<Line> lines, Font font, Component text, int offset, int color, boolean first) {
        int dy = font.lineHeight + 1;
        for (FormattedCharSequence part : font.split(text, TEXT)) {
            lines.add(new Line(PAD, offset, font.width(part), color, part, first));
            offset += dy;
            first = false;
        }
    }

    // 依据实际字宽分页。绘制与鼠标命中使用完全相同的字形行，包括换行后的部分。
    static List<Page> layout(Font font, MaterialTraitPages.Material material) {
        List<Page> pages = new ArrayList<>();
        List<Line> lines = new ArrayList<>();
        int step = font.lineHeight + 1, y = 25;
        for (var row : material.rows()) {
            var detail = Component.empty();
            for (Component line : row.details()) {
                if (!detail.getSiblings().isEmpty()) detail.append("\n");
                detail.append(line);
            }
            var hover = new HoverEvent(HoverEvent.Action.SHOW_TEXT, detail);
            Component name = row.name().copy().withStyle(s -> s.withHoverEvent(hover).withUnderlined(true));
            Component summary = row.summary().copy().withStyle(s -> s.withHoverEvent(hover));
            List<Line> group = new ArrayList<>();
            addLines(group, font, name, 0, TEAL, true);
            int offset = group.size() * step;
            int slotWidth = font.width(row.slots());
            if (group.size() == 1 && group.get(0).width() + 5 + slotWidth <= TEXT) {
                group.add(new Line(WIDTH - PAD - slotWidth, 0, slotWidth, MUTED, row.slots().getVisualOrderText(), false));
            } else {
                addLines(group, font, row.slots(), offset, MUTED, false);
                offset = group.size() * step;
            }
            addLines(group, font, summary, offset, INK, false);
            int height = group.get(group.size() - 1).y() + step;
            if (!lines.isEmpty() && y + height > HEIGHT - step - 3) {
                pages.add(new Page(material.input(), List.copyOf(lines)));
                lines.clear();
                y = 25;
            }
            for (Line line : group) {
                lines.add(new Line(line.x(), line.y() + y, line.width(), line.color(), line.text(), line.divider()));
            }
            y += height + 5;
        }
        if (!lines.isEmpty()) pages.add(new Page(material.input(), List.copyOf(lines)));
        return pages;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, Page page, IFocusGroup focuses) {
        builder.addInputSlot(PAD, 4).addItemStack(page.item());
    }

    @Override
    public void draw(Page page, IRecipeSlotsView slots, GuiGraphics graphics, double mx, double my) {
        Font font = Minecraft.getInstance().font;
        graphics.drawString(font, font.substrByWidth(page.item().getHoverName(), WIDTH - 29)
                .getString(), 25, 8, INK, false);
        for (Line line : page.lines()) {
            if (line.divider()) graphics.fill(PAD, line.y() - 3, WIDTH - PAD, line.y() - 2, 0x46536662);
            Style hover = line.hit(font, mx, my);
            if (hover != null && hover.getHoverEvent() != null) {
                graphics.fill(line.x() - 1, line.y() - 1, line.x() + line.width() + 1, line.y() + font.lineHeight, 0x70D6FFF4);
            }
            graphics.drawString(font, line.text(), line.x(), line.y(), line.color(), false);
        }
        graphics.drawString(font, HINT, (WIDTH - font.width(HINT)) / 2, HEIGHT - font.lineHeight - 2, MUTED, false);
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, Page page, IRecipeSlotsView slots, double mx, double my) {
        Font font = Minecraft.getInstance().font;
        for (Line line : page.lines()) {
            Style style = line.hit(font, mx, my);
            if (style == null || style.getHoverEvent() == null) continue;
            Component text = style.getHoverEvent().getValue(HoverEvent.Action.SHOW_TEXT);
            if (text != null) {
                // 让 JEI 处理弹窗边界和层级。这里只约束长行，不在物品槽上额外渲染。
                int width = Math.min(218, Minecraft.getInstance().getWindow().getGuiScaledWidth() - 36);
                tooltip.addAll(font.getSplitter().splitLines(text, Math.max(80, width), Style.EMPTY));
            }
            return;
        }
    }
}
