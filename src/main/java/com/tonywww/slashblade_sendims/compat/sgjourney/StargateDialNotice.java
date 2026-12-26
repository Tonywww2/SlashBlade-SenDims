package com.tonywww.slashblade_sendims.compat.sgjourney;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.povstalec.sgjourney.api.stargate.Stargate;
import net.povstalec.sgjourney.common.sgjourney.StargateInfo;

/**
 * 在聊天栏告诉星门附近的玩家拨号的进展。
 * SGJourney 接通时没有文字，失败时只在 DHD 旁 5 格内显示 3 秒动作栏；没有 DHD 的星门什么都不显示。
 */
public final class StargateDialNotice {
    private static final double RANGE = 24.0;
    private static final String KEY = "message.slashblade_sendims.stargate.";

    private StargateDialNotice() {}

    /** 所拨恒星系还没有登记过星门。接下来的查找和建造会让服务器停顿，消息要在停顿之前发出。 */
    static void waking(Stargate dialing) {
        send(dialing.getLevel(), dialing.getPosition(), Component.translatable(KEY + "waking"));
    }

    public static void result(Level level, Vec3 center, StargateInfo.FeedbackMessage result) {
        StargateInfo.Feedback feedback = result.feedback();
        if (feedback.isConnectionEstablished()) {
            send(level, center, Component.translatable(KEY + "connected"));
        } else if (feedback == StargateInfo.Feedback.UNKNOWN_ERROR) {
            send(level, center, Component.translatable(KEY + "error"));
        } else if (feedback.isError()) {
            // plainCopy 去掉 SGJourney 给原因加的红色。
            send(level, center, Component.translatable(KEY + "failed", result.getMessageComponent().plainCopy()));
        }
    }

    private static void send(Level level, Vec3 center, Component text) {
        if (level == null || center == null) {
            return;
        }
        for (Player player : level.players()) {
            if (player.distanceToSqr(center) <= RANGE * RANGE) {
                player.displayClientMessage(text, false);
            }
        }
    }
}
