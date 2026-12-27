package com.tonywww.slashblade_sendims.mixin.gateways;

import com.tonywww.slashblade_sendims.trial.AstralTrials;
import dev.shadowsoffire.gateways.entity.GatewayEntity;
import dev.shadowsoffire.gateways.gate.Wave;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Set;

@Pseudo
@Mixin(targets = "dev.shadowsoffire.gateways.entity.GatewayEntity", remap = false)
public abstract class AstralGatewayMixin {
    @Shadow @Final protected Set<LivingEntity> currentWaveEntities;

    // The per-gate choice is made after the previous kills. Never mutate a registry Wave.
    @Redirect(method = "startNextWave", at = @At(value = "INVOKE",
            target = "Ldev/shadowsoffire/gateways/entity/GatewayEntity;getCurrentWave()Ldev/shadowsoffire/gateways/gate/Wave;"), require = 1)
    private Wave sendims$inherit(GatewayEntity gate) {
        return AstralTrials.withSupport(gate, gate.getCurrentWave());
    }

    // This call runs on the server only, after GatewayEntity has restored its saved entity IDs.
    @Inject(method = {"tick", "m_8119_"}, at = @At(value = "INVOKE", ordinal = 0,
            target = "Ldev/shadowsoffire/gateways/entity/GatewayEntity;isWaveActive()Z"), require = 1, allow = 1, cancellable = true)
    private void sendims$trials(CallbackInfo ci) {
        GatewayEntity gate = (GatewayEntity) (Object) this;
        if (gate.isWaveActive() && !AstralTrials.tick(gate, currentWaveEntities)) ci.cancel();
    }
}
