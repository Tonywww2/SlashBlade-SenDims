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
    static final float SHATTER_TICKS = 11.5F;
    static final float REFRACTION_TICKS = 5.5F;
    static final float SCREEN_WAVE_TICKS = 8.5F;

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
        final int targetId;
        private final long createdAt = Util.getNanos();
        private long lastFrame = createdAt;
        private boolean rendered;
        boolean personal;
        private float age;

        Impact(Vec3 center, Vec3 glyph, float bodySize, float glyphSize, float warningProgress, int seed, int targetId) {
            this.center = center;
            this.glyph = glyph;
            this.bodySize = bodySize;
            this.glyphSize = glyphSize;
            this.warningProgress = warningProgress;
            this.seed = seed;
            this.targetId = targetId;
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

    static void drawShards(ShaderInstance shader, Bounds bounds, float age, float progress, int seed, int shape, boolean screenWide) {
        shader.safeGetUniform("Shape").set(shape);
        shader.safeGetUniform("Progress").set(progress);
        shader.safeGetUniform("Blue").set(0.0F);
        shader.safeGetUniform("ImpactAge").set(age);
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_TEX_COLOR);
        // Keep the initial fractures readable for one tick before the shards fly apart.
        float motion = shape == 3 ? Mth.clamp((age - 0.85F) / (SHATTER_TICKS - 0.85F), 0, 1)
                : Math.min(1.0F, age / 8.0F);
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 3; column++) {
                int topLeft = row * 4 + column;
                int bottomLeft = topLeft + 4;
                int shardSeed = seed + (row * 3 + column) * 2;
                if ((row + column) % 2 == 0) {
                    fragment(buffer, bounds, motion, screenWide, shardSeed, topLeft, bottomLeft, topLeft + 1);
                    fragment(buffer, bounds, motion, screenWide, shardSeed + 1, topLeft + 1, bottomLeft, bottomLeft + 1);
                } else {
                    fragment(buffer, bounds, motion, screenWide, shardSeed, topLeft, bottomLeft, bottomLeft + 1);
                    fragment(buffer, bounds, motion, screenWide, shardSeed + 1, topLeft, bottomLeft + 1, topLeft + 1);
                }
            }
        }
        BufferUploader.drawWithShader(buffer.end());
    }

    private static void fragment(BufferBuilder buffer, Bounds bounds, float time, boolean screenWide,
                                 int seed, int a, int b, int c) {
        float u = (u(a) + u(b) + u(c)) / 3.0F;
        float v = (v(a) + v(b) + v(c)) / 3.0F;
        float flight = 1.0F - Mth.square(1.0F - time) * (1.0F - time);
        float impulse = flight * (0.94F + random(seed) * 1.02F);
        float offsetX = (u - 0.5F) * impulse + flight * (random(seed ^ 0x5B3) - 0.5F) * 0.39F;
        float offsetY = (v - 0.5F) * impulse + time * time * 0.76F - flight * random(seed ^ 0x3F9) * 0.29F;
        if (screenWide) {
            // Continue the original pieces of the glyph along their own rays to the viewport edge.
            float dx = u - 0.5F + (random(seed ^ 0x363) - 0.5F) * 0.14F;
            float dy = 0.5F - v + (random(seed ^ 0x6DB) - 0.5F) * 0.14F;
            float kx = Math.abs(dx) / (1 - Math.signum(dx) * bounds.x());
            float ky = Math.abs(dy) / (1 - Math.signum(dy) * bounds.y());
            float reach = time * (1.65F + 0.60F * random(seed ^ 17) - 0.62F * time);
            float scale = reach / Math.max(0.001F, Math.max(kx, ky));
            offsetX = dx * scale / (2 * bounds.radiusX());
            offsetY = -dy * scale / (2 * bounds.radiusY());
        }
        float angle = (time + flight) * (random(seed ^ 0x1329) - 0.5F) * 2.65F;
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

    // Sample the four edges in normalized screen space. The first ray on each edge hits a corner.
    // Batch all secondary splinters and tapered trails into a single draw, even on ultrawide displays.
    static void drawSplinters(ShaderInstance shader, Bounds origin, float age, int seed) {
        if (age <= 0.85F || age >= SHATTER_TICKS) return;
        float aspect = origin.radiusX() / origin.radiusY();
        shader.safeGetUniform("Shape").set(7);
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_TEX_COLOR);
        final int perEdge = 24;
        for (int i = 0; i < 4 * perEdge; i++) {
            int key = seed + 31 * i;
            int edge = i / perEdge;
            int index = i % perEdge;
            float along = (index + (index == 0 ? 0 : random(key) - 0.5F)) * (2.0F / perEdge) - 1;
            float sign = edge < 2 ? 1.0F : -1.0F;
            float dx = ((edge % 2 == 0 ? along : 1.0F) * sign - origin.x()) / aspect;
            float dy = (edge % 2 == 0 ? 1.0F : -along) * sign - origin.y();
            float t = (age - 0.85F - random(key ^ 73) * 1.2F) / (5.1F + random(key ^ 27) * 4.3F);
            if (t <= 0 || t >= 1) continue;
            float flight = 0.05F + t * (1.62F - 0.52F * t);
            float inverse = Mth.invSqrt(dx * dx + dy * dy);
            float ux = dx * inverse;
            float uy = dy * inverse;
            float bend = t * (1 - t) * (random(key ^ 185) - 0.5F) * 0.36F;
            float x = origin.x() + (dx * flight - uy * bend) * aspect;
            float y = origin.y() + dy * flight + ux * bend;
            float fade = Math.min(1.0F, t * 9) * Math.min(1.0F, (1 - t) * 4.5F);
            float scale = 0.28F + Mth.square(random(key ^ 103)) * 0.91F;
            float length = (0.055F + 0.085F * scale) * scale;
            float width = length * (0.10F + 0.19F * random(key ^ 69));
            float trail = Math.min(flight * 0.78F / inverse, 0.10F + 0.37F * scale);
            if (age < 8.0F) {
                triangle(buffer, x, y, ux, uy, aspect, trail * 1.16F, 0.076F * scale, 2, fade);
            }
            triangle(buffer, x, y, ux, uy, aspect, trail, 0.015F * scale, 0, fade);
            float angle = (random(key ^ 417) - 0.5F) * (0.62F + t * 2.9F);
            float cos = Mth.cos(angle);
            float sin = Mth.sin(angle);
            triangle(buffer, x, y, ux * cos - uy * sin, uy * cos + ux * sin,
                    aspect, length, width, 1, fade);
        }
        var batch = buffer.endOrDiscardIfEmpty();
        if (batch != null) BufferUploader.drawWithShader(batch);
    }

    private static void triangle(BufferBuilder buffer, float x, float y, float ux, float uy, float aspect,
                                 float length, float width, int facet, float alpha) {
        // Attribute colors carry barycentric coordinates. The UV stores material and opacity.
        buffer.vertex(x, y, 0).uv(facet, alpha).color(255, 0, 0, 255).endVertex();
        buffer.vertex(x - (ux * length * 0.66F + uy * width) * aspect, y - uy * length * 0.66F + ux * width, 0)
                .uv(facet, alpha).color(0, 255, 0, 255).endVertex();
        buffer.vertex(x - (ux * length - uy * width * 0.48F) * aspect, y - uy * length - ux * width * 0.48F, 0)
                .uv(facet, alpha).color(0, 0, 255, 255).endVertex();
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

    static int copyScene(RenderTarget main) {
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
        return sceneCopy.getColorTextureId();
    }

    static void drawScreenWave(ShaderInstance shader, Bounds origin, int width, int height,
                               float age, float strength) {
        float phase = age / SCREEN_WAVE_TICKS;
        float aspect = (float) width / height;
        // Travel past the farthest corner even if the glyph is high or off to one side.
        float dx = (1.0F + Math.abs(origin.x())) * aspect * 0.5F;
        float dy = (1.0F + Math.abs(origin.y())) * 0.5F;
        // Constant outward acceleration. Only the radius is eased, keeping recoil in real time.
        float travel = phase * (0.34F + 0.66F * phase);
        float radius = 0.035F + travel * (Mth.sqrt(dx * dx + dy * dy) + 0.17F);
        float diameter = 2.0F * Math.max(0.40F, radius + 0.23F);
        var area = new Bounds(origin.x(), origin.y(), diameter / aspect, diameter);
        drawRefraction(shader, area, phase, strength, radius);
    }

    static void drawRefraction(ShaderInstance shader, Bounds bounds, float phase, float strength, float radius) {
        shader.safeGetUniform("Strength").set(strength);
        shader.safeGetUniform("WaveRadius").set(radius);
        shader.safeGetUniform("RipplePhase").set(phase);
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
