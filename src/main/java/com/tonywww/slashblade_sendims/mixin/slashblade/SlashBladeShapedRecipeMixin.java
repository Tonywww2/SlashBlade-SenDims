package com.tonywww.slashblade_sendims.mixin.slashblade;

import com.tonywww.slashblade_sendims.compat.placebo.StoredEnchantmentScope;
import mods.flammpfeil.slashblade.recipe.SlashBladeShapedRecipe;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 拔刀剑有序合成把原刀附魔并入成品时，只转移存储的附魔，不把宝石、Tetra 材料等临时等级写进成品。
 * 同一附魔取较高等级，保留进阶刀配方允许继承的附魔组合。
 */
@Mixin(value = SlashBladeShapedRecipe.class, remap = false)
public abstract class SlashBladeShapedRecipeMixin {

    // m_5874_ 为 assemble 的正式环境混淆名
    @Redirect(
            method = {
                    "assemble(Lnet/minecraft/world/inventory/CraftingContainer;Lnet/minecraft/core/RegistryAccess;)Lnet/minecraft/world/item/ItemStack;",
                    "m_5874_(Lnet/minecraft/world/inventory/CraftingContainer;Lnet/minecraft/core/RegistryAccess;)Lnet/minecraft/world/item/ItemStack;"
            },
            at = @At(
                    value = "INVOKE",
                    target = "Lmods/flammpfeil/slashblade/recipe/SlashBladeShapedRecipe;updateEnchantment(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)V",
                    remap = false
            ),
            remap = false
    )
    private void sendims$updateStoredEnchantments(SlashBladeShapedRecipe recipe, ItemStack result, ItemStack ingredient) {
        StoredEnchantmentScope.run(() -> {
            var enchantments = EnchantmentHelper.getEnchantments(result);
            EnchantmentHelper.getEnchantments(ingredient)
                    .forEach((enchantment, level) -> enchantments.merge(enchantment, level, Math::max));
            EnchantmentHelper.setEnchantments(enchantments, result);
        });
    }
}
