package com.tonywww.slashblade_sendims.mixin.confluence;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.confluence.NightEdgeSwingRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 永夜刃的环斩渲染：特供模组放出的环不套 Confluence 给水平环设计的倾斜和镜像，改由 NightEdgeSwingRenderer 绘制。
 */
@Pseudo
@Mixin(targets = "org.confluence.mod.client.renderer.entity.projectile.sword.SwordProjectileRenderer", remap = false)
public abstract class NightEdgeRendererMixin {
    @Inject(method = "renderNightEdge", at = @At("HEAD"), cancellable = true, remap = false)
    private static void sendims$renderInSlashPlane(@Coerce Entity entity, float partialTick, PoseStack poseStack,
                                                   MultiBufferSource buffers, int light, CallbackInfo ci) {
        if (NightEdgeSwingRenderer.render(entity, partialTick, poseStack, buffers, light)) {
            ci.cancel();
        }
    }
}
