package com.tonywww.slashblade_sendims.mixin.thermal;

import cofh.thermal.lib.compat.jei.ThermalRecipeCategory;
import cofh.thermal.lib.util.recipes.ThermalRecipe;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.tonywww.slashblade_sendims.compat.thermal.CombCentrifugeJei;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Comb displays already carry the complete per-operation FE cost. */
@Mixin(value = ThermalRecipeCategory.class, remap = false)
public abstract class CombEnergyTooltipMixin {
    @ModifyExpressionValue(
            method = "getTooltipStrings(Lcofh/thermal/lib/util/recipes/ThermalRecipe;Lmezz/jei/api/gui/ingredient/IRecipeSlotsView;DD)Ljava/util/List;",
            at = @At(value = "INVOKE", target = "Ljava/lang/Float;floatValue()F"))
    private float sendims$combEnergyScale(float scale, ThermalRecipe recipe, IRecipeSlotsView slots, double x, double y) {
        return recipe instanceof CombCentrifugeJei.Display ? 1.0F : scale;
    }
}
