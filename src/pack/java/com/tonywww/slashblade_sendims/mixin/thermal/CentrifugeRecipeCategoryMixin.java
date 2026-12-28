package com.tonywww.slashblade_sendims.mixin.thermal;

import cofh.thermal.core.compat.jei.TCoreJeiPlugin;
import cofh.thermal.core.util.recipes.machine.CentrifugeRecipe;
import cofh.thermal.expansion.compat.jei.machine.CentrifugeRecipeCategory;
import com.tonywww.slashblade_sendims.compat.thermal.CombCentrifugeJei;
import com.tonywww.slashblade_sendims.compat.thermal.CombCentrifugeRecipe;
import com.tonywww.slashblade_sendims.registeries.SBSDItems;
import mezz.jei.api.forge.ForgeTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawableStatic;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = CentrifugeRecipeCategory.class, remap = false)
public abstract class CentrifugeRecipeCategoryMixin {
    @Shadow protected IDrawableStatic tankOverlay;

    @Inject(method = "setRecipe(Lmezz/jei/api/gui/builder/IRecipeLayoutBuilder;Lcofh/thermal/core/util/recipes/machine/CentrifugeRecipe;Lmezz/jei/api/recipe/IFocusGroup;)V",
            at = @At("HEAD"), cancellable = true)
    private void sendims$displayCombs(IRecipeLayoutBuilder builder, CentrifugeRecipe recipe, IFocusGroup focuses, CallbackInfo ci) {
        if (!(recipe instanceof CombCentrifugeJei.Display display)) return;
        CombCentrifugeRecipe comb = display.recipe;
        builder.addSlot(RecipeIngredientRole.INPUT, 34, 15).addItemStack(comb.getInputItems().get(0));
        if (comb.block) {
            builder.addSlot(RecipeIngredientRole.CATALYST, 66, 43).addItemStack(new ItemStack(SBSDItems.HEATED_COMB_AUGMENT.get()));
        }
        for (int i = 0; i < comb.drops.size(); i++) {
            var drop = comb.drops.get(i);
            var output = builder.addSlot(RecipeIngredientRole.OUTPUT, 97 + i % 2 * 18, 15 + i / 2 * 18);
            output.addItemStack(drop.item().m_255036_(drop.max() * comb.rolls));
            output.addRichTooltipCallback((slot, tooltip) -> {
                String amount = drop.min() == drop.max() ? Integer.toString(drop.min()) : drop.min() + "–" + drop.max();
                tooltip.add(Component.m_237110_("tooltip.slashblade_sendims.comb_yield", comb.rolls, drop.chance(), amount));
            });
        }
        if (!recipe.getOutputFluids().isEmpty()) {
            var fluid = builder.addSlot(RecipeIngredientRole.OUTPUT, 141, 11);
            fluid.addIngredients(ForgeTypes.FLUID_STACK, recipe.getOutputFluids());
            fluid.setFluidRenderer(TCoreJeiPlugin.tankSize(4000), false, 16, 40)
                    .setOverlay(tankOverlay, 0, 0).addTooltipCallback(TCoreJeiPlugin.defaultFluidTooltip());
        }
        ci.cancel();
    }
}
