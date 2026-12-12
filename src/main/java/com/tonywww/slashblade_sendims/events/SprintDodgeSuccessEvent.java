package com.tonywww.slashblade_sendims.events;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.eventbus.api.Event;

/**
 * 特殊行动里第一次闪避成功。
 * <p>
 * 行动力返还、特殊行动冷却缩短、成功提示都结算完之后，在逻辑服务端主线程发布到
 * {@code MinecraftForge.EVENT_BUS}。每次特殊行动最多发布一次；瞬移收尾直接结束本次结算时不发布。
 * 不可取消：奖励已经发放，事件只是通知。说明见仓库 {@code docs/sprint_dodge_event.md}。
 */
public class SprintDodgeSuccessEvent extends Event {
    private final ServerPlayer player;
    private final Entity attacker;
    private final int apGained;
    private final int sprintCooldownAfter;

    public SprintDodgeSuccessEvent(ServerPlayer player, Entity attacker, int apGained, int sprintCooldownAfter) {
        this.player = player;
        this.attacker = attacker;
        this.apGained = apGained;
        this.sprintCooldownAfter = sprintCooldownAfter;
    }

    /** 闪避成功的玩家。 */
    public ServerPlayer getPlayer() {
        return player;
    }

    /** 被闪避的攻击来源，即拔刀剑 {@code Untouchable.doUntouchable} 的 {@code other}。 */
    public Entity getAttacker() {
        return attacker;
    }

    /** 这次实际加到马娘魂上的行动力；行动力已满时为 0。 */
    public int getApGained() {
        return apGained;
    }

    /** 缩短之后的特殊行动冷却（刻）。 */
    public int getSprintCooldownAfter() {
        return sprintCooldownAfter;
    }
}
