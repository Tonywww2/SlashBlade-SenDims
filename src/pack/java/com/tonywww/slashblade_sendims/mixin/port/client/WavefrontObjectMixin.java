package com.tonywww.slashblade_sendims.mixin.port.client;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import mods.flammpfeil.slashblade.client.renderer.model.obj.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Vector3f;
import static com.tonywww.slashblade_sendims.client.compat.ShaderPackBladeRendering.*;
import com.github.argon4w.acceleratedrendering.core.CoreFeature;
import net.irisshaders.iris.Iris;
import net.irisshaders.iris.pathways.HandRenderer;
import net.irisshaders.iris.shadows.ShadowRenderingState;

@Pseudo
@Mixin(targets = {"mods.flammpfeil.slashblade.client.renderer.model.obj.WavefrontObject"}, remap = false, priority = 1000)
public abstract class WavefrontObjectMixin {
    @Shadow @Final private String fileName;

    @ModifyVariable(method = {"tessellateAll","tessellatePart","tessellateAllExcept"}, at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 3)
    private VertexConsumer sdbf$hand(VertexConsumer sink) { return sdbf$batch(sink, null); }

    @ModifyVariable(method = "tessellateOnly", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private VertexConsumer sdbf$filtered(VertexConsumer sink, VertexConsumer ignored, PoseStack pose, int light, int color, String[] names) {
        return sdbf$batch(sink, names);
    }

    @Redirect(method = "tessellateOnly", at = @At(value = "INVOKE",
            target = "Lmods/flammpfeil/slashblade/client/renderer/model/obj/GroupObject;render(Lcom/mojang/blaze3d/vertex/VertexConsumer;Lcom/mojang/blaze3d/vertex/PoseStack;II)V"))
    private void sdbf$draw(GroupObject group, VertexConsumer sink, PoseStack stack, int light, int color,
                           VertexConsumer original, PoseStack pose, int packedLight, int tint, String[] names) {
        sdbf$drawGroup(group, sink, stack, light, color, fileName, names);
    }

    @Unique private VertexConsumer sdbf$batch(VertexConsumer sink, String[] names) {
        if (sdbfDisableHandBatching && sdbfDisableWorldBatching) return sink;
        if (!"slashblade_sendims:model/zenith_final/zenith_final.obj".equals(fileName)) return sink;
        VertexConsumer delegate = unwrap(sink);
        if (delegate == sink) return sink;
        try {
            if (!"photon_v1.4_sdbf.zip".equals(Iris.getCurrentPackName())) return sink;
            if (CoreFeature.isRenderingHand() && HandRenderer.INSTANCE.isActive()) {
                return !sdbfDisableHandBatching && HandRenderer.INSTANCE.isRenderingSolid() ? delegate : sink;
            }
            if (!sdbfDisableWorldBatching && names != null && names.length == 1 && sdbf$luminous(names[0])
                    && !CoreFeature.isRenderingHand() && !HandRenderer.INSTANCE.isActive()
                    && !ShadowRenderingState.areShadowsCurrentlyBeingRendered()) return delegate;
        } catch (RuntimeException | LinkageError missingRenderer) {
            sdbfDisableWorldBatching = sdbfDisableHandBatching = true;
        }
        return sink;
    }

    @Unique private static boolean sdbf$luminous(String name) {
        return "blade_luminous".equals(name) || "blade_damaged_luminous".equals(name) || "sheath_luminous".equals(name);
    }

    @Unique private static boolean sdbf$usePacked(VertexConsumer sink, String[] names, String model) {
        if (sdbfDisablePackedVertices || unwrap(sink) == sink || names == null || names.length != 1
                || !"slashblade_sendims:model/zenith_final/zenith_final.obj".equals(model)) return false;
        String name = names[0];
        boolean plain = "blade".equals(name) || "blade_damaged".equals(name) || "sheath".equals(name);
        if (!plain && !sdbf$luminous(name)) return false;
        try {
            return "photon_v1.4_sdbf.zip".equals(Iris.getCurrentPackName()) && !CoreFeature.isRenderingHand()
                    && !HandRenderer.INSTANCE.isActive()
                    && (ShadowRenderingState.areShadowsCurrentlyBeingRendered() ? !sdbfDisableShadowPacking : plain);
        } catch (RuntimeException | LinkageError missingRenderer) {
            sdbfDisablePackedVertices = true;
            return false;
        }
    }

    @Unique private static void sdbf$drawGroup(GroupObject group, VertexConsumer sink, PoseStack stack,
                               int light, int color, String model, String[] names) {
        if (!sdbf$usePacked(sink, names, model) || Face.alphaOverride != Face.alphaNoOverride) {
            group.render(sink, stack, light, color);
            return;
        }

        // Preserve the consumer and draw order. Only change the vertex API used.
        var pose = stack.m_85850_();
        var m = pose.m_252922_();
        var rotation = pose.m_252943_();
        var normal = new Vector3f();
        var uv = Face.uvOperator;
        float r = ((color >>> 16) & 255) / 255f, g = ((color >>> 8) & 255) / 255f;
        float b = (color & 255) / 255f, a = (color >>> 24) / 255f;
        int overlay = OverlayTexture.f_118083_;
        for (Face face : group.faces) {
            if (face.faceNormal == null) face.faceNormal = face.calculateFaceNormal();
            var tex = face.textureCoordinates;
            var nx = face.vertexNormals;
            for (int i = 0; i < face.vertices.length; ++i) {
                var p = face.vertices[i];
                // Keep the exact addition order from Emberbium's MatrixHelper.
                float x = m.m00()*p.x + (m.m10()*p.y + (m.m20()*p.z + m.m30()));
                float y = m.m01()*p.x + (m.m11()*p.y + (m.m21()*p.z + m.m31()));
                float z = m.m02()*p.x + (m.m12()*p.y + (m.m22()*p.z + m.m32()));

                float u = 0, v = 0;
                if (tex != null && tex.length > 0) {
                    float du = face.texUSign != null && i < face.texUSign.length && face.texUSign[i] ? -0.0005f : 0.0005f;
                    float dv = face.texVSign != null && i < face.texVSign.length && face.texVSign[i] ? -0.0005f : 0.0005f;
                    u = tex[i].u * uv.x() + uv.z() + du;
                    v = tex[i].v * uv.y() + uv.w() + dv;
                }
                var n = nx != null && i < nx.length && nx[i] != null ? nx[i] : face.faceNormal;
                if (n == null) normal.zero();
                else normal.set(n.x, n.y, n.z);
                if (rotation != null) normal.mul(rotation);
                if (normal.lengthSquared() > 0) normal.normalize();
                sink.m_5954_(x, y, z, r, g, b, a, u, v, overlay, light, normal.x(), normal.y(), normal.z());
            }
        }
    }
}
