package com.tonywww.slashblade_sendims.client.guide;

import com.google.gson.JsonElement;
import com.tonywww.slashblade_sendims.SenDims;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.RecipeBookMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.IntPredicate;
import java.util.function.Predicate;

/**
 * 把步骤里的锚点换算成当前帧的 GUI 坐标，得到的是内容本身的范围（不含留白）。字符串只在读入教程时解析一次。
 * <ul>
 * <li>slot:N —— 容器第 N 格；slots:1-4、slots:0,2,5-7 —— 几格合起来的范围；
 * slots:container、slots:player —— 容器自己的全部格子、玩家的背包和快捷栏</li>
 * <li>item:&lt;物品或 #标签&gt;[|…] —— 界面里第一个放着这种物品的格子，写在前面的物品优先</li>
 * <li>craft:grid、craft:result —— 工作台或背包的合成栏、合成结果</li>
 * <li>curio:&lt;栏位&gt; —— 饰品界面里的栏位</li>
 * <li>widget:&lt;翻译键或类名&gt;[@dx,dy,w,h] —— 按钮等原版控件；带 @ 时改圈相对控件左上角的一块</li>
 * <li>panel:x,y,w,h —— 相对容器面板左上角的任意矩形</li>
 * <li>centered:W,H,x,y,w,h —— 居中的 W×H 界面里的矩形，用于不是容器的界面</li>
 * <li>screen:x,y,w,h —— 屏幕上的任意矩形；x、y 为负数时从右边、下边算起</li>
 * <li>hud:hotbar/N、hud:crosshair</li>
 * <li>block:&lt;方块或 #标签&gt;[|…][@半径] —— 附近的方块投影到屏幕（见 GuideWorldAnchor），只在没开界面时</li>
 * <li>tetra:…、jei:…、quest:… —— 见 TetraGuideAdapter、JeiGuideAdapter、QuestGuideAdapter</li>
 * </ul>
 */
final class GuideAnchors {
    private GuideAnchors() {
    }

    /** text 是 JSON 里的原文。 */
    record Anchor(String text, Finder finder) {}

    /** screen 为 null 表示 HUD 阶段。找不到返回 false。 */
    @FunctionalInterface
    interface Finder {
        boolean find(Screen screen, GuideRect out);
    }

    private static final Finder NONE = (screen, out) -> false;

    // ---------------------------------------------------------------- 读入

    /** 一个字符串，或者数组：每一项一个框，某一项再写成数组就是几个候选。 */
    static Anchor[][] parse(JsonElement e) {
        if (e == null || e.isJsonNull() || e.isJsonPrimitive() && e.getAsString().isEmpty()) return new Anchor[0][];
        List<Anchor[]> frames = new ArrayList<>();
        if (e.isJsonArray()) e.getAsJsonArray().forEach(item -> frames.add(options(item)));
        else frames.add(options(e));
        return frames.toArray(Anchor[][]::new);
    }

    private static Anchor[] options(JsonElement e) {
        return Arrays.stream(strings(e)).map(text -> new Anchor(text, compile(text))).toArray(Anchor[]::new);
    }

    static String[] strings(JsonElement e) {
        if (e == null || e.isJsonNull()) return new String[0];
        if (!e.isJsonArray()) return new String[]{e.getAsString()};
        List<String> list = new ArrayList<>();
        e.getAsJsonArray().forEach(item -> list.add(item.getAsString()));
        return list.toArray(String[]::new);
    }

    private static Finder compile(String text) {
        int colon = text.indexOf(':');
        String kind = text.substring(0, Math.max(0, colon)), arg = text.substring(colon + 1);
        Finder finder = switch (kind) {
            case "block" -> (screen, out) -> screen == null && GuideWorldAnchor.resolve(out);
            case "hud" -> hud(arg);
            case "screen" -> screen(numbers(arg, 4));
            case "centered" -> centered(numbers(arg, 6));
            case "panel" -> panel(numbers(arg, 4));
            case "slot", "slots" -> slots(arg);
            case "item" -> item(arg);
            case "craft" -> craft(arg.equals("result"));
            case "curio" -> slot(slot -> arg.equals(curio(slot)));
            case "widget" -> widget(arg);
            case "jei" -> ModList.get().isLoaded("jei") ? (screen, out) -> screen != null && JeiGuideAdapter.resolve(screen, text, out) : NONE;
            case "tetra" -> ModList.get().isLoaded("tetra") ? (screen, out) -> screen != null && TetraGuideAdapter.resolve(screen, arg, out) : NONE;
            case "quest" -> ModList.get().isLoaded("ftbquests") ? (screen, out) -> screen != null && QuestGuideAdapter.resolve(screen, arg, out) : NONE;
            default -> null;
        };
        if (finder != null) return finder;
        SenDims.LOGGER.warn("[sdbf guide] bad anchor {}", text);
        return NONE;
    }

    // ---------------------------------------------------------------- 求值

    /** 步骤限定了界面时，在别的界面里一个框也不画。世界和 HUD 锚点不受影响。 */
    static boolean allowed(Screen screen, GuideDefinition.Step step) {
        if (screen == null || step.screens.length == 0) return true;
        for (String s : step.screens) if (GuideConditions.custom(s) || GuideConditions.screenMatches(screen, s)) return true;
        return false;
    }

    /** 几个候选里用第一个能找到的。 */
    static boolean resolve(Screen screen, Anchor[] options, GuideRect out) {
        for (Anchor a : options) if (a.finder.find(screen, out)) return true;
        return false;
    }

    // ---------------------------------------------------------------- 各种锚点

    private static Finder hud(String arg) {
        if (arg.equals("crosshair")) return (screen, out) -> {
            if (screen != null) return false;
            var win = Minecraft.getInstance().getWindow();
            out.set(win.getGuiScaledWidth() / 2f - 7, win.getGuiScaledHeight() / 2f - 7, 15, 15);
            return true;
        };
        int i = arg.startsWith("hotbar/") ? parse(arg.substring(7)) : -1;
        if (i < 0 || i > 8) return null;
        return (screen, out) -> {
            if (screen != null) return false;
            var win = Minecraft.getInstance().getWindow();
            out.set(win.getGuiScaledWidth() / 2f - 88 + i * 20, win.getGuiScaledHeight() - 19, 16, 16);
            return true;
        };
    }

    private static Finder screen(float[] v) {
        return v == null ? null : (screen, out) -> {
            var win = Minecraft.getInstance().getWindow();
            out.set(v[0] < 0 ? win.getGuiScaledWidth() + v[0] - v[2] : v[0],
                    v[1] < 0 ? win.getGuiScaledHeight() + v[1] - v[3] : v[1], v[2], v[3]);
            return true;
        };
    }

    private static Finder centered(float[] v) {
        return v == null ? null : (screen, out) -> {
            if (screen == null) return false;
            out.set((screen.width - (int) v[0]) / 2 + v[2], (screen.height - (int) v[1]) / 2 + v[3], v[4], v[5]);
            return true;
        };
    }

    private static Finder panel(float[] v) {
        return v == null ? null : (screen, out) -> screen instanceof AbstractContainerScreen<?> acs && place(acs, v[0], v[1], v[2], v[3], out);
    }

    private static Finder slots(String arg) {
        if (arg.equals("container") || arg.equals("player")) {
            boolean own = arg.equals("player");
            return (screen, out) -> {
                var player = Minecraft.getInstance().player;
                return player != null && union(screen, null, slot -> own
                        ? slot.container == player.getInventory() && slot.getContainerSlot() < 36
                        : slot.container != player.getInventory(), out);
            };
        }
        List<int[]> ranges = new ArrayList<>();
        for (String part : arg.split(",")) {
            int dash = part.indexOf('-');
            int lo = parse(dash < 0 ? part : part.substring(0, dash)), hi = dash < 0 ? lo : parse(part.substring(dash + 1));
            if (lo < 0 || hi < lo) return null;
            ranges.add(new int[]{lo, hi});
        }
        IntPredicate index = i -> {
            for (int[] r : ranges) if (i >= r[0] && i <= r[1]) return true;
            return false;
        };
        return (screen, out) -> union(screen, index, null, out);
    }

    /** 符合条件的格子合起来的外接矩形。 */
    private static boolean union(Screen screen, IntPredicate index, Predicate<Slot> test, GuideRect out) {
        if (!(screen instanceof AbstractContainerScreen<?> acs)) return false;
        List<Slot> slots = acs.getMenu().slots;
        int x0 = Integer.MAX_VALUE, y0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, y1 = Integer.MIN_VALUE;
        for (int i = 0; i < slots.size(); i++) {
            Slot slot = slots.get(i);
            if (!visible(slot) || index != null && !index.test(i) || test != null && !test.test(slot)) continue;
            x0 = Math.min(x0, slot.x);
            y0 = Math.min(y0, slot.y);
            x1 = Math.max(x1, slot.x + 16);
            y1 = Math.max(y1, slot.y + 16);
        }
        return x1 > x0 && place(acs, x0, y0, x1 - x0, y1 - y0, out);
    }

    private static Finder item(String arg) {
        List<Finder> items = Arrays.stream(arg.split("\\|")).map(GuideConditions::item)
                .map(item -> slot(slot -> item.test(slot.getItem()))).toList();
        return (screen, out) -> {
            for (Finder item : items) if (item.find(screen, out)) return true;
            return false;
        };
    }

    /** 第一个符合条件的格子。 */
    private static Finder slot(Predicate<Slot> test) {
        return (screen, out) -> {
            if (!(screen instanceof AbstractContainerScreen<?> acs)) return false;
            for (Slot slot : acs.getMenu().slots)
                if (visible(slot) && test.test(slot)) return place(acs, slot.x, slot.y, 16, 16, out);
            return false;
        };
    }

    private static Finder craft(boolean result) {
        return (screen, out) -> {
            if (!(screen instanceof AbstractContainerScreen<?> acs)
                    || !(acs.getMenu() instanceof CraftingMenu || acs.getMenu() instanceof InventoryMenu)) return false;
            var menu = (RecipeBookMenu<?>) acs.getMenu();
            int last = menu.getGridWidth() * menu.getGridHeight();
            return union(screen, result ? i -> i == menu.getResultSlotIndex() : i -> i >= 1 && i <= last, null, out);
        };
    }

    private static Finder widget(String arg) {
        int at = arg.indexOf('@');
        String name = at < 0 ? arg : arg.substring(0, at);
        float[] v = at < 0 ? null : numbers(arg.substring(at + 1), 4);
        if (at >= 0 && v == null) return null;
        return (screen, out) -> {
            if (screen == null) return false;
            for (var child : screen.children()) {
                if (!(child instanceof AbstractWidget w) || !w.visible || w.getWidth() <= 0 || !named(w, name)) continue;
                if (v == null) out.set(w.getX(), w.getY(), w.getWidth(), w.getHeight());
                else out.set(w.getX() + v[0], w.getY() + v[1], v[2], v[3]);
                return true;
            }
            return false;
        };
    }

    private static boolean named(AbstractWidget w, String name) {
        if (w.getMessage().getContents() instanceof TranslatableContents text && text.getKey().equals(name)) return true;
        for (Class<?> c = w.getClass(); c != AbstractWidget.class; c = c.getSuperclass())
            if (c.getSimpleName().equals(name)) return true;
        return false;
    }

    // ---------------------------------------------------------------- 工具

    /** 有的界面把滚出视野的格子挪到很远的地方。 */
    private static boolean visible(Slot slot) {
        return slot.isActive() && slot.x > -500 && slot.y > -500;
    }

    /** 面板坐标换成屏幕坐标。 */
    private static boolean place(AbstractContainerScreen<?> acs, float x, float y, float w, float h, GuideRect out) {
        float s = scale(acs);
        out.set((acs.getGuiLeft() + x) * s, (acs.getGuiTop() + y) * s, w * s, h * s);
        return true;
    }

    private static Class<?> scaledClass, curioClass;
    private static Field scaleField;
    private static Method curioId;

    /** 星界容器放不下时会把整个界面缩小（layoutScale），面板坐标也跟着缩小；其他界面是 1。 */
    static float scale(AbstractContainerScreen<?> screen) {
        if (screen.getClass() != scaledClass) {
            scaledClass = screen.getClass();
            scaleField = null;
            try {
                Field f = scaledClass.getDeclaredField("layoutScale");
                if (f.getType() == float.class) {
                    f.setAccessible(true);
                    scaleField = f;
                }
            } catch (ReflectiveOperationException | RuntimeException ignored) {
            }
        }
        try {
            return scaleField == null ? 1f : scaleField.getFloat(screen);
        } catch (IllegalAccessException e) {
            return 1f;
        }
    }

    /** 饰品格子的栏位名；不是饰品格子返回 null。 */
    private static String curio(Slot slot) {
        Class<?> type = slot.getClass();
        if (type != curioClass) {
            if (!type.getSimpleName().equals("CurioSlot")) return null;
            curioClass = type;
            try {
                curioId = type.getMethod("getIdentifier");
            } catch (NoSuchMethodException e) {
                curioId = null;
            }
        }
        try {
            return curioId == null ? null : (String) curioId.invoke(slot);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    /** 逗号分隔的 n 个数，最后两个是宽高，必须为正。 */
    private static float[] numbers(String s, int n) {
        String[] parts = s.split(",");
        if (parts.length != n) return null;
        float[] v = new float[n];
        try {
            for (int i = 0; i < n; i++) v[i] = Float.parseFloat(parts[i].trim());
        } catch (NumberFormatException e) {
            return null;
        }
        return v[n - 2] > 0 && v[n - 1] > 0 ? v : null;
    }

    private static int parse(String s) {
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
