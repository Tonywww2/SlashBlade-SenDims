package com.tonywww.slashblade_sendims.mixin.confluence;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * 拔刀剑词缀数值：近战、通用、常规三组词缀生成的属性修饰符（伤害、暴击、体积、击退、攻速）全部 ×0.75，负面词缀同样。
 * 数值在抽到词缀时写进物品，只影响之后新抽的词缀。
 */
@Pseudo
@Mixin(targets = {
        "org.confluence.mod.common.component.prefix.ModPrefix$Melee",
        "org.confluence.mod.common.component.prefix.ModPrefix$Universal",
        "org.confluence.mod.common.component.prefix.ModPrefix$Common"
}, remap = false)
public abstract class PrefixScaleMixin {
    @ModifyArg(
            method = "createComponent(Lorg/confluence/mod/common/component/prefix/PrefixType;Lnet/minecraft/world/item/ItemStack;)Lorg/confluence/mod/common/component/prefix/PrefixComponent;",
            at = @At(value = "INVOKE",
                    target = "createModifier(DLorg/mesdag/portlib/wrapper/world/entity/ai/attributes/PortAttributeModifier$Operation;)Lnet/minecraft/world/entity/ai/attributes/AttributeModifier;"),
            index = 0,
            remap = false)
    private double sendims$scale(double value) {
        return value * 0.75;
    }
}
