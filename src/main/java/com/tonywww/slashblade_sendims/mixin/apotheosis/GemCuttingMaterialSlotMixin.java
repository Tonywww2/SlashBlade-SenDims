package com.tonywww.slashblade_sendims.mixin.apotheosis;

import com.tonywww.slashblade_sendims.compat.apotheosis.GemCuttingCosts;
import dev.shadowsoffire.apotheosis.adventure.socket.gem.GemInstance;
import dev.shadowsoffire.apotheosis.adventure.socket.gem.cutting.GemCuttingMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = GemCuttingMenu.class, remap = false)
public abstract class GemCuttingMaterialSlotMixin {
    // Both manual insertion and shift-click use this predicate. Allow adding one item at a time.
    @Inject(method = "isValidMaterial", at = @At("HEAD"), cancellable = true, require = 1)
    private void sendims$materialSlot(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        ItemStack main = ((GemCuttingMenu) (Object) this).getSlot(0).getItem();
        cir.setReturnValue(GemCuttingCosts.accepts(GemInstance.unsocketed(main), stack));
    }
}
