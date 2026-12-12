package com.tonywww.slashblade_sendims.mixin.confluence;

import com.tonywww.slashblade_sendims.compat.confluence.NightEdgeSwing;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 永夜刃的环斩：Confluence 每刻摆好位置和朝向之后，特供模组放出的环改为跟随拔刀剑的挥砍角度（见 NightEdgeSwing）。
 * 下一刻的伤害判定和客户端拖尾都用这里写入的位置和朝向。
 */
@Pseudo
@Mixin(targets = "org.confluence.mod.common.entity.projectile.sword.NightEdgeProjectile", remap = false)
public abstract class NightEdgeProjectileMixin {
    @Inject(method = "m_8119_", at = @At("TAIL"), remap = false)
    private void sendims$followSlash(CallbackInfo ci) {
        NightEdgeSwing.afterTick((Entity) (Object) this);
    }
}
