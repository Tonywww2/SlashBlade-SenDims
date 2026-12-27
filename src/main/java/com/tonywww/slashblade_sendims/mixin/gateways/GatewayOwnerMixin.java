package com.tonywww.slashblade_sendims.mixin.gateways;

import dev.shadowsoffire.gateways.entity.GatewayEntity;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "dev.shadowsoffire.gateways.entity.GatewayEntity", remap = false)
public abstract class GatewayOwnerMixin {
    // Gateways 4.2.6 calls getUUID on any tag with this name during hurt/death events.
    // Reject malformed owners before decoding, and leave valid owner resolution to Gateways.
    @Inject(method = "getOwner(Lnet/minecraft/world/entity/Entity;)Ldev/shadowsoffire/gateways/entity/GatewayEntity;",
            at = @At("HEAD"), cancellable = true, require = 1)
    private static void sendims$checkOwner(Entity entity, CallbackInfoReturnable<GatewayEntity> cir) {
        if (!entity.getPersistentData().hasUUID("gateways.owner")) cir.setReturnValue(null);
    }
}
