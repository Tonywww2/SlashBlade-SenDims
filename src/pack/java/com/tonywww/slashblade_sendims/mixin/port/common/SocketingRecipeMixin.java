package com.tonywww.slashblade_sendims.mixin.port.common;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.world.Container;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.ItemStack;
import dev.shadowsoffire.apotheosis.adventure.socket.SocketHelper;

@Pseudo
@Mixin(targets = {"dev.shadowsoffire.apotheosis.adventure.socket.SocketingRecipe"}, remap = false, priority = 1000)
public abstract class SocketingRecipeMixin {
    @Inject(method = "m_5874_(Lnet/minecraft/world/Container;Lnet/minecraft/core/RegistryAccess;)Lnet/minecraft/world/item/ItemStack;",
            at = @At("HEAD"), cancellable = true)
    private void sdbf$checkSocket(Container inv, RegistryAccess regs, CallbackInfoReturnable<ItemStack> ci) {
        ItemStack item = inv.m_8020_(1).m_255036_(1);
        int socket = SocketHelper.getFirstEmptySocket(item);
        if (Integer.compareUnsigned(socket, SocketHelper.getGems(item).gems().size()) >= 0) ci.setReturnValue(ItemStack.f_41583_);
    }
}
