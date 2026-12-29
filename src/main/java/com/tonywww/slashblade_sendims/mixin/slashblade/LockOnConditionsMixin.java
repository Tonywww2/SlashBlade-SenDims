package com.tonywww.slashblade_sendims.mixin.slashblade;

import com.tonywww.slashblade_sendims.events.BladeLockOn;
import mods.flammpfeil.slashblade.util.TargetSelector;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = TargetSelector.SlashBladeTargetingConditions.class, remap = false)
public abstract class LockOnConditionsMixin {
    // Both direct hits and the nearest-target fallback use lockon. Area attacks use other instances.
    @Inject(method = {"test", "m_26885_"}, at = @At("HEAD"), cancellable = true, require = 1, allow = 1)
    private void sendims$filterLockTarget(LivingEntity source, LivingEntity candidate,
                                           CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this == TargetSelector.lockon && source instanceof ServerPlayer player
                && !BladeLockOn.allows(player, candidate)) {
            cir.setReturnValue(false);
        }
    }
}
