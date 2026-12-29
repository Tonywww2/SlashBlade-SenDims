package com.tonywww.slashblade_sendims.mixin.confluence;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tonywww.slashblade_sendims.compat.confluence.ConfluenceBossTime;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** 包括击杀服装商、召唤方块交互和蓄力，以及克苏鲁之眼和双子魔眼的目标、阶段检查。 */
@Pseudo
@Mixin(targets = {
        "org.confluence.mod.common.entity.npc.ClothierNPC",
        "org.confluence.mod.common.block.functional.BossConjuringBlock",
        "org.confluence.mod.common.block.functional.BossConjuringBlock$BEntity",
        "org.confluence.mod.common.entity.boss.EyeOfCthulhu",
        "org.confluence.mod.common.entity.boss.AbstractTwinEye"
}, remap = false)
public abstract class BossNightCheckMixin {
    @WrapOperation(method = {"onResidentDeath", "m_6227_", "serverTick", "shouldMaintainCombatTarget", "updateHealthPhase"},
            at = @At(value = "INVOKE", target = ConfluenceBossTime.IS_NIGHT), require = 1)
    private boolean sendims$allowBossAtAnyHour(LevelAccessor level, Operation<Boolean> original) {
        return ConfluenceBossTime.isTimeless(level) || original.call(level);
    }
}
