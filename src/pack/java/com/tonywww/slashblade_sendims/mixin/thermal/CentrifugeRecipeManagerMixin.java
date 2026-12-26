package com.tonywww.slashblade_sendims.mixin.thermal;

import cofh.thermal.core.util.managers.machine.CentrifugeRecipeManager;
import cofh.thermal.lib.util.managers.SingleItemRecipeManager;
import com.tonywww.slashblade_sendims.compat.thermal.CombCentrifugeRecipe;
import net.minecraft.world.item.crafting.RecipeManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = CentrifugeRecipeManager.class, remap = false)
public abstract class CentrifugeRecipeManagerMixin extends SingleItemRecipeManager {
    protected CentrifugeRecipeManagerMixin(int energy, int items, int fluids) {
        super(energy, items, fluids);
    }

    @Inject(method = "refresh", at = @At("TAIL"))
    private void sendims$addCombs(RecipeManager manager, CallbackInfo ci) {
        CombCentrifugeRecipe.install(manager, recipeMap);
    }
}
