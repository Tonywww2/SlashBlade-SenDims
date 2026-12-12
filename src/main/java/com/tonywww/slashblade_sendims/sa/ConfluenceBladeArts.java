package com.tonywww.slashblade_sendims.sa;

import com.tonywww.slashblade_sendims.compat.confluence.ConfluenceSwordBridge;
import com.tonywww.slashblade_sendims.se.ConfluenceBladeBeams;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * 汇流系列拔刀剑（P9）的 4 个 SA：永夜斩、真·永夜斩、圣光裂斩、泰拉光刃。
 * 连招时间轴见 SBSDComboRegistry 的 CF_* 条目；这里是每一拍放出的东西，伤害按玩家攻击力 A 折算。
 */
public final class ConfluenceBladeArts {
    private ConfluenceBladeArts() {
    }

    /** 永夜斩、真·永夜斩：一道永夜刃环斩（Confluence 永夜刃的投射物），1.5A；roll 是环面的斩击角度。 */
    public static void nightSlash(LivingEntity entity, float roll) {
        if (entity instanceof ServerPlayer player) {
            ConfluenceSwordBridge.fireNightEdge(player, attack(player) * 1.5F, roll);
        }
    }

    /** 真·永夜斩的收尾：巨大的真永夜刃光束，3A，贯穿最多 8 个。 */
    public static void trueNightFinisher(LivingEntity entity) {
        if (entity instanceof ServerPlayer player) {
            ConfluenceBladeBeams.fire(player, ConfluenceBladeBeams.TRUE_NIGHT_FINISHER, attack(player) * 3.0F, 8);
        }
    }

    /** 圣光裂斩：一道断钢剑光束，1.5A，贯穿最多 5 个。 */
    public static void holyRend(LivingEntity entity) {
        if (entity instanceof ServerPlayer player) {
            ConfluenceBladeBeams.fire(player, ConfluenceBladeBeams.HOLY_REND, attack(player) * 1.5F, 5);
        }
    }

    /** 泰拉光刃：一道泰拉光束，1.2A，贯穿最多 3 个。 */
    public static void terraBeam(LivingEntity entity) {
        if (entity instanceof ServerPlayer player) {
            ConfluenceBladeBeams.fire(player, ConfluenceBladeBeams.TERRA_BEAM, attack(player) * 1.2F, 3);
        }
    }

    /** 泰拉光刃的最后一道：放大的泰拉光束，3A，贯穿最多 8 个。 */
    public static void terraBeamFinal(LivingEntity entity) {
        if (entity instanceof ServerPlayer player) {
            ConfluenceBladeBeams.fire(player, ConfluenceBladeBeams.TERRA_BEAM_FINAL, attack(player) * 3.0F, 8);
        }
    }

    private static float attack(ServerPlayer player) {
        return (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE);
    }
}
