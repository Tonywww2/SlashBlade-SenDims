package com.tonywww.slashblade_sendims.client.astralgem;

import com.tonywww.deeprealm4th.astral.score.AstralScoreEngine;
import com.tonywww.deeprealm4th.menu.AstralMenu;
import com.tonywww.slashblade_sendims.astralgem.GemCalc;
import com.tonywww.slashblade_sendims.astralgem.GemRule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 打开着的星界容器：客户端自己结算一遍，供实时卡片和高亮使用。格子变化时或每 5 刻重算一次。 */
final class GemLive {
    private static List<ItemStack> contents = List.of();
    private static Map<Integer, GemCalc> cells = Map.of();
    private static long time;

    private GemLive() {}

    /** 鼠标所指填充物的结算过程；不在容器格子上，或它没有生效时为 null。 */
    static GemCalc hovered() {
        Minecraft game = Minecraft.getInstance();
        if (!(game.screen instanceof AbstractContainerScreen<?> screen) || game.level == null) return null;
        Slot slot = screen.getSlotUnderMouse();
        if (!(screen.getMenu() instanceof AstralMenu menu) || slot == null || !slot.hasItem()) return null;
        int size = menu.layout().size();
        if (slot.index >= size) return null;
        List<Slot> slots = ((AbstractContainerMenu) menu).slots.subList(0, size);
        List<ItemStack> now = slots.stream().map(Slot::getItem).toList();
        long tick = game.level.getGameTime();
        // ItemStack 没有重写 equals，这里比较的是同一个对象；同步或点击都会换成新对象。
        if (!now.equals(contents) || tick < time || tick >= time + 5) {
            GemCalc.CLIENT.clear();
            AstralScoreEngine.calculate(game.player, menu.owner(), menu.layout(), now);
            cells = Map.copyOf(GemCalc.CLIENT);
            contents = now;
            time = tick;
        }
        return cells.get(slot.index);
    }

    /** 能读取的格子铺底色，画在物品下面。 */
    static void tint(GuiGraphics g, AbstractContainerScreen<?> screen) {
        GemCalc calc = hovered();
        if (calc == null || calc.rule.ports.isEmpty()) return;
        GemDraw draw = new GemDraw(g, RenderType.gui());
        for (int cell : calc.board.reach(calc.rule.reach, calc.cell)) {
            Slot slot = screen.getMenu().slots.get(cell);
            float x = screen.getGuiLeft() + slot.x, y = screen.getGuiTop() + slot.y;
            draw.fill(x, y, x + 16, y + 16, GemDraw.color(calc.rule.role), 0.16F);
        }
        g.flush();
    }

    /** 能读取的格子描淡边，实际读取的格子描亮边，画在物品上面。 */
    static void outline(GuiGraphics g, AbstractContainerScreen<?> screen) {
        GemCalc calc = hovered();
        if (calc == null) return;
        GemDraw draw = new GemDraw(g, RenderType.guiOverlay());
        Set<Integer> used = new HashSet<>();
        for (GemCalc.Use use : calc.uses) used.add(use.cell());
        int color = GemDraw.color(calc.rule.role);
        if (calc.rule.role != GemRule.Role.PRODUCER) {
            for (int cell : calc.board.reach(calc.rule.reach, calc.cell)) {
                if (!used.contains(cell)) outline(draw, screen, cell, color, 0.45F);
            }
        }
        for (int cell : used) outline(draw, screen, cell, color, 1);
        outline(draw, screen, calc.cell, GemDraw.WHITE, 1);
        g.flush();
    }

    private static void outline(GemDraw draw, AbstractContainerScreen<?> screen, int cell, int color, float alpha) {
        Slot slot = screen.getMenu().slots.get(cell);
        draw.outline(slot.x, slot.y, color, alpha);
    }
}
