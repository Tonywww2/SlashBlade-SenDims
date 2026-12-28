package com.tonywww.slashblade_sendims.mixin.confluence;

import com.tonywww.slashblade_sendims.compat.confluence.RemovedHealingPotions;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Forge brewing uses these recipes independently of the alchemy table datapack.
@Pseudo
@Mixin(targets = {
        "org.confluence.mod.common.init.ModRecipes$Brewing$1",
        "org.confluence.mod.common.init.ModRecipes$Brewing$2",
        "org.confluence.mod.common.init.ModRecipes$Brewing$3"
}, remap = false)
public abstract class HealingBrewMixin {
    @Inject(method = "getOutput", at = @At("RETURN"), cancellable = true)
    private void sendims$filterOutput(ItemStack input, ItemStack ingredient, CallbackInfoReturnable<ItemStack> cir) {
        if (RemovedHealingPotions.matches(cir.getReturnValue())) cir.setReturnValue(ItemStack.EMPTY);
    }
}
