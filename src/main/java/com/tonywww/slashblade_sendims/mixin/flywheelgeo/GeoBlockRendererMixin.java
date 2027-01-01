package com.tonywww.slashblade_sendims.mixin.flywheelgeo;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tonywww.slashblade_sendims.client.flywheel.geo.GeoBatch;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.renderer.GeoBlockRenderer;
import software.bernie.geckolib.renderer.GeoRenderer;

@Mixin(value = GeoBlockRenderer.class, remap = false)
public abstract class GeoBlockRendererMixin<T extends BlockEntity & GeoAnimatable> implements GeoRenderer<T> {
    @Unique private GeoBone sdbf$pendingBone;
    @Unique private RenderType sdbf$pendingLayer;

    // The typed overload delegates to GeoRenderer after updating the tracked world/local matrices.
    // Its first cube call consumes this token before any layer or child can recurse.
    @Inject(method = "renderRecursively(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/level/block/entity/BlockEntity;Lsoftware/bernie/geckolib/cache/object/GeoBone;Lnet/minecraft/client/renderer/RenderType;Lnet/minecraft/client/renderer/MultiBufferSource;Lcom/mojang/blaze3d/vertex/VertexConsumer;ZFIIFFFF)V",
            at = @At("HEAD"), require = 0)
    private void sdbf$prepareBone(PoseStack pose, BlockEntity be, GeoBone bone, RenderType layer,
                                  MultiBufferSource buffers, VertexConsumer out, boolean rerender, float tick,
                                  int light, int overlay, float r, float g, float b, float a, CallbackInfo ci) {
        if (!RenderSystem.isOnRenderThread()) return;
        sdbf$pendingBone = !rerender && !bone.isHidden() && !bone.getCubes().isEmpty()
                && GeoBatch.accepts(be, getClass(), pose, buffers, out) ? bone : null;
        sdbf$pendingLayer = sdbf$pendingBone == null ? null : layer;
    }

    // GeoBlockRenderer 4.8.6 inherits this default method. Keep the rest of the recursion untouched.
    @Override
    public void renderCubesOfBone(PoseStack pose, GeoBone bone, VertexConsumer out, int light, int overlay,
                                  float r, float g, float b, float a) {
        if (sdbf$pendingBone == bone && RenderSystem.isOnRenderThread()) {
            sdbf$pendingBone = null;
            RenderType layer = sdbf$pendingLayer;
            sdbf$pendingLayer = null;
            if (GeoBatch.submit(this, bone, layer, pose, light, overlay, r, g, b, a)) return;
        }
        GeoRenderer.super.renderCubesOfBone(pose, bone, out, light, overlay, r, g, b, a);
    }
}
