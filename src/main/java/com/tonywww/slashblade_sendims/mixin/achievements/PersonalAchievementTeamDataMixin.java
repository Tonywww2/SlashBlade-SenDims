package com.tonywww.slashblade_sendims.mixin.achievements;

import com.tonywww.slashblade_sendims.client.achievement.PersonalAchievementView;
import dev.ftb.mods.ftbquests.quest.QuestObject;
import dev.ftb.mods.ftbquests.quest.TeamData;
import java.util.Date;
import java.util.Optional;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = TeamData.class, remap = false)
public abstract class PersonalAchievementTeamDataMixin {
    @Inject(method = "getProgress(J)J", at = @At("HEAD"), cancellable = true)
    private void sendims$personalTaskProgress(long id, CallbackInfoReturnable<Long> cir) {
        var status = PersonalAchievementView.status((TeamData) (Object) this, id);
        if (status != null) {
            cir.setReturnValue(status.earned() ? 1L : 0L);
        }
    }

    @Inject(method = "isCompleted", at = @At("HEAD"), cancellable = true)
    private void sendims$personalCompletion(QuestObject object, CallbackInfoReturnable<Boolean> cir) {
        var status = PersonalAchievementView.status((TeamData) (Object) this, object.getId());
        if (status != null) {
            cir.setReturnValue(status.earned());
        }
    }

    // FTB only shows the percentage in the quest tooltip for started quests.
    @Inject(method = "isStarted", at = @At("HEAD"), cancellable = true)
    private void sendims$routeStarted(QuestObject object, CallbackInfoReturnable<Boolean> cir) {
        var status = PersonalAchievementView.status((TeamData) (Object) this, object.getId());
        if (status != null && status.route() != null && status.route().completed() > 0) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "getRelativeProgress", at = @At("HEAD"), cancellable = true)
    private void sendims$personalRelativeProgress(QuestObject object, CallbackInfoReturnable<Integer> cir) {
        var status = PersonalAchievementView.status((TeamData) (Object) this, object.getId());
        if (status != null) {
            cir.setReturnValue(status.percentage());
        }
    }

    @Inject(method = "getCompletedTime", at = @At("HEAD"), cancellable = true)
    private void sendims$personalCompletionTime(long id, CallbackInfoReturnable<Optional<Date>> cir) {
        var status = PersonalAchievementView.status((TeamData) (Object) this, id);
        if (status != null) {
            cir.setReturnValue(status.earned() ? Optional.of(new Date(status.earnedAt())) : Optional.empty());
        }
    }
}
