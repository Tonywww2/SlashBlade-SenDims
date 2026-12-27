package com.tonywww.slashblade_sendims.mixin.minecraft;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** 原版每 tick 比较手持物品的新旧名称，模块化拔刀剑的名称每次都要现算。手里还是同一份物品时必然相同，跳过计算。 */
@Mixin(Gui.class)
public abstract class GuiHeldItemNameMixin {
    @Shadow protected ItemStack lastToolHighlight;
    @Shadow @Final protected Minecraft minecraft;

    @Redirect(method = "tick()V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;getHoverName()Lnet/minecraft/network/chat/Component;"))
    private Component sendims$skipSameStack(ItemStack stack) {
        return lastToolHighlight == minecraft.player.getInventory().getSelected() ? CommonComponents.EMPTY : stack.getHoverName();
    }
}
