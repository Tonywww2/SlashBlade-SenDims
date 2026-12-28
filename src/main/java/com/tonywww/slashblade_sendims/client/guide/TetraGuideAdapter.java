package com.tonywww.slashblade_sendims.client.guide;

import com.google.gson.JsonObject;
import net.minecraft.Util;
import com.tonywww.slashblade_sendims.SenDims;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import se.mickelus.mutil.gui.GuiAttachment;
import se.mickelus.mutil.gui.GuiElement;
import se.mickelus.mutil.gui.GuiString;
import se.mickelus.tetra.blocks.workbench.gui.CraftButtonGui;
import se.mickelus.tetra.blocks.workbench.gui.GuiModule;
import se.mickelus.tetra.blocks.workbench.gui.GuiSchematicList;
import se.mickelus.tetra.blocks.workbench.gui.GuiSlotDetail;
import se.mickelus.tetra.blocks.workbench.gui.WorkbenchScreen;
import se.mickelus.tetra.items.modular.IModularItem;
import se.mickelus.tetra.items.modular.impl.holo.gui.HoloGui;
import se.mickelus.tetra.items.modular.impl.holo.gui.craft.HoloBreadcrumbsGui;
import se.mickelus.tetra.module.ItemModule;
import se.mickelus.tetra.module.schematic.UpgradeSchematic;

import java.lang.reflect.Field;
import java.util.List;

/**
 * Tetra 加工台和全息球的锚点、条件。只在装了 Tetra 时才会加载这个类。
 * 界面元素用 mutil 的布局规则算绝对坐标，每帧只遍历需要的那棵子树。
 * <ul>
 * <li>加工台：item、material/N、module/&lt;部件&gt;、schematic/&lt;图纸&gt;、craft</li>
 * <li>加工台和全息球都能用：type/&lt;元素类名&gt;、label/&lt;翻译键&gt;（带这段文字的按钮或列表项）</li>
 * <li>全息球：holo/&lt;物品 id&gt; —— 物品图标</li>
 * </ul>
 */
final class TetraGuideAdapter {
    private TetraGuideAdapter() {
    }

    private static CraftAttempt attempt;
    private static final Field SELECTED_SLOT = field(WorkbenchScreen.class, "selectedSlot");
    private static final Field CURRENT_SCHEMATIC = field(WorkbenchScreen.class, "currentSchematic");
    private static final Field DEFAULT_GUI = field(WorkbenchScreen.class, "defaultGui");
    private static final Field MODULE_LIST = field(WorkbenchScreen.class, "moduleList");
    private static final Field SLOT_DETAIL = field(WorkbenchScreen.class, "slotDetail");
    private static final Field SLOT_KEY = field(GuiModule.class, "slotKey");
    private static final Field SCHEMATIC_LIST = field(GuiSlotDetail.class, "schematicList");
    private static final Field LIST_GROUP = field(GuiSchematicList.class, "listGroup");
    private static final Field LIST_SCHEMATICS = field(GuiSchematicList.class, "schematics");
    private static final Field LIST_PAGE = field(GuiSchematicList.class, "page");
    private static final Field HOLO_GUI = field(HoloGui.class, "defaultGui");
    private static final Field TEXT = field(GuiString.class, "string");
    private static final int SCHEMATIC_PAGE = 8;
    /** 中心格的菱形底图：48×48 贴图在 (136, 42)，菱形中心像素在贴图 (24, 23)、外沿半径 18，所以可见部分是 (142, 47) 起 37×37。 */
    private static final int ITEM_X = 142, ITEM_Y = 47, ITEM_SIZE = 37;

    private static Field field(Class<?> owner, String name) {
        try {
            Field f = owner.getDeclaredField(name);
            f.setAccessible(true);
            return f;
        } catch (ReflectiveOperationException | RuntimeException e) {
            SenDims.LOGGER.warn("[sdbf guide] tetra field {}.{} not found", owner.getSimpleName(), name);
            return null;
        }
    }

    private static Object get(Field f, Object o) {
        if (f == null || o == null) return null;
        try {
            return f.get(o);
        } catch (IllegalAccessException e) {
            return null;
        }
    }

    static boolean isWorkbench(Screen screen) {
        return screen instanceof WorkbenchScreen;
    }

    // ---------------------------------------------------------------- 锚点

    /** anchor 已去掉 "tetra:" 前缀，写出内容本身的范围（不含留白）。找不到时返回 false。 */
    static boolean resolve(Screen screen, String anchor, GuideRect out) {
        if (anchor.startsWith("type/") || anchor.startsWith("label/") || anchor.startsWith("holo/")) {
            return search(screen, anchor, out);
        }
        if (!(screen instanceof WorkbenchScreen wb)) return false;
        int left = wb.getGuiLeft(), top = wb.getGuiTop();
        if (anchor.equals("item")) {
            out.set(left + ITEM_X, top + ITEM_Y, ITEM_SIZE, ITEM_SIZE);
            return true;
        }
        if (anchor.startsWith("material/")) {
            int index = parseInt(anchor.substring(9));
            List<Slot> slots = wb.getMenu().slots;
            UpgradeSchematic schematic = wb.getMenu().getTileEntity().getCurrentSchematic();
            if (index < 0 || schematic == null || index >= schematic.getNumMaterialSlots()
                    || index + 1 >= slots.size()) return false;
            Slot slot = slots.get(index + 1);
            if (!slot.isActive()) return false;
            out.set(left + slot.x, top + slot.y, 16, 16);
            return true;
        }
        GuiElement root = (GuiElement) get(DEFAULT_GUI, wb);
        if (root == null || !root.isVisible()) return false;
        int rx = left + root.getX(), ry = top + root.getY();
        if (anchor.startsWith("module/")) {
            String slotKey = anchor.substring(7);
            GuiElement list = (GuiElement) get(MODULE_LIST, wb);
            if (list == null || !list.isVisible()) return false;
            return find(list, childX(root, list, rx), childY(root, list, ry), e -> e instanceof GuiModule && slotKey.equals(get(SLOT_KEY, e)), out);
        }
        GuiElement detail = (GuiElement) get(SLOT_DETAIL, wb);
        if (detail == null || !detail.isVisible()) return false;
        int dx = childX(root, detail, rx), dy = childY(root, detail, ry);
        if (anchor.equals("craft")) {
            return find(detail, dx, dy, e -> e instanceof CraftButtonGui, out);
        }
        if (anchor.startsWith("schematic/")) {
            String key = anchor.substring(10);
            GuiElement list = (GuiElement) get(SCHEMATIC_LIST, detail);
            GuiElement group = (GuiElement) get(LIST_GROUP, list);
            UpgradeSchematic[] schematics = (UpgradeSchematic[]) get(LIST_SCHEMATICS, list);
            Object page = get(LIST_PAGE, list);
            if (group == null || schematics == null || !(page instanceof Integer p)) return false;
            int found = -1;
            for (int i = 0; i < schematics.length; i++) {
                if (key.equals(schematics[i].getKey())) {
                    found = i - p * SCHEMATIC_PAGE;
                    break;
                }
            }
            if (found < 0 || found >= group.getNumChildren()) return false;
            GuiElement target = group.getChild(found);
            return locate(detail, dx, dy, target, out);
        }
        return false;
    }

    /** 在加工台或全息球的整棵元素树里按类名、文字或物品找。 */
    private static boolean search(Screen screen, String anchor, GuideRect out) {
        GuiElement root;
        int x, y;
        if (screen instanceof WorkbenchScreen wb) {
            root = (GuiElement) get(DEFAULT_GUI, wb);
            x = wb.getGuiLeft();
            y = wb.getGuiTop();
        } else if (screen instanceof HoloGui) {
            root = (GuiElement) get(HOLO_GUI, screen);
            x = root == null ? 0 : (screen.width - root.getWidth()) / 2;
            y = root == null ? 0 : (screen.height - root.getHeight()) / 2;
        } else return false;
        if (root == null || !root.isVisible()) return false;
        String name = anchor.substring(anchor.indexOf('/') + 1);
        if (anchor.startsWith("type/")) return find(root, x, y, e -> e.getClass().getSimpleName().equals(name), true, out);
        if (anchor.startsWith("label/")) {
            String text = I18n.get(name);
            return find(root, x, y, e -> labelled(e, text), true, out);
        }
        if (!find(root, x, y, e -> holoItem(e) instanceof IModularItem item
                && name.equals(String.valueOf(ForgeRegistries.ITEMS.getKey(item.getItem()))), false, out)) return false;
        // 图标是 64×64 里的一个菱形，只圈看得见的部分
        out.set(out.cx() - ITEM_SIZE / 2f, out.cy() - ITEM_SIZE / 2f, ITEM_SIZE, ITEM_SIZE);
        return true;
    }

    private static Class<?> holoItemClass;
    private static Field holoItem;

    /** 全息球里的物品图标对应的物品，不是图标时返回 null。工程按 Tetra 6.11 编译，实例用 6.9，这个类只有 6.9 有，所以按类名认。 */
    private static Object holoItem(GuiElement e) {
        Class<?> type = e.getClass();
        if (type != holoItemClass) {
            if (!type.getSimpleName().equals("HoloItemGui")) return null;
            holoItemClass = type;
            holoItem = field(type, "item");
        }
        return get(holoItem, e);
    }

    private static boolean labelled(GuiElement e, String text) {
        List<GuiElement> children = e.getChildren();
        for (int i = 0, n = children.size(); i < n; i++) {
            if (children.get(i) instanceof GuiString label && text.equals(get(TEXT, label))) return true;
        }
        return false;
    }

    /** 元素自己的范围，再加上直接子元素超出去的部分：有的分组没有宽高，有的图标比底框大。 */
    private static void cover(GuiElement e, int x, int y, GuideRect out) {
        int x0 = x, y0 = y, x1 = x + e.getWidth(), y1 = y + e.getHeight();
        boolean empty = x1 <= x0 || y1 <= y0;
        List<GuiElement> children = e.getChildren();
        for (int i = 0, n = children.size(); i < n; i++) {
            GuiElement c = children.get(i);
            if (!c.isVisible() || c.getOpacity() <= 0.05f || c.getWidth() <= 0 || c.getHeight() <= 0) continue;
            int cx = childX(e, c, x), cy = childY(e, c, y);
            x0 = empty ? cx : Math.min(x0, cx);
            y0 = empty ? cy : Math.min(y0, cy);
            x1 = empty ? cx + c.getWidth() : Math.max(x1, cx + c.getWidth());
            y1 = empty ? cy + c.getHeight() : Math.max(y1, cy + c.getHeight());
            empty = false;
        }
        out.set(x0, y0, x1 - x0, y1 - y0);
    }

    private static boolean find(GuiElement e, int ex, int ey, java.util.function.Predicate<GuiElement> match, GuideRect out) {
        return find(e, ex, ey, match, false, out);
    }

    /** 深度优先找第一个可见且满足条件的元素，写出它的绝对范围。全息球顶部的路径文字和列表项同名，不算。 */
    private static boolean find(GuiElement e, int ex, int ey, java.util.function.Predicate<GuiElement> match, boolean whole, GuideRect out) {
        List<GuiElement> children = e.getChildren();
        for (int i = 0, n = children.size(); i < n; i++) {
            GuiElement c = children.get(i);
            if (!c.isVisible() || c.getOpacity() <= 0.05f || c instanceof HoloBreadcrumbsGui) continue;
            int cx = childX(e, c, ex), cy = childY(e, c, ey);
            if (match.test(c)) {
                if (whole) cover(c, cx, cy, out);
                else out.set(cx, cy, c.getWidth(), c.getHeight());
                return true;
            }
            if (find(c, cx, cy, match, whole, out)) return true;
        }
        return false;
    }

    private static boolean locate(GuiElement e, int ex, int ey, GuiElement target, GuideRect out) {
        return find(e, ex, ey, c -> c == target, out);
    }

    /** mutil 的布局：子元素位置 = 父位置 + 父上的锚点偏移 − 子上的挂点偏移 + 子 x。 */
    private static int childX(GuiElement parent, GuiElement child, int parentX) {
        return parentX + offX(parent.getWidth(), child.getAttachmentAnchor()) - offX(child.getWidth(), child.getAttachmentPoint()) + child.getX();
    }

    private static int childY(GuiElement parent, GuiElement child, int parentY) {
        return parentY + offY(parent.getHeight(), child.getAttachmentAnchor()) - offY(child.getHeight(), child.getAttachmentPoint()) + child.getY();
    }

    private static int offX(int width, GuiAttachment a) {
        return switch (a) {
            case topCenter, middleCenter, bottomCenter -> width / 2;
            case topRight, middleRight, bottomRight -> width;
            default -> 0;
        };
    }

    private static int offY(int height, GuiAttachment a) {
        return switch (a) {
            case middleLeft, middleCenter, middleRight -> height / 2;
            case bottomLeft, bottomCenter, bottomRight -> height;
            default -> 0;
        };
    }

    private static int parseInt(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private record CraftAttempt(int version, Screen screen, ItemStack target, ItemStack[] materials, long started) {}
    private static int craftedVersion = -1;

    static void cancelCraftAttempt() {
        attempt = null;
        craftedVersion = -1;
    }

    // Tetra can finish on the client before the next tick. Check before another click takes the result.
    static void beforeInput() {
        if (attempt != null) crafted();
        attempt = null;
    }

    static void craftClicked(Screen screen, double x, double y) {
        GuideRect button = new GuideRect();
        if (!resolve(screen, "craft", button)
                || x < button.x || y < button.y || x >= button.x + button.w || y >= button.y + button.h) return;
        ItemStack[] materials = readyMaterials();
        ItemStack target = GuideConditions.slotStack(0);
        if (materials == null || target == null || target.isEmpty()) return;
        for (int i = 0; i < materials.length; i++) materials[i] = materials[i].copy();
        attempt = new CraftAttempt(GuideRuntime.version(), screen, target.copy(), materials, Util.getMillis());
    }

    private static boolean craftingPending() {
        if (attempt == null) return false;
        if (attempt.version() == GuideRuntime.version() && attempt.screen() == Minecraft.getInstance().screen
                && Util.getMillis() - attempt.started() <= 4000) return true;
        attempt = null;
        return false;
    }

    private static boolean crafted() {
        if (craftedVersion == GuideRuntime.version()) return true;
        if (!craftingPending()) return false;
        ItemStack target = GuideConditions.slotStack(0);
        if (target == null || !(target.getItem() instanceof IModularItem) || ItemStack.matches(attempt.target(), target)) return false;
        for (int i = 0; i < attempt.materials().length; i++) {
            ItemStack before = attempt.materials()[i];
            ItemStack now = GuideConditions.slotStack(i + 1);
            if (now == null || !now.isEmpty() && (!ItemStack.isSameItemSameTags(now, before)
                    || now.getCount() >= before.getCount())) return false;
        }
        craftedVersion = GuideRuntime.version();
        attempt = null;
        return true;
    }

    /** Workbench slot 0 holds the input. Slots 1–3 correspond to schematic indices 0–2. */
    private static ItemStack[] readyMaterials() {
        if (!(Minecraft.getInstance().screen instanceof WorkbenchScreen wb)) return null;
        var tile = wb.getMenu().getTileEntity();
        UpgradeSchematic schematic = tile.getCurrentSchematic();
        String slot = tile.getCurrentSlot();
        if (schematic == null || slot == null) return null;
        int count = schematic.getNumMaterialSlots();
        if (count < 1 || count > 3) return null;
        ItemStack[] materials = new ItemStack[count];
        for (int i = 0; i < count; i++) {
            ItemStack stack = GuideConditions.slotStack(i + 1);
            if (stack == null || stack.isEmpty()) return null;
            materials[i] = stack;
        }
        if (!matchesLesson(slot, materials[0])) return null;
        // Vanilla equipment can be represented by a modular substitute in Tetra's preview.
        ItemStack target = tile.getTargetItemStack();
        if (target.isEmpty() || !schematic.isMaterialsValid(target, slot, materials)) return null;
        for (int i = 0; i < count; i++) {
            if (materials[i].getCount() < schematic.getRequiredQuantity(target, i, materials[i])) return null;
        }
        return materials;
    }

    private static boolean matchesLesson(String slot, ItemStack material) {
        GuideDefinition guide = GuideRuntime.guide();
        if (guide == null) return false;
        return switch (guide.id.toString()) {
            case "sdbf:blade_soul" -> slot.equals("slashblade/soul");
            case "sdbf:pneumatic_armor" -> {
                String part = switch (slot) {
                    case "head/extra" -> "helmet";
                    case "chest/extra" -> "chestplate";
                    case "legs/extra" -> "leggings";
                    case "feet/extra" -> "boots";
                    default -> null;
                };
                yield part != null && ("pneumaticcraft:pneumatic_" + part)
                        .equals(String.valueOf(ForgeRegistries.ITEMS.getKey(material.getItem())));
            }
            default -> true;
        };
    }

    // ---------------------------------------------------------------- 条件

    static GuideConditions.Condition condition(String type, JsonObject o) {
        switch (type) {
            case "tetra_material_ready":
                return () -> readyMaterials() != null;
            case "tetra_craft_pending":
                return TetraGuideAdapter::craftingPending;
            case "tetra_crafted":
                return TetraGuideAdapter::crafted;
            case "tetra_module_selected": {
                String slot = GsonHelper.getAsString(o, "slot");
                return () -> {
                    Screen s = Minecraft.getInstance().screen;
                    return s instanceof WorkbenchScreen && slot.equals(get(SELECTED_SLOT, s));
                };
            }
            case "tetra_schematic_selected": {
                String key = GsonHelper.getAsString(o, "schematic");
                return () -> {
                    Screen s = Minecraft.getInstance().screen;
                    return s instanceof WorkbenchScreen && get(CURRENT_SCHEMATIC, s) instanceof UpgradeSchematic us && key.equals(us.getKey());
                };
            }
            case "tetra_item_has_module": {
                int slot = GsonHelper.getAsInt(o, "item_slot", 0);
                String moduleSlot = GsonHelper.getAsString(o, "slot");
                String module = GsonHelper.getAsString(o, "module", "");
                return () -> {
                    ItemStack stack = GuideConditions.slotStack(slot);
                    if (stack == null || !(stack.getItem() instanceof IModularItem item)) return false;
                    ItemModule m = item.getModuleFromSlot(stack, moduleSlot);
                    return m != null && (module.isEmpty() || module.equals(m.getKey()));
                };
            }
            default:
                throw new IllegalArgumentException("unknown guide condition " + type);
        }
    }
}
