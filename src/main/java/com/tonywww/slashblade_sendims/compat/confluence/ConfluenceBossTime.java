package com.tonywww.slashblade_sendims.compat.confluence;

import net.minecraft.world.level.LevelAccessor;

/** 只供汇流首领的召唤和战斗使用，世界事件、NPC 作息等仍按原来的时钟运行。 */
public final class ConfluenceBossTime {
    private static final String DATE = "Lorg/confluence/lib/util/LibDateUtils;";
    private static final String CHECK = "(Lnet/minecraft/world/level/LevelAccessor;)Z";
    public static final String IS_NIGHT = DATE + "isNight" + CHECK;
    public static final String IS_DAY = DATE + "isDay" + CHECK;

    private ConfluenceBossTime() {}

    public static boolean isTimeless(LevelAccessor level) {
        // 深境一层没有天空光，二层有天空光但时间固定。主世界暂停时间不改变维度类型。
        var type = level.dimensionType();
        return !type.hasSkyLight() || type.hasFixedTime();
    }
}
