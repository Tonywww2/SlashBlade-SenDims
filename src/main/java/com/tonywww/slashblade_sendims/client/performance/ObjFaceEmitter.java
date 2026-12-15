package com.tonywww.slashblade_sendims.client.performance;

import com.mojang.blaze3d.vertex.VertexConsumer;
import mods.flammpfeil.slashblade.client.renderer.model.obj.Face;
import mods.flammpfeil.slashblade.client.renderer.model.obj.TextureCoordinate;
import mods.flammpfeil.slashblade.client.renderer.model.obj.Vertex;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/** Submits live OBJ data without retaining the model, render layer or consumer between draws. */
public final class ObjFaceEmitter {
    private final Vector4f position = new Vector4f();
    private final Vector3f normal = new Vector3f();
    private boolean rendering;

    public boolean render(Face face, VertexConsumer consumer, float offset, Matrix4f pose, Matrix3f normalMatrix,
                          int light, int color) {
        if (rendering || face.getClass() != Face.class || Face.alphaOverride != Face.alphaNoOverride
                || face.vertices == null || face.vertices.length < 3
                || (face.textureCoordinates != null && face.textureCoordinates.length != 0
                    && face.textureCoordinates.length < face.vertices.length)) return false;
        rendering = true;
        try {
            if (face.faceNormal == null) face.faceNormal = face.calculateFaceNormal();
            TextureCoordinate[] texture = face.textureCoordinates;
            Vertex[] normals = face.vertexNormals;
            // SlashBlade 1.9.67 precomputes the inset direction before applying the live UV transform.
            boolean[] uSign = face.texUSign, vSign = face.texVSign;
            Vector4f uv = Face.uvOperator;
            float red = (color >> 16 & 255) / 255.0f, green = (color >> 8 & 255) / 255.0f;
            float blue = (color & 255) / 255.0f, alpha = (color >>> 24) / 255.0f;
            for (int i = 0; i < face.vertices.length; i++) {
                Vertex vertex = face.vertices[i];
                position.set(vertex.x, vertex.y, vertex.z, 1.0f).mul(pose);
                float u = 0, v = 0;
                if (texture != null && texture.length > 0) {
                    u = texture[i].u * uv.x() + uv.z() + (uSign != null && i < uSign.length && uSign[i] ? -offset : offset);
                    v = texture[i].v * uv.y() + uv.w() + (vSign != null && i < vSign.length && vSign[i] ? -offset : offset);
                }
                Vertex source = normals != null && i < normals.length && normals[i] != null ? normals[i] : face.faceNormal;
                normal.set(source.x, source.y, source.z);
                if (normalMatrix != null) normal.mul(normalMatrix);
                if (normal.lengthSquared() > 0) normal.normalize();
                consumer.vertex(position.x, position.y, position.z, red, green, blue, alpha, u, v,
                        OverlayTexture.NO_OVERLAY, light, normal.x, normal.y, normal.z);
            }
            if (ClientPerformanceOptions.diagnostics) RenderOptimizationCounters.objFaces++;
            return true;
        } finally {
            rendering = false;
        }
    }
}
