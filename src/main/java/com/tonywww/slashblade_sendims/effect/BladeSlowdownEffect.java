package com.tonywww.slashblade_sendims.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

public final class BladeSlowdownEffect extends MobEffect {
    public BladeSlowdownEffect() {
        super(MobEffectCategory.HARMFUL, 0x4D7E92);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, "899220c2-6250-4a7c-9664-6359bfe18c2d",
                -0.1D, AttributeModifier.Operation.MULTIPLY_TOTAL);
    }

    @Override
    public double getAttributeModifierValue(int amplifier, AttributeModifier modifier) {
        return Math.pow(0.9D, amplifier + 1) - 1.0D;
    }
}
