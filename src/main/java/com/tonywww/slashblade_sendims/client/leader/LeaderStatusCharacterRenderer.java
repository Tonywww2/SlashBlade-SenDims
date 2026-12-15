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
    private static Map<UUID, Cue> audibleCues = Map.of();
    private static ClientLevel level;
    private static final Matrix4f VIEW_PROJECTION = new Matrix4f();
    private static final Vector4f CLIP = new Vector4f();
    private static Vec3 cameraPosition;
    private static float focalLength;
    private static boolean cameraCaptured;
    private static LeaderParryFeedback.Hit launch;
    private static LeaderParryEffects.Bounds launchOrigin;
    private static int launchSeed;

    private enum Kind { BLUE, RED, PARRIED }

    private record Cue(Kind kind, float progress) {}

    private LeaderStatusCharacterRenderer() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        LeaderParryFeedback.tick(minecraft.level, Util.getNanos());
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
                        glyphPosition(center, box, glyphSize), bodySize(box), glyphSize, redProgress,
                        entity.getUUID().hashCode(), entity.getId()));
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
                LeaderParryFeedback.playWorldCue(entity);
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
                || (ACTIVE.isEmpty() && IMPACTS.isEmpty() && LeaderParryFeedback.active() == null)
                || IrisShadowPass.isActive()) {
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
        var feedback = LeaderParryFeedback.active();
        ShaderInstance shader = LeaderIndicatorShaders.shader;
        boolean world = cameraCaptured && level == minecraft.level && !ACTIVE.isEmpty();
        cameraCaptured = false;
        if (shader != null && (world || feedback != null)) {
            renderIndicators(minecraft, shader, partialTick, world, feedback);
        }
    }

    private static void renderIndicators(Minecraft minecraft, ShaderInstance shader, float partialTick,
                                         boolean world, LeaderParryFeedback.Hit feedback) {
        var target = minecraft.getMainRenderTarget();
        if (target.width <= 0 || target.height <= 0) {
            return;
        }
        minecraft.renderBuffers().bufferSource().endBatch();
        target.bindWrite(true);
        bindIndicator(minecraft, shader, -1);
        ShaderInstance previous = RenderSystem.getShader();
        RenderSystem.setShader(() -> shader);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        try {
            if (world) {
                for (LivingEntity entity : ACTIVE) {
                    if (entity.isAlive() && entity.level() == level) {
                        Cue cue = cue(entity, partialTick);
                        if (cue != null) {
                            renderEntity(shader, entity, cue, partialTick, target.width, target.height);
                        }
                    }
                }
            }
            if (feedback != null) {
                float age = feedback.age();
                float duration = feedback.absorbed() ? 5.0F : 8.0F;
                if (age < duration) {
                    float aspect = (float) target.height / target.width;
                    var sparks = new LeaderParryEffects.Bounds(0, 0, 0.64F * aspect, 0.16F);
                    drawQuad(shader, sparks, 5, age / duration, feedback.absorbed());
                }
            }
        } finally {
            RenderSystem.setShader(() -> previous);
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
            RenderSystem.disableBlend();
        }
    }

    /** All fragments sample the world after shader packs and before inventory, crosshair and other HUD. */
    public static void renderRefraction() {
        Minecraft mc = Minecraft.getInstance();
        var hit = LeaderParryFeedback.active();
        var motion = LeaderParryFeedback.activeMotion();
        boolean personal = hit != null && !hit.absorbed();
        boolean world = cameraCaptured && level == mc.level && !IMPACTS.isEmpty();
        if (!personal && !world && motion == null) return;
        var target = mc.getMainRenderTarget();
        int width = target.width;
        int height = target.height;
        if (width <= 0 || height <= 0) return;

        ShaderInstance ripple = LeaderIndicatorShaders.refraction;
        ShaderInstance ink = LeaderIndicatorShaders.shader;
        ShaderInstance previous = RenderSystem.getShader();
        float strength = mc.options.screenEffectScale().get().floatValue();
        float age = personal ? hit.age() : 0;
        int seed = personal ? hit.targetId() : 0;
        LeaderParryEffects.Bounds source = null;
        boolean wave = false;
        if (world) {
            for (var impact : IMPACTS.values()) {
                if (personal && impact.targetId == hit.targetId()) {
                    impact.personal = true;
                    source = project(impact.glyph, impact.glyphSize, width, height, 1.0F);
                    seed = impact.seed;
                } else if (!impact.personal && impact.age() < LeaderParryEffects.REFRACTION_TICKS) {
                    wave = true;
                }
            }
        }
        // A private result can arrive before the next client tick builds the world impact.
        // Resolve the same head anchor as the wind-up, then freeze it for the entire flight.
        if (personal && launch != hit && source == null && cameraCaptured && mc.level != null
                && mc.level.getEntity(hit.targetId()) instanceof LivingEntity targetEntity) {
            AABB box = targetEntity.getBoundingBox();
            float size = glyphSize(box);
            source = project(glyphPosition(box.getCenter(), box, size), size, width, height, 1.0F);
            seed = targetEntity.getUUID().hashCode();
        }
        var origin = personal ? visibleGlyph(hit, source, width, height, seed) : null;
        float optics = personal ? strength * Mth.clamp((8.0F - age) * 0.5F, 0, 1) : 0;
        boolean warp = strength > 0 && ripple != null
                && (wave || personal && age < LeaderParryEffects.SCREEN_WAVE_TICKS);
        mc.renderBuffers().bufferSource().endBatch();
        boolean refractMotion = motion != null && strength > 0 && ink != null;
        int scene = warp || optics > 0 || refractMotion ? LeaderParryEffects.copyScene(target) : -1;
        target.bindWrite(true);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        try {
            if (warp) {
                RenderSystem.setShader(() -> ripple);
                ripple.setSampler("SceneSampler", scene);
                ripple.safeGetUniform("InvScreenSize").set(1.0F / width, 1.0F / height);
                if (wave) {
                    for (var impact : IMPACTS.values()) {
                        if (impact.personal || impact.age() >= LeaderParryEffects.REFRACTION_TICKS) continue;
                        var bounds = project(impact.center, impact.bodySize * 2.2F, width, height, 1.0F);
                        if (bounds != null) {
                            LeaderParryEffects.drawRefraction(ripple, bounds,
                                    impact.age() / LeaderParryEffects.REFRACTION_TICKS, strength, 0);
                        }
                    }
                }
                if (origin != null && age < LeaderParryEffects.SCREEN_WAVE_TICKS) {
                    LeaderParryEffects.drawScreenWave(ripple, origin, width, height, age, strength);
                }
            }
            if (ink != null) {
                RenderSystem.setShader(() -> ink);
                bindIndicator(mc, ink, scene);
                if (refractMotion && scene != -1) {
                    ink.safeGetUniform("SceneInfo").set(1.0F / width, 1.0F / height, 0.5F, 0.5F);
                    ink.safeGetUniform("Optics").set(strength);
                    drawMotion(ink, motion);
                    // World fragments have no screen-space origin of their own.
                    ink.safeGetUniform("Optics").set(0.0F);
                }
                if (world) {
                    for (var impact : IMPACTS.values()) renderFragments(ink, impact, width, height);
                }
                if (origin != null) {
                    ink.safeGetUniform("SceneInfo").set(1.0F / width, 1.0F / height,
                            origin.x() * 0.5F + 0.5F, origin.y() * 0.5F + 0.5F);
                    ink.safeGetUniform("Optics").set(optics);
                    shatterGlyph(ink, origin, age, launchSeed, true);
                }
            }
        } finally {
            RenderSystem.setShader(() -> previous);
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
            RenderSystem.disableBlend();
        }
    }

    private static void drawMotion(ShaderInstance shader, LeaderParryFeedback.Motion motion) {
        float t = motion.progress();
        var screen = new LeaderParryEffects.Bounds(0, 0, 1, 1);
        switch (motion.effect()) {
            case RUSH -> drawQuad(shader, new LeaderParryEffects.Bounds(0, 0, 1, 0.66F), 8, t, false);
            case RISE -> drawQuad(shader, new LeaderParryEffects.Bounds(0, 0, 1, 0.92F), 8, t, true);
            case FORWARD -> drawQuad(shader, screen, 9, t, false);
            case BACK -> drawQuad(shader, screen, 9, t, true);
            case LEFT -> drawQuad(shader, screen, 10, t, false);
            case RIGHT -> drawQuad(shader, screen, 10, t, true);
            case SUPER -> drawQuad(shader, screen, 11, t, false);
        }
    }

    private static void bindIndicator(Minecraft mc, ShaderInstance shader, int scene) {
        var glyph = mc.getTextureManager().getTexture(DANGER_MASK);
        shader.setSampler("GlyphSampler", glyph);
        shader.setSampler("SceneSampler", scene == -1 ? glyph.getId() : scene);
        shader.safeGetUniform("Optics").set(0.0F);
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

    private static void renderFragments(ShaderInstance shader, LeaderParryEffects.Impact impact,
                                        int width, int height) {
        float age = impact.age();
        if (age >= LeaderParryEffects.SHATTER_TICKS) return;
        if (!impact.personal) {
            var glyph = project(impact.glyph, impact.glyphSize, width, height, 2.8F);
            if (glyph != null) shatterGlyph(shader, glyph, age, impact.seed, false);
        }
        if (age >= 8.0F) return;
        var body = project(impact.center, impact.bodySize, width, height, 2.8F);
        if (body != null) {
            LeaderParryEffects.drawShards(shader, body, age, impact.warningProgress, impact.seed ^ 0x917, 4, false);
        }
    }

    private static LeaderParryEffects.Bounds visibleGlyph(LeaderParryFeedback.Hit hit,
                                                          LeaderParryEffects.Bounds glyph, int width, int height, int seed) {
        // Freeze the launch point once. Turning the camera must not drag the whole spray with it.
        if (launch == hit) return launchOrigin;
        launch = hit;
        launchSeed = seed;
        float ry = glyph == null ? 0.17F : Mth.clamp(glyph.radiusY(), 0.15F, 0.25F);
        float rx = ry * height / width;
        boolean outside = glyph == null || Math.abs(glyph.x()) > 1.0F || Math.abs(glyph.y()) > 1.25F;
        float x = outside ? 0 : Mth.clamp(glyph.x(), -0.78F, 0.78F);
        float y = outside ? 0.44F : Mth.clamp(glyph.y(), -0.62F, 0.62F);
        launchOrigin = new LeaderParryEffects.Bounds(x, y, rx, ry);
        return launchOrigin;
    }

    private static void shatterGlyph(ShaderInstance shader, LeaderParryEffects.Bounds bounds, float age,
                                     int seed, boolean local) {
        float rx = bounds.radiusX();
        float ry = bounds.radiusY();
        if (age < 7.0F) {
            drawQuad(shader, new LeaderParryEffects.Bounds(bounds.x(), bounds.y(), rx * 2.1F, ry * 2.1F),
                    6, age, false);
        }
        float pop = 1.08F + 0.19F * Math.min(1.0F, age);
        var ink = new LeaderParryEffects.Bounds(bounds.x(), bounds.y(), rx * pop, ry * pop);
        if (local) LeaderParryEffects.drawSplinters(shader, bounds, age, seed);
        LeaderParryEffects.drawShards(shader, ink, age, 1.0F, seed, 3, local);
    }

    private static void draw(ShaderInstance shader, Vec3 position, float worldRadius, int shape, Cue cue,
                             int width, int height) {
        var bounds = project(position, worldRadius, width, height, 1.0F);
        if (bounds == null) {
            return;
        }
        drawQuad(shader, bounds, shape, cue.progress(), cue.kind() == Kind.BLUE);
    }

    private static void drawQuad(ShaderInstance shader, LeaderParryEffects.Bounds bounds,
                                 int shape, float progress, boolean blue) {
        shader.safeGetUniform("Shape").set(shape);
        shader.safeGetUniform("Progress").set(progress);
        shader.safeGetUniform("Blue").set(blue ? 1.0F : 0.0F);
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
