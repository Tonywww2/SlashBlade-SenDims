package com.tonywww.slashblade_sendims.mixin.sjap_adder;

import com.dinzeer.sjapadder.sa.DarkCut;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * 极神威「诺克特」·暗轮破斩：原版对周围每个目标叠 3 道次元斩（每道伤害随刀身基础攻击放大），
 * 基础攻击 102 时每个目标约 24.5 倍；改为叠 2 道，约 16.3 倍。
 * 普通暗咒斩走 summonJudgementCut，不受影响。
 */
@Mixin(value = DarkCut.class, remap = false)
public class DarkCutMixin {

    @ModifyConstant(method = "summonJudgementCutEX", constant = @Constant(intValue = 3), require = 1, allow = 1, remap = false)
    private static int sendims$cutsPerTarget(int original) {
        return 2;
    }
}
