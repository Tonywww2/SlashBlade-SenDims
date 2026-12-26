package com.tonywww.slashblade_sendims.mixin.mega;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tonywww.slashblade_sendims.worldgen.mega.MegaCombat;
import com.tonywww.slashblade_sendims.worldgen.mega.MegaCombatHooks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ServerLevel.class, remap = false)
public abstract class MegaCombatTickMixin {
    // The project's MixinExtras processor does not generate refmap entries for WrapOperation.
    @WrapOperation(method = "m_8647_(Lnet/minecraft/world/entity/Entity;)V", remap = false, require = 1,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;m_8119_()V", remap = false))
    private void sdbf$guardTick(Entity entity, Operation<Void> tick) {
        if (MegaCombat.marked(entity)) MegaCombatHooks.tick(entity, () -> tick.call(entity));
        else tick.call(entity);
    }
}
