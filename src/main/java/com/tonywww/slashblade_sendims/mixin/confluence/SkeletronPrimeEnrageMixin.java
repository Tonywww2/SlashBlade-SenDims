package com.tonywww.slashblade_sendims.mixin.confluence;

import com.tonywww.slashblade_sendims.compat.confluence.ConfluenceBossTime;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "org.confluence.mod.common.entity.boss.SkeletronPrime", remap = false)
public abstract class SkeletronPrimeEnrageMixin {
    @Shadow private boolean dayEnraged;

    // 汇流会保存 DayEnraged，并在每刻与白天判定取或。旧实体和跨维度实体都可能携带该标记。
    @Inject(method = "m_8119_", at = @At("HEAD"), require = 1)
    private void sendims$clearSavedDayEnrage(CallbackInfo ci) {
        if (dayEnraged && ConfluenceBossTime.isTimeless(((Entity) (Object) this).level())) {
            dayEnraged = false;
        }
    }
}
