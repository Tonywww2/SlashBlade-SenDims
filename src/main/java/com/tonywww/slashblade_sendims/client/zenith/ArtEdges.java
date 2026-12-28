package com.tonywww.slashblade_sendims.client.zenith;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tonywww.slashblade_sendims.SenDims;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** Four hand-pixelled strips. The same texels define the physical blade and the screen-space contact. */
public final class ArtEdges {
    public static final int CUT = 0, RETURN = 1, HORIZON = 2, SHRINE = 3;
    public static final ResourceLocation TEXTURE = SenDims.prefix("textures/effect/art_edges.png");
    public static final RenderType TYPE = RenderType.eyes(TEXTURE);

    private ArtEdges() {}

    static void bind(ShaderInstance shader) {
        shader.setSampler("EdgeSampler", Minecraft.getInstance().getTextureManager().getTexture(TEXTURE).getId());
    }

    /** Reveal the leading end with the moving geometry. The texel grid never stretches during the swing. */
    public static void stroke(VertexConsumer out, Matrix4f pose, Matrix3f normal, Vec3 camera,
            Vec3 start, Vec3 end, int strip, float progress, double height, float gain) {
        if (progress <= .002F || gain <= .01F || height < .001) return;
        Vec3 a = start.subtract(camera);
        Vec3 axis = end.subtract(start);
        Vec3 across = axis.cross(a);
        double length = across.length();
        if (length < 1.0E-6) return;
        Vec3 side = across.scale(.5 * height / length);
        Vec3 b = a.add(axis.scale(progress));
        Vec3 n = side.cross(axis).normalize().reverse();
        Vec3 a0 = a.add(side), a1 = a.subtract(side);
        Vec3 b0 = b.add(side), b1 = b.subtract(side);
        // Half-texel inset keeps adjacent palettes isolated, even on packs overriding the sampler.
        float top = (strip * 16 + .5F) / 64;
        float bottom = top + 15F / 64;
        float left = .5F / 128;
        float right = left + progress * 127F / 128;
        int c = Mth.clamp((int)(255 * gain), 0, 255);
        vertex(out, pose, normal, a0, n, left, top, c);
        vertex(out, pose, normal, b0, n, right, top, c);
        vertex(out, pose, normal, b1, n, right, bottom, c);
        vertex(out, pose, normal, a1, n, left, bottom, c);
        vertex(out, pose, normal, a1, n, left, bottom, c);
        vertex(out, pose, normal, b1, n, right, bottom, c);
        vertex(out, pose, normal, b0, n, right, top, c);
        vertex(out, pose, normal, a0, n, left, top, c);
    }

    private static void vertex(VertexConsumer out, Matrix4f pose, Matrix3f normal, Vec3 p, Vec3 n,
            float u, float v, int c) {
        out.vertex(pose, (float)p.x, (float)p.y, (float)p.z).color(c, c, c, 255).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
                .normal(normal, (float)n.x, (float)n.y, (float)n.z).endVertex();
    }
}
