package com.tonywww.slashblade_sendims.mixin.achievements;

import com.tonywww.slashblade_sendims.api.achievement.AchievementObservations;
import java.util.List;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.tonywww.elder_bosses.boss.malenia.MaleniaEntity", remap = false)
public abstract class MaleniaVictoryMixin {
    @Shadow private DamageSource defeatDamageSource;

    @Inject(method = "transitionAfterDefeat", at = @At("TAIL"))
    private void sendims$reportVictory(CallbackInfo ci) {
        AchievementObservations.bossDefeated((LivingEntity) (Object) this, defeatDamageSource, List.of());
    }
}
