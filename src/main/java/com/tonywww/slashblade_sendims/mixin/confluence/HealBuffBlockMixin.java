package com.tonywww.slashblade_sendims.mixin.confluence;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Slice;

/**
 * 增益方块的治疗倍率（作用于受到的全部治疗）：
 * 红心灯笼（心灯）×1.2 → ×1.05，生命篝火（温馨之火）×1.1 → ×1.025。
 * 活力水晶的 ×1.2 在 VitalCrystalMixin 里改；这里用切片只取红心灯笼判定之后的那个 1.2。
 */
@Pseudo
@Mixin(targets = "org.confluence.mod.common.event.game.entity.LivingEntityEvents", remap = false)
public abstract class HealBuffBlockMixin {
    @ModifyConstant(
            method = "heal$Lowest(Lorg/mesdag/portlib/event/entity/living/PortLivingHealEvent;)V",
            constant = @Constant(floatValue = 1.1f),
            remap = false)
    private static float sendims$cozyFireMultiplier(float original) {
        return 1.025f;
    }

    @ModifyConstant(
            method = "heal$Lowest(Lorg/mesdag/portlib/event/entity/living/PortLivingHealEvent;)V",
            constant = @Constant(floatValue = 1.2f),
            slice = @Slice(from = @At(value = "FIELD", remap = false,
                    target = "Lorg/confluence/mod/common/init/ModEffects;HEART_LANTERN:Lnet/minecraftforge/registries/RegistryObject;")),
            remap = false)
    private static float sendims$heartLanternMultiplier(float original) {
        return 1.05f;
    }
}
