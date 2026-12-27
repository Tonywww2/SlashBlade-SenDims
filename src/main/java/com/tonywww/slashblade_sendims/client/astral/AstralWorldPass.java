package com.tonywww.slashblade_sendims.client.astral;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.client.performance.IrisShadowPass;
import com.tonywww.slashblade_sendims.config.SenDimsConfig;
import com.tonywww.slashblade_sendims.network.AstralTrialPacket;
import com.tonywww.slashblade_sendims.registeries.SBSDItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import static com.tonywww.slashblade_sendims.network.AstralTrialPacket.*;

/** One depth-tested, premultiplied pass for all visible medals and trial boundaries. */
@Mod.EventBusSubscriber(modid = SenDims.MOD_ID, value = Dist.CLIENT)
public final class AstralWorldPass {
    private static final ResourceLocation ATLAS = SenDims.prefix("textures/effect/astral_layers.png");
    private static final Map<Integer, Medal> MEDALS = new HashMap<>();
    private static final Map<Integer, Cue> CUES = new HashMap<>();
    private static final Matrix4f PROJECTION = new Matrix4f(), VIEW = new Matrix4f(), TRANSFORM = new Matrix4f();
    private static final int SEGS = 80;
    private static final float[] X = new float[SEGS + 1], Y = new float[SEGS + 1];
    private static final int[] VIEWPORT = new int[4];
    private static ShaderInstance shader;
    private static boolean world, haveView;
    private static Vec3 camera = Vec3.ZERO;
    private static float partial;
    private static Object cueLevel;

    static {
        for (int i = 0; i <= SEGS; i++) {
            X[i] = (float) Math.cos(i * Math.PI * 2 / SEGS);
            Y[i] = (float) Math.sin(i * Math.PI * 2 / SEGS);
        }
    }

    private record Medal(Matrix4f view, float size, boolean dual, float distance, boolean reduced) {}
    private record Cue(AstralTrialPacket packet, long received) {}
    private static final class Batch {
        static final BufferBuilder BUILDER = new BufferBuilder(65536);
    }

    private AstralWorldPass() {}

    @Mod.EventBusSubscriber(modid = SenDims.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Registration {
        @SubscribeEvent
        public static void setup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> CuriosRendererRegistry.register(SBSDItems.ASTRAL_MEDAL.get(), AstralMedalRenderer::new));
        }
        @SubscribeEvent
        public static void register(RegisterShadersEvent event) {
            shader = null;
            try {
                event.registerShader(new ShaderInstance(event.getResourceProvider(), SenDims.prefix("astral_medal"),
                        DefaultVertexFormat.POSITION_TEX_COLOR), loaded -> shader = loaded);
            } catch (IOException | RuntimeException e) {
                SenDims.LOGGER.warn("Astral medal shader unavailable. Using the static Curios layer and text cues.", e);
            }
        }
    }

    public static void accept(AstralTrialPacket packet) {
        var level = Minecraft.getInstance().level;
        if (level == null || !level.dimension().location().equals(packet.dimension())) return;
        if (cueLevel != level) {
            CUES.clear();
            cueLevel = level;
        }
        if (packet.flags() == 0) CUES.remove(packet.id());
        else CUES.put(packet.id(), new Cue(packet, level.getGameTime()));
        if (CUES.isEmpty()) cueLevel = null;
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        CUES.clear();
        cueLevel = null;
        clear();
    }

    public static boolean inWorld() { return world; }
    public static boolean ready() { return shader != null; }
    public static void begin() {
        MEDALS.clear();
        haveView = false;
        world = true;
    }
    public static void clear() {
        MEDALS.clear();
        world = haveView = false;
    }
    public static void capture(int id, Matrix4f view, float size, boolean dual, float distance, boolean reduced) {
        MEDALS.put(id, new Medal(view, size, dual, distance, reduced));
        if (!haveView) PROJECTION.set(RenderSystem.getProjectionMatrix());
    }

    @SubscribeEvent
    public static void scene(RenderLevelStageEvent event) {
        if (!world || event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || IrisShadowPass.isActive()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        haveView = true;
        camera = event.getCamera().getPosition();
        partial = event.getPartialTick();
        PROJECTION.set(event.getProjectionMatrix());
        VIEW.set(RenderSystem.getModelViewMatrix()).mul(event.getPoseStack().last().pose());
        var mode = SenDimsConfig.ASTRAL_MEDAL_MODE.get();
        if (shader == null || mode == SenDimsConfig.AstralMedalMode.OFF) return;
        for (var player : mc.level.players()) {
            if (player == mc.getCameraEntity() && !event.getCamera().isDetached()) continue;
            if (MEDALS.containsKey(player.getId()) || player.distanceToSqr(camera.x, camera.y, camera.z) >= 48 * 48) continue;
            if (player != mc.getCameraEntity() && !event.getFrustum().isVisible(player.getBoundingBox().inflate(1.6))) continue;
            AstralMedalRenderer.fallback(player, camera, VIEW, partial, mode);
        }
    }

    public static void flush() {
        world = false;
        if (MEDALS.isEmpty() && CUES.isEmpty()) return;
        var mc = Minecraft.getInstance();
        if (cueLevel != mc.level) {
            CUES.clear();
            cueLevel = null;
        }
        if (mc.level == null || shader == null || IrisShadowPass.isActive()) return;
        long tick = mc.level.getGameTime();
        if (!CUES.isEmpty()) {
            CUES.values().removeIf(cue -> tick < cue.received || tick - cue.received > 32);
            if (CUES.isEmpty()) cueLevel = null;
        }
        if (MEDALS.isEmpty() && (CUES.isEmpty() || !haveView)) return;
        float time = (tick % 1000000 + partial) * .05F;
        BufferBuilder out = Batch.BUILDER;
        out.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (Medal medal : MEDALS.values()) medal(out, medal, time);
        if (haveView) for (Cue cue : CUES.values()) telegraph(out, cue.packet, tick - cue.received + partial);
        var data = out.endOrDiscardIfEmpty();
        if (data != null) draw(mc, data, time);
        MEDALS.clear();
    }

    private static void draw(Minecraft mc, BufferBuilder.RenderedBuffer data, float time) {
        // No framebuffer copies. Only take a state snapshot when a visible effect submitted geometry.
        int read = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING), draw = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        int program = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        GL11.glGetIntegerv(GL11.GL_VIEWPORT, VIEWPORT);
        boolean depth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST), write = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        boolean blend = GL11.glIsEnabled(GL11.GL_BLEND), cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        int function = GL11.glGetInteger(GL11.GL_DEPTH_FUNC);
        int sr = GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB), dr = GL11.glGetInteger(GL14.GL_BLEND_DST_RGB);
        int sa = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA), da = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
        var previous = RenderSystem.getShader();
        int texture = RenderSystem.getShaderTexture(0);
        try {
            mc.getMainRenderTarget().bindWrite(true);
            RenderSystem.enableDepthTest();
            RenderSystem.depthFunc(GL11.GL_LEQUAL);
            RenderSystem.depthMask(false);
            RenderSystem.disableCull();
            RenderSystem.enableBlend();
            RenderSystem.blendFuncSeparate(GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ZERO, GL11.GL_ONE);
            RenderSystem.setShader(() -> shader);
            RenderSystem.setShaderTexture(0, ATLAS);
            shader.safeGetUniform("AstralProjection").set(PROJECTION);
            shader.safeGetUniform("Time").set(time);
            shader.safeGetUniform("Day").set(mc.level.getSkyDarken(partial));
            BufferUploader.drawWithShader(data);
        } finally {
            RenderSystem.setShaderTexture(0, texture);
            RenderSystem.setShader(() -> previous);
            RenderSystem.depthFunc(function);
            RenderSystem.depthMask(write);
            if (depth) RenderSystem.enableDepthTest(); else RenderSystem.disableDepthTest();
            if (cull) RenderSystem.enableCull(); else RenderSystem.disableCull();
            RenderSystem.blendFuncSeparate(sr, dr, sa, da);
            if (blend) RenderSystem.enableBlend(); else RenderSystem.disableBlend();
            GlStateManager._glUseProgram(program);
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, read);
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, draw);
            RenderSystem.viewport(VIEWPORT[0], VIEWPORT[1], VIEWPORT[2], VIEWPORT[3]);
        }
    }

    private static void medal(BufferBuilder b, Medal medal, float time) {
        int alpha = Math.min(255, (int) ((48 - medal.distance) * 255 / 12));
        int dual = medal.dual ? 255 : 0;
        Matrix4f transform = TRANSFORM.set(medal.view);
        // Humanoid +Y is down. The orbit geometry and authored UVs use +Y up.
        transform.translate(0, (float) (-.006 * Math.sin(time * 2)), 0).scale(medal.size, -medal.size, 1);
        if (medal.reduced || medal.distance >= 16) {
            if (!medal.reduced && medal.distance < 32) transform.rotateZ((float) Math.sin(time * .27) * .045F);
            int layer = medal.dual ? 5 : 4;
            point(b, transform, -1.10F, -1.10F, layer, dual, alpha);
            point(b, transform,  1.10F, -1.10F, layer, dual, alpha);
            point(b, transform,  1.10F,  1.10F, layer, dual, alpha);
            point(b, transform, -1.10F,  1.10F, layer, dual, alpha);
            return;
        }
        {
            transform.scale(1, 1, .39F).rotateZ((float) (-.47 + .12 * Math.cos(time * .53)))
                    .rotateX((float) (.88 + .092 * Math.sin(time * .63))).rotateZ(-time * .332F);
            band(b, transform, 3, .795F, 1.063F, dual, alpha);
            transform.set(medal.view).scale(medal.size, -medal.size, 1)
                    .rotateX((float) (.22 * Math.sin(time * .52 + 1))).rotateY((float) (-.17 * Math.sin(time * .44)))
                    .rotateZ(time * .171F);
            band(b, transform, 2, .54F, 1.072F, dual, alpha);
        }
        transform.set(medal.view).scale(medal.size, -medal.size, 1).rotateZ((float) (.065 * Math.sin(time * .27)));
        band(b, transform, 1, medal.dual ? .59F : .464F, 1.078F, dual, alpha);
        if (!medal.dual) {
            float scale = medal.size * (float) (.952 + .012 * Math.sin(time * 1.32));
            transform.set(medal.view).translate(0, 0, .048F).scale(scale, -scale, 1);
            point(b, transform, -.76F, -.76F, 0, 0, alpha);
            point(b, transform,  .76F, -.76F, 0, 0, alpha);
            point(b, transform,  .76F,  .76F, 0, 0, alpha);
            point(b, transform, -.76F,  .76F, 0, 0, alpha);
        }
    }

    private static void band(BufferBuilder b, Matrix4f m, int layer, float inner, float outer, int dual, int alpha) {
        for (int i = 0; i < SEGS; i += 2) {
            point(b, m, X[i] * inner, Y[i] * inner, layer, dual, alpha);
            point(b, m, X[i] * outer, Y[i] * outer, layer, dual, alpha);
            point(b, m, X[i+2] * outer, Y[i+2] * outer, layer, dual, alpha);
            point(b, m, X[i+2] * inner, Y[i+2] * inner, layer, dual, alpha);
        }
    }

    private static void point(BufferBuilder b, Matrix4f m, float x, float y, int layer, int dual, int alpha) {
        b.vertex(m, x, y, 0).uv(x, y).color(layer, dual, 0, alpha).endVertex();
    }

    private static void telegraph(BufferBuilder b, AstralTrialPacket packet, float elapsed) {
        if (camera.distanceToSqr(packet.center()) > 64 * 64) return;
        int flags = packet.flags();
        if ((flags & MOON) != 0) {
            boolean outer = (flags & OUTER) != 0, warning = (flags & WARNING) != 0;
            ring(b, packet.center(), 6, .22F, outer ? 7 : 6, warning, 0);
            ring(b, packet.center(), 15, .24F, outer ? 6 : 7, warning, 0);
            // Small dashes lie on the rewarded side of the boundary.
            ring(b, packet.center(), outer ? 6.65F : 5.35F, .08F, 8, false, 0);
        }
        if ((flags & CHARGE) != 0) {
            ring(b, packet.origin(), 1.45F + (120 - Math.min(120, packet.age() + elapsed)) * .024F, .22F, 9, true, .1F);
        }
        if ((flags & PULSE) != 0 && packet.age() + elapsed <= PULSE_TICKS) {
            ring(b, packet.origin(), (float) pulseRadius(packet.age() + elapsed), .85F, 10, false, .14F);
        }
        if ((flags & COLLAPSE) != 0) ring(b, packet.center(), 2.4F, .16F, 11, false, .05F);
    }

    private static void ring(BufferBuilder b, Vec3 pos, float radius, float width, int layer, boolean warning, float height) {
        Matrix4f m = TRANSFORM.set(VIEW).translate((float) (pos.x - camera.x), (float) (pos.y - camera.y + height + .075),
                (float) (pos.z - camera.z));
        int step = radius < 8 ? 2 : 1;
        int blink = warning ? 255 : 0;
        float inner = Math.max(0, radius - width), outer = radius + width;
        for (int i = 0; i < SEGS; i += step) {
            if (layer == 8 && i % 4 == 0) continue;
            edge(b, m, i, inner, 0, -1, layer, blink);
            edge(b, m, i, outer, 0, 1, layer, blink);
            edge(b, m, i+step, outer, 0, 1, layer, blink);
            edge(b, m, i+step, inner, 0, -1, layer, blink);
            if (layer == 7 || layer == 8 || layer == 11) continue;
            edge(b, m, i, radius, -.9F, -1, layer, blink);
            edge(b, m, i, radius, 1.1F, 1, layer, blink);
            edge(b, m, i+step, radius, 1.1F, 1, layer, blink);
            edge(b, m, i+step, radius, -.9F, -1, layer, blink);
        }
    }
    private static void edge(BufferBuilder b, Matrix4f m, int i, float r, float height, float y, int layer, int blink) {
        b.vertex(m, X[i] * r, height, Y[i] * r).uv(i * .25F, y).color(layer, blink, height == 0 ? 0 : 255, 255).endVertex();
    }
}
