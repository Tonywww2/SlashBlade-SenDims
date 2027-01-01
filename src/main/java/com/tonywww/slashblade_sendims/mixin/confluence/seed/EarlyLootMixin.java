package com.tonywww.slashblade_sendims.mixin.confluence.seed;

import com.tonywww.slashblade_sendims.seed.EarlyInvasion;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Mob.class)
public abstract class EarlyLootMixin {
    @Inject(method = "getLootTable", at = @At("HEAD"), cancellable = true)
    private void sendims$nativeDrops(CallbackInfoReturnable<ResourceLocation> cir) {
        Mob mob = (Mob)(Object)this;
        if (EarlyInvasion.scout(mob)) cir.setReturnValue(EarlyInvasion.sourceLoot(mob));
    }
}
