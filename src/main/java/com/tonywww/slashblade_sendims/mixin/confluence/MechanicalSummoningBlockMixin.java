package com.tonywww.slashblade_sendims.mixin.confluence;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tonywww.slashblade_sendims.compat.confluence.ConfluenceBossDimensions;
import com.tonywww.slashblade_sendims.compat.confluence.ConfluenceBossTime;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** 夜间检查同时覆盖创造模式直接召唤和方块蓄力。旧存档、搬运及自动放置的装置也只能在深二启动。 */
@Pseudo
@Mixin(targets = {
        "org.confluence.mod.common.block.functional.BossConjuringBlock",
        "org.confluence.mod.common.block.functional.BossConjuringBlock$BEntity"
}, remap = false)
public abstract class MechanicalSummoningBlockMixin {
    @WrapOperation(method = {"m_6227_", "serverTick"}, require = 1,
            at = @At(value = "INVOKE", target = ConfluenceBossTime.IS_NIGHT))
    private boolean sendims$onlyInDeepTwo(LevelAccessor level, Operation<Boolean> original) {
        return level instanceof Level world && world.dimension() == ConfluenceBossDimensions.DEEP_TWO;
    }
}
