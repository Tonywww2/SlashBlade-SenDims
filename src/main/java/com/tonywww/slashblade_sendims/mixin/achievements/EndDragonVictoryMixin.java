package com.tonywww.slashblade_sendims.mixin.achievements;

import com.tonywww.slashblade_sendims.api.achievement.AchievementObservations;
import java.util.List;
import java.util.UUID;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.dimension.end.EndDragonFight;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EndDragonFight.class)
public abstract class EndDragonVictoryMixin {
    @Shadow private UUID dragonUUID;

    @Inject(method = "setDragonKilled", at = @At("TAIL"))
    private void sendims$reportVictory(EnderDragon dragon, CallbackInfo ci) {
        if (dragon.getUUID().equals(dragonUUID)) {
            AchievementObservations.bossDefeated(dragon, null, List.of());
        }
    }
}
