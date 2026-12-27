package com.tonywww.slashblade_sendims.mixin.confluence;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import org.confluence.mod.common.entity.monster.difficulty.CreatureDifficultyRules;
import org.confluence.mod.common.entity.monster.difficulty.CreatureDifficultyScaling;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

@Mixin(value = CreatureDifficultyScaling.class, remap = false)
public abstract class CreatureDifficultyScalingMixin {
    // EXPERT has unit multipliers. Run the original apply() to clean up saved attack/HP
    // modifiers, and use the same baseline for projectiles and multipart entities.
    @ModifyReturnValue(method = "difficulty", at = @At("RETURN"))
    private static CreatureDifficultyRules.Difficulty sendims$capStatDifficulty(CreatureDifficultyRules.Difficulty value) {
        if (value == CreatureDifficultyRules.Difficulty.MASTER || value == CreatureDifficultyRules.Difficulty.LEGENDARY)
            return CreatureDifficultyRules.Difficulty.EXPERT;
        return value;
    }

    // Even EXPERT clamps zero penetration up to one. In hard worlds remove only the
    // two difficulty offsets by their own UUIDs, leaving gear and intrinsic stats intact.
    @Inject(method = "offset", at = @At("HEAD"), cancellable = true)
    private static void sendims$skipHardOffsets(LivingEntity mob, Attribute attribute, UUID id,
                                                CreatureDifficultyRules.Difficulty difficulty,
                                                boolean penetration, CallbackInfo ci) {
        if (mob.level().getDifficulty() != Difficulty.HARD) return;
        var instance = mob.getAttribute(attribute);
        if (instance != null && instance.getModifier(id) != null) instance.removeModifier(id);
        ci.cancel();
    }
}
