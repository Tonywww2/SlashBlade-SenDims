package com.tonywww.slashblade_sendims.mixin.mega;

import com.github.L_Ender.cataclysm.entity.AnimationMonster.BossMonsters.The_Harbinger_Entity;
import com.tonywww.slashblade_sendims.worldgen.mega.MegaCombat;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = The_Harbinger_Entity.class, remap = false)
public abstract class MegaBossHarbingerMixin {
    // These paths may bypass mobGriefing. The charge's melee attack remains in blockbreak().
    @Inject(method = {"destoryblock2", "destroyBlock"}, at = @At("HEAD"), cancellable = true)
    private void sdbf$keepHangar(CallbackInfo ci) {
        if (MegaCombat.marked((Entity) (Object) this)) ci.cancel();
    }
}
