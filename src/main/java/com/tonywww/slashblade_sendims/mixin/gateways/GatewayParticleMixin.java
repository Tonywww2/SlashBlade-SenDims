package com.tonywww.slashblade_sendims.mixin.gateways;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "dev.shadowsoffire.gateways.client.GatewayParticle", remap = false)
public abstract class GatewayParticleMixin extends TextureSheetParticle {
    @Shadow @Final private static ParticleRenderType RENDER_TYPE;

    protected GatewayParticleMixin(ClientLevel level, double x, double y, double z) {
        super(level, x, y, z);
    }

    @Inject(method = {"render", "m_5744_"}, at = @At("HEAD"), cancellable = true, require = 0, allow = 1)
    private void sdbf$renderColoredParticle(VertexConsumer vertices, Camera camera, float partialTick, CallbackInfo ci) {
        if (vertices instanceof BufferBuilder || !vertices.getClass().getName().equals(
                "org.mesdag.opallight.light.render.ColoredLightBufferSource$ColoredVertexConsumer")) return;

        // Gateways 4.2.6 opens and closes a batch per particle. Only begin needs
        // the raw builder. Keep OpalLight's wrapper for the actual vertex colors.
        Tesselator tessellator = Tesselator.getInstance();
        RENDER_TYPE.begin(tessellator.getBuilder(), null);
        super.render(vertices, camera, partialTick);
        RENDER_TYPE.end(tessellator);
        ci.cancel();
    }
}
