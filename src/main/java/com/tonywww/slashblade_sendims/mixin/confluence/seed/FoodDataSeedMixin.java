package com.tonywww.slashblade_sendims.mixin.confluence.seed;

import net.minecraft.world.food.FoodData;
import org.confluence.mod.common.init.ModSecretSeeds;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(FoodData.class)
public abstract class FoodDataSeedMixin {
    // Confluence doubles this same argument at HEAD on both sides. 2 * 0.75 = 1.5.
    @ModifyVariable(method = "addExhaustion", at = @At("HEAD"), argsOnly = true)
    private float sendims$adjustConstantExhaustion(float exhaustion) {
        return ModSecretSeeds.THE_CONSTANT.match() ? exhaustion * .75F : exhaustion;
    }
}
