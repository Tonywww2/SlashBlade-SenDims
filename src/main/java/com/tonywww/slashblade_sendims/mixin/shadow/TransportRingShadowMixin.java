package com.tonywww.slashblade_sendims.mixin.shadow;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.performance.DistantShadow;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Coerce;
import com.mojang.math.Axis;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tonywww.slashblade_sendims.client.performance.TransportRingMesh;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.povstalec.sgjourney.client.models.block_entity.TransportRingModel", remap = false)
public abstract class TransportRingShadowMixin {
    @Shadow @Final public float height;
    @Shadow @Final public float outerRadius;
    @Shadow @Final public float innerRadius;
    @Unique private DistantShadow.Mesh sdbf$ring;
    @Shadow @Final public ResourceLocation texture;
    @Shadow @Final public int sides;
    @Shadow @Final public float angle;
    @Shadow protected abstract void renderRingSegment(VertexConsumer out, Matrix4f pose, Matrix3f normal, int light);
    @Shadow protected abstract void renderDivider(VertexConsumer out, Matrix4f pose, Matrix3f normal, int light);
    @Unique private TransportRingMesh sdbf$fullMesh;

    @Unique
    private TransportRingMesh sdbf$bakeRing() {
        var mesh = new TransportRingMesh();
        var local = new PoseStack();
        for (int i = 0; i < sides; i++) {
            local.setIdentity();
            local.mulPose(Axis.YP.rotationDegrees(i * angle));
            renderRingSegment(mesh, local.last().pose(), local.last().normal(), 0);
            local.setIdentity();
            local.mulPose(Axis.YP.rotationDegrees(i * angle - angle / 2));
            renderDivider(mesh, local.last().pose(), local.last().normal(), 0);
        }
        return mesh;
    }

    @Inject(method = "render", at = @At("HEAD"), cancellable = true, require = 0)
    private void sdbf$ringShadow(@Coerce BlockEntity tile, float tick, PoseStack pose,
                                 MultiBufferSource buffers, int light, int overlay, CallbackInfo ci) {
        if (!(outerRadius > innerRadius && innerRadius > 0 && height > 0)) return;
        if (!DistantShadow.use(tile)) {
            if (sdbf$fullMesh == null) sdbf$fullMesh = sdbf$bakeRing();
            if (!sdbf$fullMesh.ready()) return;
            sdbf$fullMesh.draw(pose.last(), buffers.getBuffer(RenderType.entitySolid(texture)), light);
            ci.cancel();
            return;
        }
        if (sdbf$ring == null) sdbf$ring = DistantShadow.ring(16, innerRadius, outerRadius, height);
        pose.pushPose();
        try {
            pose.mulPose(Axis.XP.rotationDegrees(90));
            sdbf$ring.draw(pose, buffers, light);
        } finally {
            pose.popPose();
        }
        ci.cancel();
    }
}
