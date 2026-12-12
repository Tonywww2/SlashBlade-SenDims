package com.tonywww.slashblade_sendims.client.leader;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.tonywww.slashblade_sendims.SBSDValues;
import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.api.leader.LeaderApi;
import com.tonywww.slashblade_sendims.api.leader.LeaderPhase;
import com.tonywww.slashblade_sendims.api.leader.LeaderProfile;
import com.tonywww.slashblade_sendims.api.leader.LeaderSnapshot;
import com.tonywww.slashblade_sendims.api.leader.client.ClientLeaderIndicatorApi;
import com.tonywww.slashblade_sendims.client.performance.IrisShadowPass;
import com.tonywww.slashblade_sendims.entities.boss.TwilightBladeWarden;
import com.tonywww.slashblade_sendims.leader.LeaderStateStorage;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = SenDims.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class LeaderStatusCharacterRenderer {
    private static final ResourceLocation DANGER_MASK = SenDims.prefix("textures/gui/leader_danger.png");
    private static final double MAX_DISTANCE_SQUARED = 96.0 * 96.0;
    private static final List<LivingEntity> ACTIVE = new ArrayList<>();
    private static final Map<UUID, LeaderParryEffects.Impact> IMPACTS = new HashMap<>();
    private static final float RELEASE_SOUND_PROGRESS = 0.86F;
    private static final SoundEvent WARNING_CUE = SoundEvent.createVariableRangeEvent(SenDims.prefix("leader.warning"));
    private static final SoundEvent RELEASE_CUE = SoundEvent.createVariableRangeEvent(SenDims.prefix("leader.release"));
    private static final SoundEvent PARRY_CUE = SoundEvent.createVariableRangeEvent(SenDims.prefix("leader.parry"));
    private static Map<UUID, Cue> audibleCues = Map.of();
    private static ClientLevel level;
    private static final Matrix4f VIEW_PROJECTION = new Matrix4f();
    private static final Vector4f CLIP = new Vector4f();
    private static Vec3 cameraPosition;
    private static float focalLength;
    private static boolean cameraCaptured;

    private enum Kind { BLUE, RED, PARRIED }

    private record Cue(Kind kind, float progress) {}

    private LeaderStatusCharacterRenderer() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (level != minecraft.level) {
            level = minecraft.level;
            audibleCues = Map.of();
            IMPACTS.clear();
            LeaderParryEffects.clearScene();
            cameraCaptured = false;
        }
        ACTIVE.clear();
        if (level == null || minecraft.player == null) {
            return;
        }

        long now = Util.getNanos();
        IMPACTS.values().removeIf(impact -> impact.expired(now));
        Map<UUID, Cue> nextAudibleCues = new HashMap<>();
        for (Entity candidate : level.entitiesForRendering()) {
            if (!(candidate instanceof LivingEntity entity) || !entity.isAlive()
                    || minecraft.player.distanceToSqr(entity) > MAX_DISTANCE_SQUARED) {
                continue;
            }
            Cue cue = cue(entity, 0.0F);
            if (cue == null) {
                continue;
            }
            ACTIVE.add(entity);
            Cue previous = audibleCues.get(entity.getUUID());
            nextAudibleCues.put(entity.getUUID(), cue);
            if (cue.kind() == Kind.PARRIED && (previous == null || previous.kind() != Kind.PARRIED)
                    && (cue.progress() < 3.0F || previous != null && previous.kind() == Kind.RED)) {
                AABB box = entity.getBoundingBox();
                Vec3 center = box.getCenter();
                float glyphSize = glyphSize(box);
                float redProgress = previous != null && previous.kind() == Kind.RED ? previous.progress() : 0.78F;
                IMPACTS.put(entity.getUUID(), new LeaderParryEffects.Impact(center,
                        glyphPosition(center, box, glyphSize), bodySize(box), glyphSize, redProgress, entity.getUUID().hashCode()));
            }
            playCue(entity, previous, cue);
        }
        audibleCues = nextAudibleCues;
    }

    private static void playCue(LivingEntity entity, Cue previous, Cue cue) {
        boolean started = previous == null || previous.kind() != cue.kind()
                || cue.progress() + 0.20F < previous.progress();
        if (cue.kind() == Kind.PARRIED) {
            if (previous == null || previous.kind() != Kind.PARRIED) {
                playLocalSound(entity, PARRY_CUE, 1.0F, 1.0F);
            }
            return;
        }

        boolean red = cue.kind() == Kind.RED;
        if (cue.progress() >= RELEASE_SOUND_PROGRESS
                && (started || previous.progress() < RELEASE_SOUND_PROGRESS)) {
            playLocalSound(entity, RELEASE_CUE, red ? 0.96F : 0.82F, red ? 0.92F : 1.16F);
        } else if (started) {
            playLocalSound(entity, WARNING_CUE, red ? 1.0F : 0.86F, red ? 0.91F : 1.15F);
        }
    }

    private static void playLocalSound(LivingEntity entity, SoundEvent sound, float volume, float pitch) {
        level.playLocalSound(entity.getX(), entity.getY() + entity.getBbHeight() * 0.5,
                entity.getZ(), sound, SoundSource.HOSTILE, volume, pitch, false);
    }

    @SubscribeEvent
    public static void captureCamera(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES
                || (ACTIVE.isEmpty() && IMPACTS.isEmpty()) || IrisShadowPass.isActive()) {
            return;
        }
        VIEW_PROJECTION.set(event.getProjectionMatrix()).mul(event.getPoseStack().last().pose());
        focalLength = Math.abs(event.getProjectionMatrix().m11());
        cameraPosition = event.getCamera().getPosition();
        cameraCaptured = true;
        long now = Util.getNanos();
        for (LeaderParryEffects.Impact impact : IMPACTS.values()) {
            impact.advanceFrame(now);
        }
    }

    public static void render(float partialTick) {
        Minecraft minecraft = Minecraft.getInstance();
        ShaderInstance shader = LeaderIndicatorShaders.shader;
        if (!cameraCaptured || level != minecraft.level || shader == null || (ACTIVE.isEmpty() && IMPACTS.isEmpty())) {
            return;
        }
        cameraCaptured = false;
        var target = minecraft.getMainRenderTarget();
        if (target.width <= 0 || target.height <= 0) {
            return;
        }
        minecraft.renderBuffers().bufferSource().endBatch();
        target.bindWrite(true);
        shader.setSampler("GlyphSampler", minecraft.getTextureManager().getTexture(DANGER_MASK));
        ShaderInstance previous = RenderSystem.getShader();
        RenderSystem.setShader(() -> shader);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        try {
            for (LeaderParryEffects.Impact impact : IMPACTS.values()) {
                renderFragments(shader, impact, target.width, target.height);
            }
            for (LivingEntity entity : ACTIVE) {
                if (entity.isAlive() && entity.level() == level) {
                    Cue cue = cue(entity, partialTick);
                    if (cue != null) {
                        renderEntity(shader, entity, cue, partialTick, target.width, target.height);
                    }
                }
            }
        } finally {
            RenderSystem.setShader(() -> previous);
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
            RenderSystem.disableBlend();
        }
    }

    /** Called before the HUD so the ripple only samples the rendered scene. */
    public static void renderRefraction() {
        Minecraft minecraft = Minecraft.getInstance();
        ShaderInstance shader = LeaderIndicatorShaders.refraction;
        if (!cameraCaptured || level != minecraft.level || shader == null || IMPACTS.isEmpty()) {
            return;
        }
        var target = minecraft.getMainRenderTarget();
        if (target.width <= 0 || target.height <= 0) {
            return;
        }
        ShaderInstance previous = RenderSystem.getShader();
        boolean copied = false;
        try {
            for (LeaderParryEffects.Impact impact : IMPACTS.values()) {
                float age = impact.age();
                if (age >= LeaderParryEffects.REFRACTION_TICKS) {
                    continue;
                }
                var bounds = project(impact.center, impact.bodySize * 2.2F, target.width, target.height, 1.0F);
                if (bounds == null) {
                    continue;
                }
                if (!copied) {
                    minecraft.renderBuffers().bufferSource().endBatch();
                    copied = true;
                    LeaderParryEffects.copyScene(target, shader);
                    RenderSystem.setShader(() -> shader);
                    RenderSystem.enableBlend();
                    RenderSystem.defaultBlendFunc();
                    RenderSystem.disableDepthTest();
                    RenderSystem.depthMask(false);
                }
                LeaderParryEffects.drawRefraction(shader, bounds, age);
            }
        } finally {
            if (copied) {
                target.bindWrite(true);
                RenderSystem.setShader(() -> previous);
                RenderSystem.depthMask(true);
                RenderSystem.enableDepthTest();
                RenderSystem.disableBlend();
            }
        }
    }

    private static Cue cue(LivingEntity entity, float partialTick) {
        LeaderSnapshot state = LeaderApi.getSnapshot(entity).orElse(null);
        if (state == null) {
            return null;
        }
        long gameTime = entity.level().getGameTime();
        if (state.phase() == LeaderPhase.PARRIED) {
            if (state.remainingTicks().orElse(1) == 0) {
                return null;
            }
            var impact = IMPACTS.get(entity.getUUID());
            float age = impact == null
                    ? Math.max(0.0F, gameTime - LeaderStateStorage.clientParryStart(entity) + partialTick)
                    : impact.age();
            return new Cue(Kind.PARRIED, age);
        }
        if (state.phase() == LeaderPhase.PARRYABLE) {
            OptionalDouble progress = state.profile() == LeaderProfile.EXTERNAL
                    ? ClientLeaderIndicatorApi.getExternalWarningProgress(entity, partialTick)
                    : OptionalDouble.of(1.0F - (state.remainingTicks().orElse(SBSDValues.PARRY_TICK + 2)
                            - 2 - partialTick) / SBSDValues.PARRY_TICK);
            if (progress.isPresent()) {
                return new Cue(Kind.RED, Mth.clamp((float) progress.getAsDouble(), 0.0F, 1.0F));
            }
        }
        if (entity instanceof TwilightBladeWarden warden) {
            OptionalDouble progress = warden.blueWarningProgress(partialTick);
            return progress.isPresent() ? new Cue(Kind.BLUE, Mth.clamp((float) progress.getAsDouble(), 0.0F, 1.0F)) : null;
        }
        long remaining = LeaderStateStorage.blueReleaseTime(entity) - gameTime;
        if (remaining <= 0L) {
            return null;
        }
        float duration = SBSDValues.PRE_N_ATTACK_TICK - SBSDValues.PRE_PARRY_TICK;
        return new Cue(Kind.BLUE, Mth.clamp(1.0F - (remaining - partialTick) / duration, 0.0F, 1.0F));
    }

    private static void renderEntity(ShaderInstance shader, LivingEntity entity, Cue cue, float partialTick,
                                     int width, int height) {
        AABB box = entity.getBoundingBox();
        Vec3 center = box.getCenter().add(entity.getPosition(partialTick).subtract(entity.position()));
        float bodySize = bodySize(box);
        if (cue.kind() == Kind.PARRIED) {
            draw(shader, center, bodySize, 2, cue, width, height);
            return;
        }
        float glyphSize = glyphSize(box);
        Vec3 aboveHead = glyphPosition(center, box, glyphSize);
        draw(shader, aboveHead, glyphSize, 0, cue, width, height);
        draw(shader, center, bodySize, 1, cue, width, height);
    }

    private static float bodySize(AABB box) {
        return Mth.clamp((float) Math.max(Math.max(box.getXsize(), box.getZsize()),
                box.getYsize() * 0.6) * 0.61F, 0.48F, 4.0F);
    }

    private static float glyphSize(AABB box) {
        return Mth.clamp((float) box.getYsize() * 0.5F, 0.9F, 2.6F);
    }

    private static Vec3 glyphPosition(Vec3 center, AABB box, float glyphSize) {
        return center.add(0.0, box.getYsize() * 0.5 + glyphSize * 0.78 + 0.16, 0.0);
    }

    private static void renderFragments(ShaderInstance shader, LeaderParryEffects.Impact impact, int width, int height) {
        float age = impact.age();
        if (age >= LeaderParryEffects.SHATTER_TICKS) {
            return;
        }
        var glyph = project(impact.glyph, impact.glyphSize, width, height, 2.8F);
        if (glyph != null) {
            LeaderParryEffects.drawShards(shader, glyph, age, impact.warningProgress, impact.seed, 3);
        }
        var body = project(impact.center, impact.bodySize, width, height, 2.8F);
        if (body != null) {
            LeaderParryEffects.drawShards(shader, body, age, impact.warningProgress, impact.seed ^ 0x917, 4);
        }
    }

    private static void draw(ShaderInstance shader, Vec3 position, float worldRadius, int shape, Cue cue,
                             int width, int height) {
        var bounds = project(position, worldRadius, width, height, 1.0F);
        if (bounds == null) {
            return;
        }
        shader.safeGetUniform("Shape").set(shape);
        shader.safeGetUniform("Progress").set(cue.progress());
        shader.safeGetUniform("Blue").set(cue.kind() == Kind.BLUE ? 1.0F : 0.0F);
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        LeaderParryEffects.quad(buffer, bounds);
        BufferUploader.drawWithShader(buffer.end());
    }

    private static LeaderParryEffects.Bounds project(Vec3 position, float worldRadius, int width, int height, float margin) {
        Vec3 relative = position.subtract(cameraPosition);
        VIEW_PROJECTION.transform(CLIP.set((float) relative.x, (float) relative.y, (float) relative.z, 1.0F));
        if (CLIP.w <= 0.05F) {
            return null;
        }
        float x = CLIP.x / CLIP.w;
        float y = CLIP.y / CLIP.w;
        float radiusY = Mth.clamp(worldRadius * focalLength / CLIP.w, 34.0F / height, 0.36F);
        float radiusX = radiusY * height / width;
        if (Math.abs(x) > 1.0F + radiusX * margin || Math.abs(y) > 1.0F + radiusY * margin) {
            return null;
        }
        return new LeaderParryEffects.Bounds(x, y, radiusX, radiusY);
    }
}
