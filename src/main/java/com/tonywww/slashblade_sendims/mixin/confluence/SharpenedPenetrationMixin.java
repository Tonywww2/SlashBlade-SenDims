package com.tonywww.slashblade_sendims.mixin.confluence;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * 利器站的「锋利」：近战伤害无视的护甲从 12 点改为 2 点。
 * 数值写在 Confluence 的护甲穿透事件里（同一方法中 12 只出现这一次）。按类名注入，不依赖 Confluence。
 */
@Pseudo
@Mixin(targets = "org.confluence.mod.common.event.game.entity.LivingEntityEvents", remap = false)
public abstract class SharpenedPenetrationMixin {
    @ModifyConstant(method = "armorPenetration(Lorg/confluence/lib/api/event/ArmorPenetrationEvent;)V", constant = @Constant(floatValue = 12.0f))
    private static float sendims$sharpenedPenetration(float original) {
        return 2.0f;
    }
}
