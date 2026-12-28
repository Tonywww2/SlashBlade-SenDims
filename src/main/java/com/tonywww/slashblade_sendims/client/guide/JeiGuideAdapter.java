package com.tonywww.slashblade_sendims.client.guide;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.InputConstants;
import com.tonywww.slashblade_sendims.SenDims;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.IRecipeLayoutDrawable;
import mezz.jei.api.runtime.IJeiKeyMapping;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.CraftingRecipe;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

/** Uses JEI's public runtime for key mappings and adapts the recipe screen's internal controls. */
@JeiPlugin
public final class JeiGuideAdapter implements IModPlugin {
    private static IJeiRuntime runtime;

    public static boolean typing() {
        return runtime != null && runtime.getIngredientListOverlay().hasKeyboardFocus();
    }

    public static boolean listVisible() {
        return runtime != null && runtime.getIngredientListOverlay().isListDisplayed();
    }
    private static int lookupVersion = -1;
    private static String lookup = "";
    private static Field listContents;
    private static Method listArea;
    private static boolean listUnavailable;
    private static Field tabArea;
    private static Field tabs;
    private static Field logic, lookupState;
    private static Method selectedCategory;
    private static Object categoryQuery, firstCategory;
    private static boolean categoryUnavailable;
    private static boolean tabAreaUnavailable;
    private static final String TRANSFER = "jei:transfer/";
    private static String transferAnchor;
    private static ResourceLocation transferRecipe;
    private static Field layouts, rows, recipeLayout, transferButton, buttons, controller, widget;
    private static Method insideViewport;
    private static boolean transferUnavailable;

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
        categoryQuery = firstCategory = null;
    }

    static void enterStep() {
        categoryQuery = firstCategory = null;
        var step = GuideRuntime.step();
        // Prime the baseline before the first tick, while the previous check mark is still visible.
        if (step != null && step.anchor("jei:categories") != null) categoryChanged();
    }

    static void remember(InputConstants.Key key) {
        if (runtime == null || recipeScreen()) return;
        lookupVersion = -1;
        var overlay = runtime.getIngredientListOverlay();
        // JEI lets a click open a result before it releases search focus on mouse-up.
        if (key.getType() != InputConstants.Type.MOUSE && overlay.hasKeyboardFocus()) return;
        if (!overlay.isListDisplayed() || overlay.getIngredientUnderMouse().isEmpty()) return;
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
            case "jei_category_changed" -> JeiGuideAdapter::categoryChanged;
            default -> throw new IllegalArgumentException("unknown guide condition " + type);
        };
    }

    static boolean resolve(Screen screen, String anchor, GuideRect out) {
        if (runtime == null) return false;
        if (anchor.startsWith(TRANSFER)) {
            return screen == runtime.getRecipesGui() && !transferUnavailable && resolveTransfer(screen, anchor, out);
        }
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
        if (anchor.equals("jei:list")) return !recipeScreen() && !listUnavailable && resolveList(out);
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

    /** The whole ingredient list, for steps that have not singled out an ingredient yet. */
    private static boolean resolveList(GuideRect out) {
        var overlay = runtime.getIngredientListOverlay();
        if (!overlay.isListDisplayed()) return false;
        try {
            if (listContents == null) listContents = field(overlay.getClass(), "contents");
            Object contents = listContents.get(overlay);
            if (listArea == null) {
                listArea = contents.getClass().getMethod("getSlotBackgroundArea");
                listArea.setAccessible(true);
            }
            Object area = listArea.invoke(contents);
            int width = coordinate(area, "getWidth"), height = coordinate(area, "getHeight");
            if (width <= 0 || height <= 0) return false;
            out.set(coordinate(area, "getX"), coordinate(area, "getY"), width, height);
            return true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            listUnavailable = true;
            SenDims.LOGGER.warn("[sdbf guide] JEI ingredient list bounds unavailable", e);
            return false;
        }
    }

    private static boolean resolveTransfer(Screen screen, String anchor, GuideRect out) {
        if (!anchor.equals(transferAnchor)) {
            transferAnchor = anchor;
            transferRecipe = ResourceLocation.tryParse(anchor.substring(TRANSFER.length()));
        }
        if (transferRecipe == null) return false;
        try {
            if (layouts == null) {
                layouts = field(screen.getClass(), "layouts");
                rows = field(layouts.getType(), "recipeLayoutsWithButtons");
            }
            Object page = layouts.get(screen);
            for (Object row : (List<?>) rows.get(page)) {
                // JEI also inserts error placeholders without any transfer control.
                if (recipeLayout == null) {
                    Class<?> type = row.getClass();
                    if (!type.getSimpleName().equals("RecipeLayoutWithButtons")) continue;
                    recipeLayout = field(type, "recipeLayout");
                    transferButton = field(type, "transferButton");
                    if (transferButton.getType().getSimpleName().equals("RecipeTransferButton")) {
                        // JEI 15.20 wraps the widget directly in GuiIconToggleButton.
                        widget = field(transferButton.getType().getSuperclass(), "button");
                    } else {
                        buttons = field(type, "buttons");
                        insideViewport = page.getClass().getMethod("isInsideViewport", double.class, double.class);
                    }
                }
                if (!recipeLayout.getDeclaringClass().isInstance(row)) continue;
                var layout = (IRecipeLayoutDrawable<?>) recipeLayout.get(row);
                if (!(layout.getRecipe() instanceof CraftingRecipe recipe) || !transferRecipe.equals(recipe.getId())
                        || !RecipeTypes.CRAFTING.equals(layout.getRecipeCategory().getRecipeType())) continue;
                AbstractWidget button = transferWidget(row);
                if (button == null || !button.visible || button.getWidth() <= 0 || button.getHeight() <= 0) continue;
                int x = button.getX(), y = button.getY(), w = button.getWidth(), h = button.getHeight();
                if (insideViewport != null && !(boolean) insideViewport.invoke(page, x + w * .5, y + h * .5)) continue;
                out.set(x, y, w, h);
                return true;
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            transferUnavailable = true;
            SenDims.LOGGER.warn("[sdbf guide] JEI recipe transfer bounds unavailable", e);
        }
        return false;
    }

    private static AbstractWidget transferWidget(Object row) throws ReflectiveOperationException {
        Object transfer = transferButton.get(row);
        if (buttons == null) return (AbstractWidget) widget.get(transfer);
        // JEI 15.75 shares one list with bookmarks and plugin buttons. Match the actual controller.
        for (Object icon : (List<?>) buttons.get(row)) {
            if (controller == null) {
                controller = field(icon.getClass(), "controller");
                widget = field(icon.getClass(), "button");
            }
            if (controller.get(icon) == transfer) return (AbstractWidget) widget.get(icon);
        }
        return null;
    }

    private static IJeiKeyMapping mapping(String kind) {
        var mappings = runtime.getKeyMappings();
        return kind.equals("recipes") ? mappings.getShowRecipe() : mappings.getShowUses();
    }

    private static boolean recipeScreen() {
        return runtime != null && Minecraft.getInstance().screen == runtime.getRecipesGui();
    }

    private static boolean categoryChanged() {
        if (categoryUnavailable) return false;
        try {
            if (!recipeScreen()) {
                categoryQuery = firstCategory = null;
                return false;
            }
            Object screen = runtime.getRecipesGui();
            if (logic == null) logic = field(screen.getClass(), "logic");
            Object view = logic.get(screen);
            if (selectedCategory == null) {
                selectedCategory = view.getClass().getMethod("getSelectedRecipeCategory");
                try {
                    lookupState = field(view.getClass(), "state");
                } catch (NoSuchFieldException ignored) {
                    // Older layouts can still compare categories while the same screen stays open.
                }
            }
            // JEI reuses RecipesGui across searches. Only a change within this lookup is a tab switch.
            Object query = lookupState == null ? view : lookupState.get(view);
            Object now = selectedCategory.invoke(view);
            if (categoryQuery != query || firstCategory == null) {
                categoryQuery = query;
                firstCategory = now;
                return false;
            }
            return now != null && !firstCategory.equals(now);
        } catch (ReflectiveOperationException | RuntimeException e) {
            categoryUnavailable = true;
            SenDims.LOGGER.warn("[sdbf guide] JEI category detection unavailable", e);
            return false;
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
