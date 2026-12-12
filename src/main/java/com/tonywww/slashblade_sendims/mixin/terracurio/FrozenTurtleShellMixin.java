package com.tonywww.slashblade_sendims.mixin.terracurio;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Frozen Turtle Shell / Frozen Shield: damage taken below 50% health ×0.75 (25% reduction) → ×0.95 (5% reduction).
 * TerraCurio 1.3.x applies it in {@code TCUtils.applyFrozenTurtleShell}, after armor and magic absorption.
 */
@Pseudo
@Mixin(targets = "org.confluence.terra_curio.util.TCUtils", remap = false)
public abstract class FrozenTurtleShellMixin {
    private static final float DAMAGE_TAKEN_MULTIPLIER = 0.95F;

    @ModifyConstant(method = "applyFrozenTurtleShell(Lnet/minecraft/world/entity/LivingEntity;F)F",
            constant = @Constant(floatValue = 0.75F), remap = false)
    private static float sendims$damageTakenMultiplier(float original) {
        return DAMAGE_TAKEN_MULTIPLIER;
    }
}
