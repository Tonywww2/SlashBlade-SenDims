package com.tonywww.slashblade_sendims.mixin.slashblade;

import mods.flammpfeil.slashblade.capability.slashblade.SlashBladeState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * 重锋 1.9.65 及之前会把损耗值限制在 0 以上；1.9.67 起允许负数，并把负数当成不可损坏，
 * 同步和存档时写成耐久上限 0。噬魂之鄂、魔力修复等特效会写入负数，刀的耐久上限就此丢失。
 * 这里恢复下限。真正不可损坏的刀由耐久上限 0 或 Unbreakable 标签判断，不受影响。
 */
@Mixin(value = SlashBladeState.class, remap = false)
public abstract class SlashBladeStateMixin {
    @ModifyVariable(method = "setDamage(I)V", at = @At("HEAD"), argsOnly = true)
    private int sendims$clampDamage(int damage) {
        return Math.max(0, damage);
    }
}
