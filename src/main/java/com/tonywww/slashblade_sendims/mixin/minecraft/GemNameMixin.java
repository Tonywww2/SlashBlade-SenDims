package com.tonywww.slashblade_sendims.mixin.minecraft;

import com.tonywww.slashblade_sendims.astralgem.AstralGems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 星界宝石：散件、填充物、徽章的物品名带上宝石名与字母。 */
@Mixin(ItemStack.class)
public abstract class GemNameMixin {

    // 最后一个返回点只在玩家没有改名时走到。
    @Inject(method = "getHoverName", at = @At("TAIL"), cancellable = true)
    private void sendims$gemName(CallbackInfoReturnable<Component> result) {
        ItemStack self = (ItemStack) (Object) this;
        Component name = self.hasTag() ? AstralGems.name(self) : null;
        if (name != null) result.setReturnValue(name);
    }
}
