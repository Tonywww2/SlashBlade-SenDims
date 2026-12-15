package com.tonywww.slashblade_sendims.mixin.confluence;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * 活力水晶：受到的所有治疗 ×1.2 → ×1.05（作用于全部治疗，包括持刀回血、药水、再生）。
 * LivingEntityEvents.heal$Lowest 里第一个 1.2f 是活力水晶，第二个是红心灯笼，只改第一个。
 */
@Pseudo
@Mixin(targets = "org.confluence.mod.common.event.game.entity.LivingEntityEvents", remap = false)
public abstract class VitalCrystalMixin {
    @ModifyConstant(
            method = "heal$Lowest(Lorg/mesdag/portlib/event/entity/living/PortLivingHealEvent;)V",
            constant = @Constant(floatValue = 1.2f, ordinal = 0),
            remap = false)
    private static float sendims$vitalCrystalMultiplier(float original) {
        return 1.05f;
    }
}
