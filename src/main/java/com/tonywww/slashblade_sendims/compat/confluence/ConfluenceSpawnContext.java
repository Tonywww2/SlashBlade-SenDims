package com.tonywww.slashblade_sendims.compat.confluence;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * 记录当前线程正在进行的刷怪位置检查是否发生在主包维度（主世界、下界以外）。
 * Confluence 的刷怪条件按主世界的固定 y 高度带判断（洞穴 -64～0、地下 0～40、地表 40～260、太空 260 以上），
 * 在深境、暮色森林、深园等维度里会把大部分怪挡掉；检查期间由 {@code OverworldUtilsMixin} 读取这里的标记放行高度带。
 * 区块生成线程也会做刷怪检查，所以用 ThreadLocal。
 */
public final class ConfluenceSpawnContext {
    private static final ThreadLocal<Boolean> RELAX_HEIGHT_BANDS = ThreadLocal.withInitial(() -> Boolean.FALSE);

    private ConfluenceSpawnContext() {
    }

    public static void enter(ServerLevelAccessor level) {
        RELAX_HEIGHT_BANDS.set(isPackDimension(level) ? Boolean.TRUE : Boolean.FALSE);
    }

    public static void exit() {
        RELAX_HEIGHT_BANDS.set(Boolean.FALSE);
    }

    public static boolean relaxHeightBands() {
        return RELAX_HEIGHT_BANDS.get();
    }

    private static boolean isPackDimension(ServerLevelAccessor level) {
        ResourceKey<Level> dimension = level.getLevel().dimension();
        return dimension != Level.OVERWORLD && dimension != Level.NETHER;
    }
}
