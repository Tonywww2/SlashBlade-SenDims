package com.tonywww.slashblade_sendims.client.bladevfx;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.LinkedHashMap;
import java.util.Map;

/** 刀特效的顶点工具和世界层用的独立缓冲（在 AFTER_PARTICLES 一次画完、立即提交）。 */
public final class VfxDraw {
    private static MultiBufferSource.BufferSource buffers;

    private VfxDraw() {
    }

    /** 世界层缓冲：先画半透明主体，再画加色高光。 */
    public static MultiBufferSource.BufferSource worldBuffers() {
        if (buffers == null) {
            Map<RenderType, BufferBuilder> fixed = new LinkedHashMap<>();
            for (RenderType type : BladeVfxTextures.allTypes()) fixed.put(type, new BufferBuilder(1 << 14));
            buffers = MultiBufferSource.immediateWithBuffers(fixed, new BufferBuilder(256));
        }
        return buffers;
    }

    /** 按固定顺序提交：半透明在前，加色在后。 */
    public static void flushWorld() {
        if (buffers == null) return;
        for (RenderType type : BladeVfxTextures.allTypes()) buffers.endBatch(type);
        buffers.endBatch();
    }

    /*
     * 顶点直接用 14 个参数的 vertex(...) 写：BufferBuilder 对实体格式有快速路径，
     * 而 vertex(Matrix4f, ...) / normal(Matrix3f, ...) 每个顶点都会 new 一个向量。
     * 位置在这里自己乘矩阵；法线固定是 (0, 1, 0) 经法线矩阵变换，也就是法线矩阵的第二列。
     */

    /** 加色顶点：亮度乘进颜色，alpha 不参与。 */
    public static void add(VertexConsumer out, Matrix4f pose, Matrix3f normal, float x, float y, float z,
            float u, float v, int rgb, float intensity) {
        float k = intensity * (1.0F / 255.0F);
        out.vertex(px(pose, x, y, z), py(pose, x, y, z), pz(pose, x, y, z),
                unit(((rgb >> 16) & 255) * k), unit(((rgb >> 8) & 255) * k), unit((rgb & 255) * k), 1.0F,
                u, v, OverlayTexture.NO_OVERLAY, LightTexture.FULL_BRIGHT, normal.m10(), normal.m11(), normal.m12());
    }

    /** 半透明顶点。 */
    public static void alpha(VertexConsumer out, Matrix4f pose, Matrix3f normal, float x, float y, float z,
            float u, float v, int rgb, float alpha) {
        out.vertex(px(pose, x, y, z), py(pose, x, y, z), pz(pose, x, y, z),
                ((rgb >> 16) & 255) * (1.0F / 255.0F), ((rgb >> 8) & 255) * (1.0F / 255.0F), (rgb & 255) * (1.0F / 255.0F),
                unit(alpha), u, v, OverlayTexture.NO_OVERLAY, LightTexture.FULL_BRIGHT,
                normal.m10(), normal.m11(), normal.m12());
    }

    private static float px(Matrix4f m, float x, float y, float z) {
        return m.m00() * x + m.m10() * y + m.m20() * z + m.m30();
    }

    private static float py(Matrix4f m, float x, float y, float z) {
        return m.m01() * x + m.m11() * y + m.m21() * z + m.m31();
    }

    private static float pz(Matrix4f m, float x, float y, float z) {
        return m.m02() * x + m.m12() * y + m.m22() * z + m.m32();
    }

    private static float unit(float v) {
        return v <= 0 ? 0 : v >= 1 ? 1 : v;
    }

    static int clamp(float v) {
        return v <= 0 ? 0 : v >= 255 ? 255 : (int) v;
    }
}
