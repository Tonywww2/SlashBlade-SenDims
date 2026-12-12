package com.tonywww.slashblade_sendims.mixin.confluence;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.function.Predicate;

/**
 * 可疑眼球和克苏鲁之眼在没有天空光照的维度（深境各层这类）里一律当作夜晚：随时能召唤，召唤后不会因为白天而离开。
 * 这类维度没有自己的时间，汇流按主世界的时间判断昼夜。其他召唤物、主世界和其他有天空的维度不受影响。
 * 两个目标类各用到其中一部分注入：召唤物类只有召唤条件，克苏鲁之眼只有两处昼夜判断，所以注入都写 require = 0。
 */
@Pseudo
@Mixin(targets = {"org.confluence.mod.common.item.common.BossSummoningItem",
        "org.confluence.mod.common.entity.boss.EyeOfCthulhu"}, remap = false)
public abstract class EyeOfCthulhuNightMixin {
    private static final ResourceLocation SUSPICIOUS_LOOKING_EYE = new ResourceLocation("confluence", "suspicious_looking_eye");
    private static final String DATE_UTILS = "org.confluence.lib.util.LibDateUtils";
    private static MethodHandle sendims$isNight;
    private static MethodHandle sendims$isDay;

    /** 召唤物的使用条件。可疑眼球在没有天空光照的维度里直接通过，其余照旧。 */
    @Redirect(method = "m_7203_", at = @At(value = "INVOKE", target = "Ljava/util/function/Predicate;test(Ljava/lang/Object;)Z"),
            require = 0, remap = false)
    private boolean sendims$summonUnderground(Predicate<Object> condition, Object target) {
        if (target instanceof Player player && !player.level().dimensionType().hasSkyLight()
                && (Object) this instanceof Item item && SUSPICIOUS_LOOKING_EYE.equals(ForgeRegistries.ITEMS.getKey(item))) {
            return true;
        }
        return condition.test(target);
    }

    /** 克苏鲁之眼是否保持战斗目标（原为夜晚）。 */
    @Redirect(method = "shouldMaintainCombatTarget",
            at = @At(value = "INVOKE", target = "Lorg/confluence/lib/util/LibDateUtils;isNight(Lnet/minecraft/world/level/LevelAccessor;)Z"),
            require = 0, remap = false)
    private boolean sendims$nightUnderground(LevelAccessor level) {
        return !level.dimensionType().hasSkyLight() || sendims$call(true, level);
    }

    /** 克苏鲁之眼每刻检查是否白天，白天就离开。 */
    @Redirect(method = "m_8119_",
            at = @At(value = "INVOKE", target = "Lorg/confluence/lib/util/LibDateUtils;isDay(Lnet/minecraft/world/level/LevelAccessor;)Z"),
            require = 0, remap = false)
    private boolean sendims$dayUnderground(LevelAccessor level) {
        return level.dimensionType().hasSkyLight() && sendims$call(false, level);
    }

    /** 调用汇流原来的昼夜判断。特供模组不编译依赖汇流，所以按类名查找。 */
    private static boolean sendims$call(boolean night, LevelAccessor level) {
        try {
            MethodHandle handle = night ? sendims$isNight : sendims$isDay;
            if (handle == null) {
                handle = MethodHandles.publicLookup().findStatic(Class.forName(DATE_UTILS), night ? "isNight" : "isDay",
                        MethodType.methodType(boolean.class, LevelAccessor.class));
                if (night) sendims$isNight = handle;
                else sendims$isDay = handle;
            }
            return (boolean) handle.invokeExact(level);
        } catch (Throwable error) {
            throw new IllegalStateException("Cannot call Confluence LibDateUtils", error);
        }
    }
}
