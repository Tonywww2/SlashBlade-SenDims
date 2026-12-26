package com.tonywww.slashblade_sendims.mixin.mega;

import com.tonywww.slashblade_sendims.worldgen.mega.MegaCombat;
import net.minecraft.world.entity.Entity;
import org.confluence.mod.common.entity.boss.BaseBoss;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = BaseBoss.class, remap = false)
public abstract class MegaBossConfluenceMixin {
    @Inject(method = {"maintainsEncounterChunkTicket", "shouldEnhanceMultiplayer", "shouldShowMessage"},
            at = @At("HEAD"), cancellable = true)
    private void sdbf$isolatedEncounter(CallbackInfoReturnable<Boolean> cir) {
        if (MegaCombat.marked((Entity) (Object) this)) cir.setReturnValue(false);
    }
}
