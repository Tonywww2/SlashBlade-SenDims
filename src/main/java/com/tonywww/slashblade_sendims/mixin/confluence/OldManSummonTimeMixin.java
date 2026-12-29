package com.tonywww.slashblade_sendims.mixin.confluence;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tonywww.slashblade_sendims.compat.confluence.ConfluenceBossTime;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** 老人的“诅咒”按钮和服务端召唤都会走这里，汇流直接读取世界时间。 */
@Pseudo
@Mixin(targets = "org.confluence.mod.common.entity.npc.OldManNPC", remap = false)
public abstract class OldManSummonTimeMixin {
    @WrapOperation(method = "canSummonSkeletron", require = 1,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;m_8044_()J"))
    private long sendims$allowCurseAtAnyHour(Level level, Operation<Long> original) {
        return ConfluenceBossTime.isTimeless(level) ? 18000L : original.call(level);
    }
}
