package com.tonywww.slashblade_sendims.mixin.port.common;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import mods.flammpfeil.slashblade.registry.slashblade.EnchantmentDefinition;

@Pseudo
@Mixin(targets = {"mods.flammpfeil.slashblade.recipe.RequestDefinition"}, remap = false, priority = 1000)
public abstract class RequestDefinitionMixin {
    @Inject(method = "lambda$initItemStack$7", at = @At("HEAD"), cancellable = true)
    private static void sdbf$mergeEnchantment(ItemStack blade, EnchantmentDefinition definition, CallbackInfo ci) {
        var id = definition.getEnchantmentID();
        var enchantment = ForgeRegistries.ENCHANTMENTS.getValue(id);
        if (enchantment == null) return;
        int level = definition.getEnchantmentLevel();
        var tags = blade.m_41785_();
        for (int i = tags.size() - 1; i >= 0; --i) {
            var entry = tags.m_128728_(i);
            if (id.equals(EnchantmentHelper.m_182446_(entry))) {
                level = Math.max(level, EnchantmentHelper.m_182438_(entry));
                tags.remove(i);
            }
        }
        blade.m_41663_(enchantment, level);
        ci.cancel();
    }
}
