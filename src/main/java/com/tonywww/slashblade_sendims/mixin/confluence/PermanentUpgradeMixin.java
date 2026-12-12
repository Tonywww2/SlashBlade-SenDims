package com.tonywww.slashblade_sendims.mixin.confluence;

import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * 永久增益数值。使用和登录恢复都经过 updateAttribute(AttributeInstance, double)，在它转调三参数版本时改数值和运算方式：
 * <ul>
 *   <li>生命水晶、回溯生命水晶：每颗 +4 → +1（加法）。</li>
 *   <li>生命果：每个 +1（加法）→ 每个 +0.5% 基础生命（MULTIPLY_BASE）。</li>
 *   <li>神盾果：护甲 +4 → +2。</li>
 * </ul>
 * 修饰符 ID 不变，旧存档登录时按新数值替换。
 */
@Pseudo
@Mixin(targets = "org.confluence.mod.common.item.common.PermanentUpgrade", remap = false)
public abstract class PermanentUpgradeMixin {
    @ModifyArg(
            method = "updateAttribute(Lnet/minecraft/world/entity/ai/attributes/AttributeInstance;D)V",
            at = @At(value = "INVOKE",
                    target = "Lorg/confluence/mod/common/item/common/PermanentUpgrade;updateAttribute(Lnet/minecraft/world/entity/ai/attributes/AttributeInstance;DLnet/minecraft/world/entity/ai/attributes/AttributeModifier$Operation;)V"),
            index = 1,
            remap = false)
    private double sendims$amount(double value) {
        return switch (((Enum<?>) (Object) this).name()) {
            case "LIFE_CRYSTAL", "RECALL_LIFE_CRYSTAL" -> value / 4.0;
            case "LIFE_FRUITS" -> value * 0.005;
            case "AEGIS_APPLE" -> value / 2.0;
            default -> value;
        };
    }

    @ModifyArg(
            method = "updateAttribute(Lnet/minecraft/world/entity/ai/attributes/AttributeInstance;D)V",
            at = @At(value = "INVOKE",
                    target = "Lorg/confluence/mod/common/item/common/PermanentUpgrade;updateAttribute(Lnet/minecraft/world/entity/ai/attributes/AttributeInstance;DLnet/minecraft/world/entity/ai/attributes/AttributeModifier$Operation;)V"),
            index = 2,
            remap = false)
    private AttributeModifier.Operation sendims$operation(AttributeModifier.Operation operation) {
        return "LIFE_FRUITS".equals(((Enum<?>) (Object) this).name())
                ? AttributeModifier.Operation.MULTIPLY_BASE
                : operation;
    }
}
