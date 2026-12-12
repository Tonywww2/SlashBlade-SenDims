package com.tonywww.slashblade_sendims.mixin.achievements;

import com.tonywww.slashblade_sendims.api.achievement.AchievementObservations;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.tonywww.elder_bosses.boss.promisedconsort.PromisedConsortEntity", remap = false)
public abstract class PromisedConsortVictoryMixin {
    @Shadow private DamageSource defeatDamageSource;

    @Shadow private List<ServerPlayer> activeParticipants() {
        throw new AssertionError();
    }

    @Unique private List<UUID> sendims$defeatParticipants = List.of();

    @Inject(method = "finishDefeat", at = @At("HEAD"))
    private void sendims$captureParticipants(CallbackInfo ci) {
        LivingEntity boss = (LivingEntity) (Object) this;
        if (!boss.level().isClientSide()) {
            sendims$defeatParticipants = activeParticipants().stream().map(ServerPlayer::getUUID).toList();
        }
    }

    @Inject(method = "finishDefeat", at = @At("TAIL"))
    private void sendims$reportVictory(CallbackInfo ci) {
        AchievementObservations.bossDefeated((LivingEntity) (Object) this, defeatDamageSource, sendims$defeatParticipants);
        sendims$defeatParticipants = List.of();
    }
}
