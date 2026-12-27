package com.tonywww.slashblade_sendims.mixin.minecraft;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import org.mesdag.portlib.diff.IPortLivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Player.class, priority = 1100)
public abstract class PlayerPortDamageMixin {
    // PortLib 1.3.4 synchronizes LivingEntity's damage container after Forge's LivingHurtEvent,
    // but the equivalent Player wrapper reads the stale value. Use the current argument just
    // before armor, without reapplying modifiers or touching an outer, nested damage frame.
    @Inject(method = "actuallyHurt", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;getDamageAfterArmorAbsorb(Lnet/minecraft/world/damagesource/DamageSource;F)F"))
    private void sendims$syncDamageBeforeArmor(DamageSource source, float amount, CallbackInfo ci) {
        var frames = IPortLivingEntity.of((Player) (Object) this).portlib$getDamageContainers();
        if (frames.empty()) return;
        var frame = frames.peek();
        if (frame.getSource() == source) frame.setNewDamage(amount);
    }
}
