package com.tonywww.slashblade_sendims.astralgem;

import com.tonywww.deeprealm4th.astral.FillerContext;
import com.tonywww.deeprealm4th.astral.node.PlayerStateSnapshot;
import net.minecraft.world.entity.player.Player;

/** 公式用到的玩家与环境状态。一轮结算共用一份。 */
public final class GemState {
    static final String ATTACK = "minecraft:generic.attack_damage";
    /** 客户端自己拿不到的两项，由 GemStatePacket 同步。 */
    public static boolean clientNight;
    public static double clientAttack;

    private final Player player;
    private final PlayerStateSnapshot state;

    private GemState(FillerContext context) {
        player = context.player();
        state = context.state();
    }

    static GemState of(FillerContext context) {
        GemState state = (GemState) context.roundMemoGet("sdbf:state");
        if (state == null) context.roundMemoPut("sdbf:state", state = new GemState(context));
        return state;
    }

    /** 以主世界时间为准，其他维度也一样。 */
    public static boolean night(Player player) {
        if (player.getServer() == null) return clientNight;
        long time = player.getServer().overworld().getDayTime() % 24000;
        return time >= 13000 && time < 23000;
    }

    boolean night() {
        return night(player);
    }

    double attribute(String id) {
        if (player.level().isClientSide && id.equals(ATTACK)) return clientAttack;
        double value = state.attribute(id);
        return Double.isFinite(value) ? value : 0;
    }

    int level() {
        return state.experienceLevel();
    }

    double experience() {
        return state.experienceProgress();
    }

    double health() {
        return state.healthRatio();
    }

    double food() {
        return state.food() / 20.0;
    }

    boolean onGround() {
        return state.onGround();
    }

    boolean crouching() {
        return state.crouching();
    }

    boolean raining() {
        return state.raining();
    }

    boolean thundering() {
        return state.thundering();
    }

    boolean damageable() {
        return state.mainHandDamageable();
    }

    double durability() {
        return state.mainHandRemaining();
    }

    /** 按整秒计，周期类加成每秒变一次，不会每次结算都改写容器数据。 */
    long seconds() {
        return state.gameTime() / 20;
    }
}
