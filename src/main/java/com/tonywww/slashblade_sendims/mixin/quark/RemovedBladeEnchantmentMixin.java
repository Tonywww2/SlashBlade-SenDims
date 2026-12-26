package com.tonywww.slashblade_sendims.mixin.quark;

import mods.flammpfeil.slashblade.item.ItemSlashBlade;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.violetmoon.quark.content.experimental.module.EnchantmentsBegoneModule;

/** Quark 移除的附魔不能附到拔刀剑上；附魔耀魂的掉落、提取和物品列表都按这个判断取附魔。 */
@Mixin(value = ItemSlashBlade.class, remap = false)
public abstract class RemovedBladeEnchantmentMixin {
    @Inject(method = "canApplyAtEnchantingTable", at = @At("HEAD"), cancellable = true)
    private void sendims$rejectRemoved(ItemStack stack, Enchantment enchantment, CallbackInfoReturnable<Boolean> cir) {
        if (EnchantmentsBegoneModule.shouldBegone(enchantment)) {
            cir.setReturnValue(false);
        }
    }
}
