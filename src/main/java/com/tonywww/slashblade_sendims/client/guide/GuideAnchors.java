package com.tonywww.slashblade_sendims.client.guide;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraftforge.fml.ModList;

import java.util.List;

/**
 * 把步骤里的锚点字符串换算成当前帧的 GUI 坐标，得到的是内容本身的范围（不含留白）。
 * <ul>
 * <li>slot:N —— 容器第 N 格</li>
 * <li>panel:x,y,w,h —— 相对容器面板左上角的任意矩形，用来圈出界面里任意大小的一块</li>
 * <li>screen:x,y,w,h —— 屏幕上的任意矩形；x、y 为负数时从右边、下边算起</li>
 * <li>hud:hotbar/N、hud:crosshair</li>
 * <li>block:&lt;方块或 #标签&gt;[|…][@半径] —— 附近的方块投影到屏幕（见 GuideWorldAnchor），只在没开界面时</li>
 * <li>tetra:… —— 见 TetraGuideAdapter</li>
 * </ul>
 */
final class GuideAnchors {
    private GuideAnchors() {
    }

    private static Boolean tetra;

    /** screen 为 null 表示 HUD 阶段。找不到锚点返回 false。 */
    static boolean resolve(Screen screen, String anchor, GuideRect out) {
        if (anchor == null || anchor.isEmpty()) return false;
        if (anchor.startsWith("block:")) {
            return screen == null && GuideWorldAnchor.resolve(out);
        }
        if (anchor.startsWith("hud:")) {
            if (screen != null) return false;
            var win = Minecraft.getInstance().getWindow();
            int sw = win.getGuiScaledWidth(), sh = win.getGuiScaledHeight();
            if (anchor.equals("hud:crosshair")) {
                out.set(sw / 2f - 7, sh / 2f - 7, 15, 15);
                return true;
            }
            if (anchor.startsWith("hud:hotbar/")) {
                int i = parse(anchor.substring(11));
                if (i < 0 || i > 8) return false;
                out.set(sw / 2f - 88 + i * 20, sh - 19, 16, 16);
                return true;
            }
            return false;
        }
        if (anchor.startsWith("screen:")) {
            float[] v = numbers(anchor.substring(7));
            if (v == null) return false;
            var win = Minecraft.getInstance().getWindow();
            float x = v[0] < 0 ? win.getGuiScaledWidth() + v[0] - v[2] : v[0];
            float y = v[1] < 0 ? win.getGuiScaledHeight() + v[1] - v[3] : v[1];
            out.set(x, y, v[2], v[3]);
            return true;
        }
        if (screen == null) return false;
        if (anchor.startsWith("jei:")) {
            return ModList.get().isLoaded("jei") && JeiGuideAdapter.resolve(screen, anchor, out);
        }
        if (anchor.startsWith("panel:")) {
            if (!(screen instanceof AbstractContainerScreen<?> acs)) return false;
            float[] v = numbers(anchor.substring(6));
            if (v == null) return false;
            out.set(acs.getGuiLeft() + v[0], acs.getGuiTop() + v[1], v[2], v[3]);
            return true;
        }
        if (anchor.startsWith("slot:")) {
            if (!(screen instanceof AbstractContainerScreen<?> acs)) return false;
            int i = parse(anchor.substring(5));
            List<Slot> slots = acs.getMenu().slots;
            if (i < 0 || i >= slots.size() || !slots.get(i).isActive()) return false;
            Slot slot = slots.get(i);
            out.set(acs.getGuiLeft() + slot.x, acs.getGuiTop() + slot.y, 16, 16);
            return true;
        }
        if (anchor.startsWith("tetra:")) {
            if (tetra == null) tetra = ModList.get().isLoaded("tetra");
            return tetra && TetraGuideAdapter.resolve(screen, anchor.substring(6), out);
        }
        return false;
    }

    /** "x,y,w,h"，宽高必须为正。 */
    private static float[] numbers(String s) {
        String[] parts = s.split(",");
        if (parts.length != 4) return null;
        float[] v = new float[4];
        try {
            for (int i = 0; i < 4; i++) v[i] = Float.parseFloat(parts[i].trim());
        } catch (NumberFormatException e) {
            return null;
        }
        return v[2] > 0 && v[3] > 0 ? v : null;
    }

    private static int parse(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
