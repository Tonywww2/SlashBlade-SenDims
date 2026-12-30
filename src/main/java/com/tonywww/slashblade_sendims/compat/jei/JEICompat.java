package com.tonywww.slashblade_sendims.compat.jei;

import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.items.StructureQuill;
import com.tonywww.slashblade_sendims.registeries.SBSDItems;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IAdvancedRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import mods.flammpfeil.slashblade.registry.SlashBladeItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;
import net.tracen.umapyoi.item.ItemRegistry;
import org.jetbrains.annotations.NotNull;
import org.violetmoon.quark.content.experimental.module.EnchantmentsBegoneModule;

@JeiPlugin
public class JEICompat implements IModPlugin {

    @Override
    public @NotNull ResourceLocation getPluginUid() {
        return SenDims.prefix(SenDims.MOD_ID);
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(StackRecipeCategory.stackDataRecipeType, StackData.AllData);
        if (ModList.get().isLoaded("deeprealm_4th")) {
            registration.addRecipes(StackRecipeCategory.stackDataRecipeType, GemDisplays.all());
        }
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new StackRecipeCategory(registration.getJeiHelpers().getGuiHelper()));
        if (ModList.get().isLoaded(MaterialTraitCategory.DLC)) {
            registration.addRecipeCategories(new MaterialTraitCategory(registration.getJeiHelpers().getGuiHelper()));
        }
    }

    @Override
    public void registerAdvanced(IAdvancedRegistration registration) {
        if (ModList.get().isLoaded(MaterialTraitCategory.DLC)) {
            registration.addTypedRecipeManagerPlugin(MaterialTraitCategory.TYPE, new MaterialTraitRecipes());
        }
    }

    @Override
    public void registerItemSubtypes(@NotNull ISubtypeRegistration registration) {
        IModPlugin.super.registerItemSubtypes(registration);
        registration.registerSubtypeInterpreter(SBSDItems.STRUCTURE_QUILL.get(),
                ((stack, uidContext) -> {
                    if (!stack.hasTag()) return "";
                    CompoundTag tag = stack.getTag();
                    if (!tag.contains(StructureQuill.TAG_STRUCTURE)) return "";
                    return tag.getString(StructureQuill.TAG_STRUCTURE);
                }));

        registration.registerSubtypeInterpreter(SlashBladeItems.PROUDSOUL_SPHERE.get(), (stack, uidContext) -> {
            var tag = stack.getTag();
            if (tag != null && tag.contains("SpecialAttackType")) {
                return tag.getString("SpecialAttackType");
            }
            return "";
        });

        registration.registerSubtypeInterpreter(SlashBladeItems.PROUDSOUL_TINY.get(), (stack, uidContext) -> {
            var tag = stack.getTag();
            if (tag != null && tag.contains("Enchantments")) {
                var list = tag.getList("Enchantments", Tag.TAG_COMPOUND);
                if (!list.isEmpty()) {
                    return ((CompoundTag) list.get(0)).getString("id");
                }
            }
            return "";
        });

        registration.registerSubtypeInterpreter(ItemRegistry.SKILL_BOOK.get(),
                ((stack, uidContext) -> {
                    if (!stack.hasTag()) return "";
                    CompoundTag tag = stack.getTag();
                    if (!tag.contains("skill")) return "";
                    return tag.getString("skill");
                }));
    }

    /** 藏起已移除的附魔：各模组自己放进创造栏的附魔书，以及 JEI Enchants 按注册表列出的页面。 */
    @Override
    public void onRuntimeAvailable(@NotNull IJeiRuntime runtime) {
        if (!ModList.get().isLoaded("quark")) return;
        var ingredients = runtime.getIngredientManager();
        var books = ingredients.getAllIngredients(VanillaTypes.ITEM_STACK).stream()
                .filter(stack -> stack.is(Items.ENCHANTED_BOOK)
                        && EnchantmentHelper.getEnchantments(stack).keySet().stream().anyMatch(JEICompat::isHidden))
                .toList();
        if (!books.isEmpty()) ingredients.removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, books);
        if (ModList.get().isLoaded("jei_enchants")) {
            runtime.getRecipeManager().hideRecipes(RecipeType.create("jei_enchants", "enchant", Enchantment.class),
                    ForgeRegistries.ENCHANTMENTS.getValues().stream().filter(JEICompat::isHidden).toList());
        }
    }

    /** Quark 配置里移除的附魔，以及神化灌注配方的内部占位。 */
    private static boolean isHidden(Enchantment enchantment) {
        return EnchantmentsBegoneModule.shouldBegone(enchantment)
                || new ResourceLocation("apotheosis", "infusion").equals(ForgeRegistries.ENCHANTMENTS.getKey(enchantment));
    }

}
