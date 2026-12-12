package com.tonywww.slashblade_sendims.client.bladevfx;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.config.SenDimsConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/**
 * SA 的屏幕层：冲击帧（去色、高对比，可选反相，持续几帧）、朝命中点的径向模糊和闪光。
 * 做法与仪式屏幕效果相同：renderLevel 返回后把主帧缓冲拷出来，用自写着色器写回。
 * 计时用客户端 tick 加插值，暂停时停住。
 */
@Mod.EventBusSubscriber(modid = SenDims.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class BladeVfxScreen {
    private static ShaderInstance shader;
    private static TextureTarget copy;
    private static boolean failed;

    // 当前效果：起始时间、各项持续与强度
    private static double monoStart = -1, monoTicks;
    private static float monoStrength, invertStrength;
    private static double flashStart = -1, flashTicks;
    private static float flashStrength;
    private static int flashColor = 0xFFFFFF;
    private static double radialStart = -1, radialTicks;
    private static float radialStrength;
    private static Vec3 focus;
    private static final Matrix4f PROJECTION = new Matrix4f();
    private static final Matrix4f VIEW = new Matrix4f();
    private static Vec3 camera = Vec3.ZERO;

    private BladeVfxScreen() {
    }

    @SubscribeEvent
    public static void register(RegisterShadersEvent event) {
        shader = null;
        try {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), SenDims.prefix("blade_vfx_screen"),
                    DefaultVertexFormat.POSITION), s -> shader = s);
        } catch (Exception | LinkageError error) {
            SenDims.LOGGER.warn("Blade VFX screen shader failed to load; impact frames are disabled", error);
        }
    }

    private static double now() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? 0 : mc.level.getGameTime() + mc.getFrameTime();
    }

    /** 冲击帧：ticks 内保持去色，invert 为反相强度。 */
    public static void impact(double ticks, float mono, float invert, Vec3 at) {
        if (!enabled()) return;
        monoStart = now();
        monoTicks = ticks;
        monoStrength = mono;
        invertStrength = invert;
        focus = at;
    }

    public static void flash(double ticks, float strength, int color, Vec3 at) {
        if (!enabled()) return;
        flashStart = now();
        flashTicks = ticks;
        flashStrength = strength * SenDimsConfig.ZENITH_FLASH_INTENSITY.get().floatValue();
        flashColor = color;
        if (at != null) focus = at;
    }

    public static void radial(double ticks, float strength, Vec3 at) {
        if (!enabled()) return;
        radialStart = now();
        radialTicks = ticks;
        radialStrength = strength;
        focus = at;
    }

    private static boolean enabled() {
        return SenDimsConfig.BLADE_VFX_SCREEN_EFFECTS.get() && SenDimsConfig.BLADE_VFX_SLASH_ARTS.get();
    }

    public static void captureCamera(Matrix4f projection, Matrix4f view, Vec3 position) {
        PROJECTION.set(projection);
        VIEW.set(view);
        camera = position;
    }

    /** GameRenderer 混入在 renderLevel 返回后调用。 */
    public static void render() {
        if (monoStart < 0 && flashStart < 0 && radialStart < 0) return;
        Minecraft mc = Minecraft.getInstance();
        if (failed || shader == null || mc.level == null || !enabled()) {
            monoStart = flashStart = radialStart = -1;
            return;
        }
        double t = now();
        float mono = 0, invert = 0, flash = 0, radial = 0;
        if (monoStart >= 0) {
            double k = (t - monoStart) / monoTicks;
            if (k >= 1 || k < 0) monoStart = -1;
            else {
                mono = monoStrength;
                invert = invertStrength * (k < 0.5 ? 1 : 0);
            }
        }
        if (flashStart >= 0) {
            double k = (t - flashStart) / flashTicks;
            if (k >= 1 || k < 0) flashStart = -1;
            else flash = (float) (flashStrength * Math.pow(1 - k, 1.6));
        }
        if (radialStart >= 0) {
            double k = (t - radialStart) / radialTicks;
            if (k >= 1 || k < 0) radialStart = -1;
            else radial = (float) (radialStrength * (1 - k));
        }
        if (mono <= 0.001F && flash <= 0.001F && radial <= 0.001F) return;
        float cx = 0.5F, cy = 0.5F;
        if (focus != null) {
            Vector4f clip = new Vector4f((float) (focus.x - camera.x), (float) (focus.y - camera.y),
                    (float) (focus.z - camera.z), 1.0F);
            VIEW.transform(clip);
            PROJECTION.transform(clip);
            if (clip.w > 0.05F) {
                cx = Mth.clamp(clip.x / clip.w * 0.5F + 0.5F, -0.2F, 1.2F);
                cy = Mth.clamp(clip.y / clip.w * 0.5F + 0.5F, -0.2F, 1.2F);
            }
        }
        try {
            draw(mc, mono, invert, flash, radial, cx, cy);
        } catch (RuntimeException error) {
            failed = true;
            SenDims.LOGGER.warn("Blade VFX screen effect failed; screen effects are disabled for this session", error);
        }
    }

    private static void draw(Minecraft mc, float mono, float invert, float flash, float radial, float cx, float cy) {
        RenderTarget main = mc.getMainRenderTarget();
        int width = main.width, height = main.height;
        if (copy == null) {
            copy = new TextureTarget(width, height, false, Minecraft.ON_OSX);
            copy.setFilterMode(GL11.GL_LINEAR);
        } else if (copy.width != width || copy.height != height) {
            copy.resize(width, height, Minecraft.ON_OSX);
            copy.setFilterMode(GL11.GL_LINEAR);
        }
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.frameBufferId);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, copy.frameBufferId);
        GlStateManager._glBlitFrameBuffer(0, 0, width, height, 0, 0, width, height, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
        main.bindWrite(true);

        shader.setSampler("DiffuseSampler", copy.getColorTextureId());
        shader.safeGetUniform("Mono").set(mono);
        shader.safeGetUniform("Invert").set(invert);
        shader.safeGetUniform("Flash").set(flash);
        shader.safeGetUniform("FlashColor").set((flashColor >> 16 & 255) / 255F, (flashColor >> 8 & 255) / 255F,
                (flashColor & 255) / 255F);
        shader.safeGetUniform("Center").set(cx, cy);
        shader.safeGetUniform("Radial").set(radial);
        shader.safeGetUniform("Aspect").set((float) width / Math.max(1, height));

        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(() -> shader);
        BufferBuilder builder = Tesselator.getInstance().getBuilder();
        builder.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION);
        builder.vertex(-1.0D, -1.0D, 0.0D).endVertex();
        builder.vertex(3.0D, -1.0D, 0.0D).endVertex();
        builder.vertex(-1.0D, 3.0D, 0.0D).endVertex();
        BufferUploader.drawWithShader(builder.end());
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }
}
