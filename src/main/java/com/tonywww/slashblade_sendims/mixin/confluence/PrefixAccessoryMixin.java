package com.tonywww.slashblade_sendims.mixin.confluence;

import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * 饰品词缀数值（目标：同类最好的词缀叠满 7 格约 10%～15%）。在词缀把属性修饰符放进表里时替换：
 * <ul>
 *   <li>护甲：原为加法护甲（坚硬、守护、装甲、护佑 +0.5、+1、+1.5、+2，Confluence 已减半），
 *       改为护甲总乘 +0.5%、+1%、+1.5%、+2%。</li>
 *   <li>总乘类（五种伤害、攻速、移速）：×0.5。</li>
 *   <li>暴击：精确 3% → 1%，幸运 5% → 2%。</li>
 *   <li>魔力（奥秘）不改，奥秘已移出词缀池。</li>
 * </ul>
 * 数值在抽到词缀时写进物品，只影响之后新抽的词缀。
 */
@Pseudo
@Mixin(targets = "org.confluence.mod.common.component.prefix.ModPrefix$Accessory", remap = false)
public abstract class PrefixAccessoryMixin {
    @ModifyArg(
            method = "createComponent(Lorg/confluence/mod/common/component/prefix/PrefixType;Lnet/minecraft/world/item/ItemStack;)Lorg/confluence/mod/common/component/prefix/PrefixComponent;",
            at = @At(value = "INVOKE",
                    target = "Lcom/google/common/collect/ImmutableListMultimap$Builder;put(Ljava/lang/Object;Ljava/lang/Object;)Lcom/google/common/collect/ImmutableListMultimap$Builder;"),
            index = 1,
            remap = false)
    private Object sendims$scaleModifier(Object attribute, Object value) {
        if (!(value instanceof AttributeModifier modifier)) {
            return value;
        }
        double amount = modifier.getAmount();
        if (attribute == Attributes.ARMOR) {
            return new AttributeModifier(modifier.getId(), modifier.getName(), amount / 100.0,
                    AttributeModifier.Operation.MULTIPLY_TOTAL);
        }
        if (modifier.getOperation() == AttributeModifier.Operation.MULTIPLY_TOTAL) {
            return sendims$withAmount(modifier, amount * 0.5);
        }
        if (modifier.getOperation() == AttributeModifier.Operation.ADDITION && amount > 0.0 && amount < 1.0) {
            return sendims$withAmount(modifier, sendims$critChance(amount));
        }
        return value;
    }

    @Unique
    private static double sendims$critChance(double amount) {
        if (Math.abs(amount - 0.03) < 1.0E-6) {
            return 0.01;
        }
        if (Math.abs(amount - 0.05) < 1.0E-6) {
            return 0.02;
        }
        return amount * 0.4;
    }

    @Unique
    private static AttributeModifier sendims$withAmount(AttributeModifier modifier, double amount) {
        return new AttributeModifier(modifier.getId(), modifier.getName(), amount, modifier.getOperation());
    }
}
