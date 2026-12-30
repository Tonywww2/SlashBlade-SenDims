package com.tonywww.slashblade_sendims.mixin.confluence;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tonywww.slashblade_sendims.compat.confluence.ConfluenceBossTime;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** 屏蔽天亮退场、白天狂暴和世纪之花的日照行为，不改变脱战、血量阶段或寻路规则。 */
@Pseudo
@Mixin(targets = {
        "org.confluence.mod.common.entity.boss.EyeOfCthulhu",
        "org.confluence.mod.common.entity.boss.AbstractTwinEye",
        "org.confluence.mod.common.entity.boss.Skeletron",
        "org.confluence.mod.common.entity.boss.TheDestroyer",
        "org.confluence.mod.common.entity.boss.SkeletronPrime",
        "org.confluence.mod.common.entity.boss.Plantera"
}, remap = false)
public abstract class BossDayCheckMixin {
    @WrapOperation(method = {"m_8119_", "updateHealthPhase", "recover", "seekSunlight"},
            at = @At(value = "INVOKE", target = ConfluenceBossTime.IS_DAY), require = 1)
    private boolean sendims$skipDaytimeBehavior(LevelAccessor level, Operation<Boolean> original) {
        return !ConfluenceBossTime.isTimeless(level) && original.call(level);
    }
}
