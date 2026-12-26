package com.tonywww.slashblade_sendims.mixin.confluence;

import mods.flammpfeil.slashblade.item.ItemSlashBlade;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 拔刀剑没有汇流价值，防止误卖给 NPC。
 * 拔刀剑本身没有标价，但抽到词缀时 Confluence 会按默认的 50 铜把价值写进物品。这里读取价值时一律当作没有标价：
 * 商人不收，提示里没有售价，已经有词缀的旧刀也一样；重铸按无标价物品的默认价收费。
 */
@Pseudo
@Mixin(targets = "org.confluence.mod.common.component.ValueComponent", remap = false)
public abstract class BladeValueMixin {
    @Inject(method = "getValueLong(Lnet/minecraft/world/item/ItemStack;IZ)J", at = @At("HEAD"), cancellable = true)
    private static void sendims$bladesHaveNoValue(ItemStack stack, int defaultValue, boolean prototype,
                                                  CallbackInfoReturnable<Long> cir) {
        if (stack.getItem() instanceof ItemSlashBlade) cir.setReturnValue((long) defaultValue * stack.getCount());
    }
}
