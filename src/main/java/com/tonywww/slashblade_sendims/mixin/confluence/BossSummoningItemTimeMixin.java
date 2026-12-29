package com.tonywww.slashblade_sendims.mixin.confluence;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tonywww.slashblade_sendims.compat.confluence.ConfluenceBossTime;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** 可疑眼球只放行夜间检查，保留召唤物的其他判定。 */
@Pseudo
@Mixin(targets = "org.confluence.mod.common.init.item.ConsumableItems", remap = false)
public abstract class BossSummoningItemTimeMixin {
    @WrapOperation(method = "lambda$static$59", require = 1,
            at = @At(value = "INVOKE", target = ConfluenceBossTime.IS_NIGHT))
    private static boolean sendims$allowEyeSummon(LevelAccessor level, Operation<Boolean> original) {
        return ConfluenceBossTime.isTimeless(level) || original.call(level);
    }
}
