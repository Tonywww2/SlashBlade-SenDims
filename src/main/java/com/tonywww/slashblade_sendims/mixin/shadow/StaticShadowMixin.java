package com.tonywww.slashblade_sendims.mixin.shadow;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.performance.StaticShadowCache;
import net.irisshaders.iris.Iris;
import net.irisshaders.iris.gui.option.IrisVideoSettings;
import net.irisshaders.iris.shadows.ShadowRenderTargets;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.MultiBufferSource;
import org.joml.Matrix4f;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.shadows.ShadowRenderer", remap = false)
abstract class StaticShadowMixin {
    @Shadow public static Vector3d MODELVIEW_CAMERA;
    @Shadow public static Matrix4f PROJECTION;
    @Shadow @Final private ShadowRenderTargets targets;
    @Shadow @Final private boolean shouldRenderBlockEntities;
    @Unique private final StaticShadowCache sdbf$cache = new StaticShadowCache();

    @Unique private static final String SDBF_VIEW =
            "Lnet/irisshaders/iris/shadows/ShadowRenderer;createShadowModelView(FF)Lcom/mojang/blaze3d/vertex/PoseStack;";

    @ModifyExpressionValue(method = "captureMatrices()V", at = @At(value = "INVOKE", target = SDBF_VIEW), require = 0)
    private PoseStack sdbf$captureAnchor(PoseStack view) {
        String pack = Iris.getCurrentPackName();
        boolean known = "Tricked Shaders_sdbf_r2.zip".equals(pack) || "photon_v1.4_sdbf.zip".equals(pack);
        sdbf$cache.prepare(view, MODELVIEW_CAMERA, targets.getResolution(),
                IrisVideoSettings.getOverriddenShadowDistance(IrisVideoSettings.shadowDistance),
                shouldRenderBlockEntities && known);
        return view;
    }

    @ModifyExpressionValue(method = "renderShadows", at = @At(value = "INVOKE", target = SDBF_VIEW), require = 0)
    private PoseStack sdbf$drawAnchor(PoseStack view) {
        sdbf$cache.apply(view, MODELVIEW_CAMERA);
        return view;
    }

    @WrapOperation(method = "renderShadows", at = @At(value = "INVOKE",
            target = "Lnet/irisshaders/iris/shadows/ShadowRenderingState;renderBlockEntities(Lnet/irisshaders/iris/shadows/ShadowRenderer;Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/Camera;DDDFZZ)I"), require = 0)
    private int sdbf$blockShadows(@Coerce Object renderer, MultiBufferSource.BufferSource buffers,
                                  PoseStack view, Camera camera, double x, double y, double z, float partial,
                                  boolean frustum, boolean lightsOnly, Operation<Integer> original) {
        boolean cache = !lightsOnly && !targets.isFlipped(0) && sdbf$cache.start(buffers, view, PROJECTION);
        try {
            int count = original.call(renderer, buffers, view, camera, x, y, z, partial, frustum, lightsOnly);
            if (cache) {
                var target = targets.getDepthSourceFb();
                sdbf$cache.finish(view, x, y, z, partial, target.getId(), target.getColorAttachment(0),
                        targets.getDepthTexture().getTextureId());
            }
            return count;
        } finally {
            if (cache) sdbf$cache.end();
        }
    }

    @Inject(method = "addDebugText(Ljava/util/List;)V", at = @At("RETURN"), require = 0)
    private void sdbf$shadowStatistics(java.util.List<String> messages, CallbackInfo ci) {
        String line = sdbf$cache.diagnostics();
        if (line != null) messages.add(line);
    }

    @Inject(method = "destroy()V", at = @At("HEAD"), require = 0)
    private void sdbf$releaseLayer(CallbackInfo ci) {
        sdbf$cache.close();
    }
}
