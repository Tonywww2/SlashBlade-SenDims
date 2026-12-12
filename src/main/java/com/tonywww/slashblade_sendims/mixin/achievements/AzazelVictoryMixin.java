package com.tonywww.slashblade_sendims.mixin.achievements;

import com.benji.netherman.entity.AzazelEntity;
import com.tonywww.slashblade_sendims.api.achievement.AchievementObservations;
import java.util.List;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = AzazelEntity.class, remap = false)
public abstract class AzazelVictoryMixin {
    // The death cinematic awards its loot and discards Azazel without invoking LivingEntity.die.
    @Inject(method = "m_8119_",
            slice = @Slice(from = @At(value = "CONSTANT", args = "stringValue=chests/azazel_barrel")),
            at = @At(value = "FIELD", target = "Lcom/benji/netherman/entity/AzazelEntity;bossEvent:Lnet/minecraft/server/level/ServerBossEvent;",
                    opcode = Opcodes.GETFIELD, ordinal = 0))
    private void sendims$reportVictory(CallbackInfo ci) {
        AchievementObservations.bossDefeated((AzazelEntity) (Object) this, null, List.of());
    }
}
