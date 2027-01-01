package com.tonywww.slashblade_sendims.mixin.confluence.seed;

import com.tonywww.slashblade_sendims.seed.EarlyInvasion;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;
import java.util.function.Consumer;

/** The dispenser goes straight to catchEntity, without a PlayerInteractEvent. */
@Pseudo
@Mixin(targets = "com.enderio.base.common.item.tool.SoulVialItem", remap = false)
public abstract class EarlyVialMixin {
    @Inject(method = "catchEntity", at = @At("HEAD"), cancellable = true)
    private static void sendims$skipScouts(ItemStack vial, LivingEntity entity, Consumer<Component> feedback,
                                            CallbackInfoReturnable<Optional<ItemStack>> cir) {
        if (EarlyInvasion.scout(entity)) cir.setReturnValue(Optional.empty());
    }
}
