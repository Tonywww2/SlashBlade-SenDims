package com.tonywww.slashblade_sendims.mixin.apotheosis;

import com.tonywww.slashblade_sendims.compat.apotheosis.GemCuttingCosts;
import dev.shadowsoffire.apotheosis.adventure.compat.GemCuttingCategory;
import dev.shadowsoffire.apotheosis.adventure.loot.LootRarity;
import dev.shadowsoffire.apotheosis.adventure.socket.gem.Gem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Apotheosis creates JEI-only recipes separately from the cutting menu. Fix these before JEI indexes them.
@Mixin(value = GemCuttingCategory.GemCuttingRecipe.class, remap = false)
public abstract class GemCuttingJeiRecipeMixin {
    @Shadow @Final @Mutable protected ItemStack[] materials;

    @Inject(method = "<init>", at = @At("RETURN"), require = 1)
    private void sendims$upgradeMaterial(Gem gem, LootRarity input, CallbackInfo ci) {
        materials = new ItemStack[] { GemCuttingCosts.material(input) };
    }
}
