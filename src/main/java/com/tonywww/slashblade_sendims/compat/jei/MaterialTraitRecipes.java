package com.tonywww.slashblade_sendims.compat.jei;

import com.tonywww.slashblade_sendims.api.MaterialTraitPages;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.recipe.advanced.ISimpleRecipeManagerPlugin;
import net.minecraft.client.Minecraft;
import net.minecraft.locale.Language;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import se.mickelus.tetra.data.DataManager;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import static com.tonywww.slashblade_sendims.compat.jei.MaterialTraitCategory.Page;

/** 登录数据与 JEI 的就绪顺序不固定，用按需查询的插件避免提前注册一个空列表。 */
final class MaterialTraitRecipes implements ISimpleRecipeManagerPlugin<Page> {
    private static DataManager watched;
    private static volatile int schemaRevision;
    private int revision = -1;
    private Supplier<List<MaterialTraitPages.Material>> indexed;
    private Language language;
    private List<Page> all = List.of();
    private final Map<Item, List<Page>> byItem = new IdentityHashMap<>();

    MaterialTraitRecipes() {
        // Tetra 的配方和服务端词条通过不同的通道同步。只挂一次，避免重连后持有旧 JEI 实例。
        if (DataManager.instance != null && watched != DataManager.instance) {
            watched = DataManager.instance;
            watched.schematicData.onReload(() -> schemaRevision++);
        }
    }

    private void refresh() {
        var source = MaterialTraitPages.source();
        int current = schemaRevision;
        Language lang = Language.getInstance();
        if (indexed == source && language == lang && revision == current) return;
        var font = Minecraft.getInstance().font;
        byItem.clear();
        List<Page> pages = new ArrayList<>();
        for (var material : source.get()) {
            List<Page> uses = MaterialTraitCategory.layout(font, material);
            pages.addAll(uses);
            byItem.computeIfAbsent(material.input().getItem(), k -> new ArrayList<>()).addAll(uses);
        }
        all = List.copyOf(pages);
        indexed = source;
        language = lang;
        revision = current;
    }

    @Override
    public boolean isHandledInput(ITypedIngredient<?> input) {
        return !getRecipesForInput(input).isEmpty();
    }

    @Override
    public synchronized List<Page> getRecipesForInput(ITypedIngredient<?> input) {
        var stack = input.getItemStack();
        if (stack.isEmpty()) return List.of();
        refresh();
        var candidates = byItem.get(stack.get().getItem());
        if (candidates == null) return List.of();
        if (candidates.stream().noneMatch(page -> page.item().hasTag())) return candidates;
        return candidates.stream().filter(page -> !page.item().hasTag()
                || ItemStack.isSameItemSameTags(page.item(), stack.get())).toList();
    }

    @Override public boolean isHandledOutput(ITypedIngredient<?> output) { return false; }
    @Override public List<Page> getRecipesForOutput(ITypedIngredient<?> output) { return List.of(); }
    @Override public synchronized List<Page> getAllRecipes() { refresh(); return all; }
}
