package com.tonywww.slashblade_sendims.mixin.minecraft;

import com.tonywww.slashblade_sendims.client.SimplifiedBladeRendering;
import mods.flammpfeil.slashblade.item.BladeStandItem;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiGraphics.class)
public abstract class SimplifiedBladeGuiMixin {
    @Inject(method = "renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V",
            at = @At("HEAD"), cancellable = true)
    private void sendims$drawOnlyBladeName(Font font, ItemStack stack, int x, int y, String text, CallbackInfo ci) {
        if (!SimplifiedBladeRendering.enabled()) return;
        if (stack.getItem() instanceof BladeStandItem) {
            ci.cancel();
        } else if (SimplifiedBladeRendering.namesOnly() && SimplifiedBladeRendering.isBlade(stack)) {
            SimplifiedBladeRendering.drawGuiName((GuiGraphics) (Object) this, font, stack, x, y);
            ci.cancel();
        }
    }
}
