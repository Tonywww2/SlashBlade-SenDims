package com.tonywww.slashblade_sendims.mixin.quark;

import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.violetmoon.quark.content.experimental.module.EnchantmentsBegoneModule;

/** Quark 只过滤原版图书管理员；月球居民等模组商人按 isTradeable 挑附魔书，这里一并排除。 */
@Mixin(Enchantment.class)
public abstract class RemovedEnchantmentTradeMixin {
    @Inject(method = "isTradeable", at = @At("HEAD"), cancellable = true)
    private void sendims$rejectRemoved(CallbackInfoReturnable<Boolean> cir) {
        if (EnchantmentsBegoneModule.shouldBegone((Enchantment) (Object) this)) {
            cir.setReturnValue(false);
        }
    }
}
