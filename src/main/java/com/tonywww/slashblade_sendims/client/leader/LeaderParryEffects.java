package com.tonywww.slashblade_sendims.client.leader;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

final class LeaderParryEffects {
    static final float SHATTER_TICKS = 9.5F;
    static final float REFRACTION_TICKS = 5.5F;

    private static final float[][] GRID_U = {
            {0.0F, 0.28F, 0.64F, 1.0F},
            {0.0F, 0.38F, 0.71F, 1.0F},
            {0.0F, 0.23F, 0.58F, 1.0F},
            {0.0F, 0.32F, 0.68F, 1.0F}
    };
    private static final float[][] GRID_V = {
            {0.0F, 0.0F, 0.0F, 0.0F},
            {0.30F, 0.38F, 0.23F, 0.33F},
            {0.69F, 0.62F, 0.74F, 0.66F},
            {1.0F, 1.0F, 1.0F, 1.0F}
    };

    private static TextureTarget sceneCopy;

    static final class Impact {
        final Vec3 center;
        final Vec3 glyph;
        final float bodySize;
        final float glyphSize;
        final float warningProgress;
        final int seed;
        private final long createdAt = Util.getNanos();
        private long lastFrame = createdAt;
        private boolean rendered;
        private float age;

        Impact(Vec3 center, Vec3 glyph, float bodySize, float glyphSize, float warningProgress, int seed) {
            this.center = center;
            this.glyph = glyph;
            this.bodySize = bodySize;
            this.glyphSize = glyphSize;
            this.warningProgress = warningProgress;
            this.seed = seed;
        }

        void advanceFrame(long now) {
            if (rendered) {
                // The onset should survive a frame hitch or a catch-up batch of client ticks.
                age += Math.min(2.2F, (now - lastFrame) / 50_000_000.0F);
            }
            rendered = true;
            lastFrame = now;
        }

        float age() {
            return age;
        }

        boolean expired(long now) {
            return age >= SHATTER_TICKS || now - createdAt >= 1_600_000_000L;
        }
    }

    record Bounds(float x, float y, float radiusX, float radiusY) {}

    private LeaderParryEffects() {}

    static void drawShards(ShaderInstance shader, Bounds bounds, float age, float progress, int seed, int shape) {
        shader.safeGetUniform("Shape").set(shape);
        shader.safeGetUniform("Progress").set(progress);
        shader.safeGetUniform("Blue").set(0.0F);
        shader.safeGetUniform("ImpactAge").set(age);
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 3; column++) {
                int topLeft = row * 4 + column;
                int bottomLeft = topLeft + 4;
                int shardSeed = seed + (row * 3 + column) * 2;
                if ((row + column) % 2 == 0) {
                    fragment(buffer, bounds, age, shardSeed, topLeft, bottomLeft, topLeft + 1);
                    fragment(buffer, bounds, age, shardSeed + 1, topLeft + 1, bottomLeft, bottomLeft + 1);
                } else {
                    fragment(buffer, bounds, age, shardSeed, topLeft, bottomLeft, bottomLeft + 1);
                    fragment(buffer, bounds, age, shardSeed + 1, topLeft, bottomLeft + 1, topLeft + 1);
                }
            }
        }
        BufferUploader.drawWithShader(buffer.end());
    }

    private static void fragment(BufferBuilder buffer, Bounds bounds, float age, int seed, int a, int b, int c) {
        float u = (u(a) + u(b) + u(c)) / 3.0F;
        float v = (v(a) + v(b) + v(c)) / 3.0F;
        float time = age / SHATTER_TICKS;
        float impulse = (1.0F - Mth.square(1.0F - time)) * (0.35F + random(seed) * 0.53F);
        float offsetX = (u - 0.5F) * impulse + time * (random(seed ^ 0x5B3) - 0.5F) * 0.38F;
        float offsetY = (v - 0.5F) * impulse + time * time * 0.90F - time * random(seed ^ 0x3F9) * 0.22F;
        float angle = time * (random(seed ^ 0x1329) - 0.5F) * 3.0F;
        float cos = Mth.cos(angle);
        float sin = Mth.sin(angle);
        vertex(buffer, bounds, a, u, v, offsetX, offsetY, cos, sin, 255, 0, 0);
        vertex(buffer, bounds, b, u, v, offsetX, offsetY, cos, sin, 0, 255, 0);
        vertex(buffer, bounds, c, u, v, offsetX, offsetY, cos, sin, 0, 0, 255);
    }

    private static void vertex(BufferBuilder buffer, Bounds bounds, int vertex, float centerU, float centerV,
                               float offsetX, float offsetY, float cos, float sin, int r, int g, int b) {
        float sourceU = u(vertex);
        float sourceV = v(vertex);
        float u = sourceU - centerU;
        float v = sourceV - centerV;
        float x = centerU + offsetX + u * cos - v * sin;
        float y = centerV + offsetY + u * sin + v * cos;
        buffer.vertex(bounds.x() + (x * 2.0F - 1.0F) * bounds.radiusX(),
                bounds.y() + (1.0F - y * 2.0F) * bounds.radiusY(), 0.0F)
                .uv(sourceU, sourceV).color(r, g, b, 255).endVertex();
    }

    private static float u(int vertex) {
        return GRID_U[vertex / 4][vertex % 4];
    }

    private static float v(int vertex) {
        return GRID_V[vertex / 4][vertex % 4];
    }

    private static float random(int seed) {
        int hash = (seed ^ (seed >>> 16)) * 0x45D9F3B;
        hash = (hash ^ (hash >>> 16)) * 0x45D9F3B;
        return ((hash ^ (hash >>> 16)) & 65535) / 65535.0F;
    }

    static void copyScene(RenderTarget main, ShaderInstance shader) {
        // A single half-resolution snapshot is shared by all visible impacts.
        int width = Math.max(1, main.width / 2);
        int height = Math.max(1, main.height / 2);
        if (sceneCopy == null) {
            sceneCopy = new TextureTarget(width, height, false, Minecraft.ON_OSX);
            sceneCopy.setFilterMode(GL11.GL_LINEAR);
        } else if (sceneCopy.width != width || sceneCopy.height != height) {
            sceneCopy.resize(width, height, Minecraft.ON_OSX);
            sceneCopy.setFilterMode(GL11.GL_LINEAR);
        }
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.frameBufferId);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, sceneCopy.frameBufferId);
        GlStateManager._glBlitFrameBuffer(0, 0, main.width, main.height, 0, 0, width, height,
                GL11.GL_COLOR_BUFFER_BIT, GL11.GL_LINEAR);
        main.bindWrite(true);
        shader.setSampler("SceneSampler", sceneCopy.getColorTextureId());
        shader.safeGetUniform("InvScreenSize").set(1.0F / main.width, 1.0F / main.height);
    }

    static void drawRefraction(ShaderInstance shader, Bounds bounds, float age) {
        shader.safeGetUniform("RipplePhase").set(age / REFRACTION_TICKS);
        shader.safeGetUniform("RippleSize").set(bounds.radiusX() * 0.5F, bounds.radiusY() * 0.5F);
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        quad(buffer, bounds);
        BufferUploader.drawWithShader(buffer.end());
    }

    static void quad(BufferBuilder buffer, Bounds bounds) {
        float x = bounds.x();
        float y = bounds.y();
        float rx = bounds.radiusX();
        float ry = bounds.radiusY();
        buffer.vertex(x - rx, y - ry, 0).uv(0, 1).color(255, 255, 255, 255).endVertex();
        buffer.vertex(x + rx, y - ry, 0).uv(1, 1).color(255, 255, 255, 255).endVertex();
        buffer.vertex(x + rx, y + ry, 0).uv(1, 0).color(255, 255, 255, 255).endVertex();
        buffer.vertex(x - rx, y + ry, 0).uv(0, 0).color(255, 255, 255, 255).endVertex();
    }

    static void clearScene() {
        if (sceneCopy != null) {
            sceneCopy.destroyBuffers();
            sceneCopy = null;
        }
    }
}
