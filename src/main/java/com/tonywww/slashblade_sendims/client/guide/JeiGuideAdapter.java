package com.tonywww.slashblade_sendims.client.guide;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.InputConstants;
import com.tonywww.slashblade_sendims.SenDims;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.runtime.IJeiKeyMapping;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.resources.ResourceLocation;

import java.lang.reflect.Field;

/** Uses JEI's public runtime for key mappings, with a small adapter for the current tab. */
@JeiPlugin
public final class JeiGuideAdapter implements IModPlugin {
    private static IJeiRuntime runtime;
    private static int lookupVersion = -1;
    private static String lookup = "";
    private static Field tabArea;
    private static Field tabs;
    private static Field logic;
    private static boolean categoryUnavailable;
    private static boolean tabAreaUnavailable;

    @Override
    public ResourceLocation getPluginUid() {
        return new ResourceLocation(SenDims.MOD_ID, "guide");
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        runtime = jeiRuntime;
    }

    @Override
    public void onRuntimeUnavailable() {
        runtime = null;
        lookupVersion = -1;
    }

    static void remember(InputConstants.Key key) {
        if (runtime == null || recipeScreen()) return;
        var overlay = runtime.getIngredientListOverlay();
        if (!overlay.isListDisplayed() || overlay.hasKeyboardFocus() || overlay.getIngredientUnderMouse().isEmpty()) return;
        if (mapping("recipes").isActiveAndMatches(key)) lookup = "recipes";
        else if (mapping("uses").isActiveAndMatches(key)) lookup = "uses";
        else return;
        lookupVersion = GuideRuntime.version();
    }

    static String replaceKeyLabels(String text) {
        for (String kind : new String[]{"recipes", "uses"}) {
            String token = "{jei:" + kind + "}";
            if (!text.contains(token)) continue;
            String key = runtime == null || mapping(kind).isUnbound()
                    ? I18n.get("sdbf_guide.jei.bind") : mapping(kind).getTranslatedKeyMessage().getString();
            text = text.replace(token, key);
        }
        return text;
    }

    static GuideConditions.Condition condition(String type, JsonObject data) {
        return switch (type) {
            case "jei_lookup" -> {
                String kind = data.get("lookup").getAsString();
                if (!kind.equals("recipes") && !kind.equals("uses")) {
                    throw new IllegalArgumentException("unknown JEI lookup " + kind);
                }
                yield () -> recipeScreen() && lookupVersion == GuideRuntime.version() && lookup.equals(kind);
            }
            case "jei_category_changed" -> new GuideConditions.Condition() {
                private int version = -1;
                private Object first;

                @Override
                public boolean test() {
                    if (!recipeScreen()) return false;
                    if (version != GuideRuntime.version()) {
                        version = GuideRuntime.version();
                        first = null;
                    }
                    Object now = category();
                    if (first == null) {
                        first = now;
                        return false;
                    }
                    return now != null && !first.equals(now);
                }
            };
            default -> throw new IllegalArgumentException("unknown guide condition " + type);
        };
    }

    static boolean resolve(Screen screen, String anchor, GuideRect out) {
        if (runtime == null) return false;
        if (anchor.equals("jei:ingredients") && !recipeScreen()) {
            var overlay = runtime.getIngredientListOverlay();
            if (!overlay.isListDisplayed()) return false;
            var hovered = overlay.getIngredientUnderMouse();
            if (hovered.isEmpty()) return false;
            Minecraft minecraft = Minecraft.getInstance();
            var window = minecraft.getWindow();
            double x = minecraft.mouseHandler.xpos() * window.getGuiScaledWidth() / window.getScreenWidth();
            double y = minecraft.mouseHandler.ypos() * window.getGuiScaledHeight() / window.getScreenHeight();
            var match = runtime.getScreenHelper().getClickableIngredientUnderMouse(screen, x, y)
                    .filter(ingredient -> ingredient.getTypedIngredient().equals(hovered.get())).findFirst();
            if (match.isEmpty()) return false;
            var area = match.get().getArea();
            out.set(area.getX(), area.getY(), area.getWidth(), area.getHeight());
            return true;
        }
        if (!anchor.equals("jei:categories") || !recipeScreen() || tabAreaUnavailable) return false;
        try {
            if (tabs == null) tabs = field(screen.getClass(), "recipeGuiTabs");
            Object tabList = tabs.get(screen);
            if (tabArea == null) tabArea = field(tabList.getClass(), "area");
            Object area = tabArea.get(tabList);
            if (area == null) return false;
            int width = coordinate(area, "getWidth"), height = coordinate(area, "getHeight");
            if (width <= 0 || height <= 0) return false;
            out.set(coordinate(area, "getX"), coordinate(area, "getY"), width, height);
            return true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            tabAreaUnavailable = true;
            SenDims.LOGGER.warn("[sdbf guide] JEI tab bounds unavailable", e);
            return false;
        }
    }

    private static IJeiKeyMapping mapping(String kind) {
        var mappings = runtime.getKeyMappings();
        return kind.equals("recipes") ? mappings.getShowRecipe() : mappings.getShowUses();
    }

    private static boolean recipeScreen() {
        return runtime != null && Minecraft.getInstance().screen == runtime.getRecipesGui();
    }

    private static Object category() {
        if (categoryUnavailable) return null;
        try {
            Object screen = runtime.getRecipesGui();
            if (logic == null) logic = field(screen.getClass(), "logic");
            Object view = logic.get(screen);
            return view.getClass().getMethod("getSelectedRecipeCategory").invoke(view);
        } catch (ReflectiveOperationException | RuntimeException e) {
            categoryUnavailable = true;
            SenDims.LOGGER.warn("[sdbf guide] JEI category detection unavailable", e);
            return null;
        }
    }

    private static Field field(Class<?> type, String name) throws NoSuchFieldException {
        Field result = type.getDeclaredField(name);
        result.setAccessible(true);
        return result;
    }

    private static int coordinate(Object area, String getter) throws ReflectiveOperationException {
        return (int) area.getClass().getMethod(getter).invoke(area);
    }
}
