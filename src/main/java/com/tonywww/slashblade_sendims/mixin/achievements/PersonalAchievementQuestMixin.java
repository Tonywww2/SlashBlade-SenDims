package com.tonywww.slashblade_sendims.mixin.achievements;

import com.tonywww.slashblade_sendims.client.achievement.PersonalAchievementView;
import dev.ftb.mods.ftbquests.quest.Quest;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Quest.class, remap = false)
public abstract class PersonalAchievementQuestMixin {
    // FTB uses the subtitle both on the chapter map and above every description page.
    @Inject(method = "getSubtitle", at = @At("RETURN"), cancellable = true)
    private void sendims$routeSummary(CallbackInfoReturnable<Component> cir) {
        Quest quest = (Quest) (Object) this;
        if (quest.getQuestFile().isServerSide()) return;
        var status = PersonalAchievementView.status(quest.getId());
        if (status != null && status.route() != null) {
            cir.setReturnValue(status.route().summary());
        }
    }

    @Inject(method = "getDescription", at = @At("RETURN"), cancellable = true)
    private void sendims$personalDetails(CallbackInfoReturnable<List<Component>> cir) {
        Quest quest = (Quest) (Object) this;
        if (quest.getQuestFile().isServerSide()) {
            return;
        }
        var status = PersonalAchievementView.status(quest.getId());
        if (status == null) {
            return;
        }
        List<Component> text = new ArrayList<>(cir.getReturnValue());
        if (text.isEmpty() || !text.get(0).getString().equals("正在读取个人成就…")) {
            return;
        }
        if (status.route() != null) {
            status.route().describe(text);
            cir.setReturnValue(text);
            return;
        }
        var line = Component.literal(status.earned() ? "已达成" : "尚未达成")
                .withStyle(status.earned() ? ChatFormatting.GREEN : ChatFormatting.GRAY);
        if (!status.detail().isEmpty()) {
            line.append(Component.literal(" · " + status.detail()).withStyle(ChatFormatting.AQUA));
        }
        // Keep FTB's description indices aligned with the published task description.
        text.set(0, line);
        cir.setReturnValue(text);
    }
}
