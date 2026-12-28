package com.tonywww.slashblade_sendims.mixin.confluence;

import com.tonywww.slashblade_sendims.compat.confluence.RemovedHealingPotions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "org.confluence.mod.common.item.potion.HealingPotionItem", remap = false)
public abstract class HealingPotionMixin {
    @Inject(method = "canUse", at = @At("HEAD"), cancellable = true)
    private void sendims$disableOldStacks(ItemStack stack, Level level, Player player, CallbackInfoReturnable<Boolean> cir) {
        if (RemovedHealingPotions.matches(stack)) cir.setReturnValue(false);
    }

    // Also reject Confluence's quick-heal request server-side, even from an old binding.
    @Inject(method = "use(Lnet/minecraft/world/entity/player/Player;)V", at = @At("HEAD"), cancellable = true)
    private static void sendims$disableQuickHeal(Player player, CallbackInfo ci) {
        ci.cancel();
    }
}
