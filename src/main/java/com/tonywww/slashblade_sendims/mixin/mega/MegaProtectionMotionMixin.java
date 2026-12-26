package com.tonywww.slashblade_sendims.mixin.mega;

import com.tonywww.slashblade_sendims.worldgen.mega.MegaProtection;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Only real movement can open a door. Direct setPos/absMoveTo outside these calls cannot. */
@Mixin(Entity.class)
public abstract class MegaProtectionMotionMixin {
    @Inject(method = "move", at = @At("HEAD"))
    private void sendims$beforeMove(MoverType type, Vec3 delta, CallbackInfo ci) {
        if ((Object) this instanceof ServerPlayer player) MegaProtection.motion(player, false);
    }

    @Inject(method = "move", at = @At("RETURN"))
    private void sendims$afterMove(MoverType type, Vec3 delta, CallbackInfo ci) {
        if ((Object) this instanceof ServerPlayer player) MegaProtection.motion(player, true);
    }

    // The one-argument overload positions a riding entity. Vanilla teleports use the
    // separate MoveFunction overload and are intentionally excluded.
    @Inject(method = "positionRider(Lnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"))
    private void sendims$beforeRide(Entity rider, CallbackInfo ci) {
        if (rider instanceof ServerPlayer player) MegaProtection.motion(player, false);
    }

    @Inject(method = "positionRider(Lnet/minecraft/world/entity/Entity;)V", at = @At("RETURN"))
    private void sendims$afterRide(Entity rider, CallbackInfo ci) {
        if (rider instanceof ServerPlayer player) MegaProtection.motion(player, true);
    }
}
