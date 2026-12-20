package com.tonywww.slashblade_sendims.client.guide;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.InputConstants;
import com.tonywww.slashblade_sendims.guide.GuideApi;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientAdvancements;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import net.minecraftforge.registries.ForgeRegistries;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * 步骤条件。每 tick 只在教程进行中求值，几个字段比较，开销可以忽略。
 */
public final class GuideConditions {
    private GuideConditions() {
    }

    @FunctionalInterface
    public interface Condition {
        boolean test();
    }

    static final Condition FALSE = () -> false;

    record Goal(Condition condition, boolean advanceKey) {}

    /**
     * 逐步确认时把“→”从判定树里取出，只用于翻页。不能直接把它替换成
     * true 或 false，否则 any 会被绕过，或 all 永远无法满足。纯翻页步骤无需检测。
     */
    static Goal goal(JsonElement element, boolean confirm) {
        if (element == null || element.isJsonNull()) return new Goal(null, false);
        if (element.isJsonArray()) return group(element.getAsJsonArray(), true, confirm);
        JsonObject o = element.getAsJsonObject();
        String type = GsonHelper.getAsString(o, "type");
        if (type.equals("all") || type.equals("any")) {
            return group(GsonHelper.getAsJsonArray(o, "of"), type.equals("all"), confirm);
        }
        boolean arrow = type.equals("key") && "key.keyboard.right".equals(GsonHelper.getAsString(o, "key", ""));
        return new Goal(arrow && confirm ? null : leaf(o, type), arrow);
    }

    private static Goal group(JsonArray arr, boolean all, boolean confirm) {
        List<Condition> parts = new ArrayList<>(arr.size());
        boolean arrow = false;
        for (JsonElement e : arr) {
            Goal child = goal(e, confirm);
            arrow |= child.advanceKey();
            if (child.condition() != null) parts.add(child.condition());
        }
        if (parts.isEmpty() && arrow) return new Goal(null, true);
        Condition[] of = parts.toArray(Condition[]::new);
        return new Goal(() -> {
            for (Condition c : of) if (c.test() != all) return !all;
            return all;
        }, arrow);
    }

    public static Condition parse(JsonElement element) {
        return goal(element, false).condition();
    }

    private static Condition leaf(JsonObject o, String type) {
        switch (type) {
            case "not": {
                Condition of = parse(o.get("of"));
                return () -> !of.test();
            }
            case "screen_open": {
                String screen = GsonHelper.getAsString(o, "screen", "*");
                return () -> screenMatches(Minecraft.getInstance().screen, screen);
            }
            case "slot_item": {
                int slot = GsonHelper.getAsInt(o, "slot");
                Predicate<ItemStack> item = item(GsonHelper.getAsString(o, "item", "*"));
                return () -> item.test(slotStack(slot));
            }
            case "slot_empty": {
                int slot = GsonHelper.getAsInt(o, "slot");
                return () -> {
                    AbstractContainerMenu menu = menu();
                    return menu != null && slot < menu.slots.size() && menu.slots.get(slot).getItem().isEmpty();
                };
            }
            case "slot_changed": {
                int slot = GsonHelper.getAsInt(o, "slot");
                boolean nonEmpty = GsonHelper.getAsBoolean(o, "non_empty", true);
                return () -> {
                    ItemStack now = slotStack(slot);
                    if (now == null || (nonEmpty && now.isEmpty())) return false;
                    ItemStack before = GuideRuntime.snapshot(slot);
                    return before != null && !ItemStack.matches(before, now);
                };
            }
            case "has_item": {
                Predicate<ItemStack> item = item(GsonHelper.getAsString(o, "item"));
                return () -> {
                    var player = Minecraft.getInstance().player;
                    if (player == null) return false;
                    var inv = player.getInventory();
                    for (int i = 0; i < inv.getContainerSize(); i++) if (item.test(inv.getItem(i))) return true;
                    return false;
                };
            }
            case "holding": {
                Predicate<ItemStack> item = item(GsonHelper.getAsString(o, "item"));
                return () -> {
                    var player = Minecraft.getInstance().player;
                    return player != null && (item.test(player.getMainHandItem()) || item.test(player.getOffhandItem()));
                };
            }
            case "key": {
                // "any"：任意键或鼠标键；"key.keyboard.space" 这类按键名；或者按键设置里的名字，如 "key.jump"
                String key = GsonHelper.getAsString(o, "key", "any");
                return () -> {
                    InputConstants.Key pressed = GuideRuntime.inputThisStep();
                    if (pressed == null) return false;
                    if (key.equals("any") || key.equals(pressed.getName())) return true;
                    KeyMapping mapping = mapping(key);
                    return mapping != null && mapping.isActiveAndMatches(pressed);
                };
            }
            case "custom":
            case "kubejs": {
                // 由 GuideApi.registerCondition 注册（KubeJS 客户端脚本）；没注册时视为不满足
                String name = GsonHelper.getAsString(o, "name");
                return () -> {
                    Predicate<net.minecraft.world.entity.player.Player> test = GuideApi.condition(name);
                    var player = Minecraft.getInstance().player;
                    try {
                        return test != null && player != null && test.test(player);
                    } catch (RuntimeException e) {
                        return false;
                    }
                };
            }
            case "advancement": {
                // 只认得进度界面里看得见的进度（服务端只把这些同步给客户端）
                ResourceLocation id = new ResourceLocation(GsonHelper.getAsString(o, "id"));
                return () -> advancementDone(id);
            }
            case "timer": {
                long ms = (long) (GsonHelper.getAsFloat(o, "seconds") * 1000f);
                return () -> GuideRuntime.stepAgeMs() >= ms;
            }
            default:
                if (type.startsWith("jei_")) {
                    return ModList.get().isLoaded("jei") ? JeiGuideAdapter.condition(type, o) : FALSE;
                }
                if (type.startsWith("tetra_")) {
                    return ModList.get().isLoaded("tetra") ? TetraGuideAdapter.condition(type, o) : FALSE;
                }
                throw new IllegalArgumentException("unknown guide condition " + type);
        }
    }

    private static Field advProgress;

    @SuppressWarnings("unchecked")
    private static boolean advancementDone(ResourceLocation id) {
        var conn = Minecraft.getInstance().getConnection();
        if (conn == null) return false;
        ClientAdvancements adv = conn.getAdvancements();
        Advancement a = adv.getAdvancements().get(id);
        if (a == null) return false;
        try {
            if (advProgress == null) advProgress = ObfuscationReflectionHelper.findField(ClientAdvancements.class, "f_104390_");
            AdvancementProgress p = ((Map<Advancement, AdvancementProgress>) advProgress.get(adv)).get(a);
            return p != null && p.isDone();
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }

    private static KeyMapping mapping(String name) {
        for (KeyMapping k : Minecraft.getInstance().options.keyMappings) if (k.getName().equals(name)) return k;
        return null;
    }

    /** "*" 任意非空物品；"#ns:tag" 物品标签；其余按物品 id。 */
    static Predicate<ItemStack> item(String spec) {
        if (spec.equals("*")) return s -> s != null && !s.isEmpty();
        if (spec.startsWith("#")) {
            TagKey<Item> tag = TagKey.create(Registries.ITEM, new ResourceLocation(spec.substring(1)));
            return s -> s != null && !s.isEmpty() && s.is(tag);
        }
        ResourceLocation id = new ResourceLocation(spec);
        return s -> s != null && !s.isEmpty() && id.equals(ForgeRegistries.ITEMS.getKey(s.getItem()));
    }

    static AbstractContainerMenu menu() {
        Screen screen = Minecraft.getInstance().screen;
        return screen instanceof AbstractContainerScreen<?> acs ? acs.getMenu() : null;
    }

    static ItemStack slotStack(int slot) {
        AbstractContainerMenu menu = menu();
        if (menu == null || slot < 0 || slot >= menu.slots.size()) return null;
        return menu.slots.get(slot).getItem();
    }

    /** "*" 任意界面；其余和容器的 MenuType id 比较（如 tetra:workbench）。 */
    static boolean screenMatches(Screen screen, String spec) {
        if (screen == null) return false;
        if (spec.equals("*")) return true;
        if (!(screen instanceof AbstractContainerScreen<?> acs)) return false;
        MenuType<?> type;
        try {
            type = acs.getMenu().getType();
        } catch (UnsupportedOperationException e) {
            return false;
        }
        ResourceLocation key = ForgeRegistries.MENU_TYPES.getKey(type);
        return key != null && key.toString().equals(spec);
    }
}
