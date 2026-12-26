package com.tonywww.slashblade_sendims.mixin.mega;

import com.tonywww.slashblade_sendims.worldgen.mega.MegaCombat;
import net.minecraft.world.entity.Entity;
import org.confluence.mod.common.entity.boss.QueenBee;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = QueenBee.class, remap = false)
public abstract class MegaBossQueenMixin {
    // A wax chamber can never satisfy the original underground jungle biome test.
    @Inject(method = "enrageStrength", at = @At("HEAD"), cancellable = true)
    private void sdbf$homeHive(CallbackInfoReturnable<Double> cir) {
        if (MegaCombat.marked((Entity) (Object) this)) cir.setReturnValue(0.0);
    }
}
