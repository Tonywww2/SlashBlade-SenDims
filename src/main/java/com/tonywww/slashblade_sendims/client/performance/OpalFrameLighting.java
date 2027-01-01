package com.tonywww.slashblade_sendims.client.performance;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryStack;

import java.util.function.Consumer;

/** Render-thread handoff between two optional mods. Only OpalLight moves, never the Forge event bus. */
public final class OpalFrameLighting {
    private static Consumer<RenderLevelStageEvent> pending;
    private static boolean drawn;

    private OpalFrameLighting() {}

    public static void beginView(Consumer<RenderLevelStageEvent> renderer) {
        pending = renderer;
        drawn = false;
    }

    /** Draw on the scene depth before GGTU replaces the world's color target. */
    public static void beforeUpscale(RenderTarget scene) {
        if (pending == null || scene == null || scene != GgtuWorldPass.active()
                || scene.frameBufferId <= 0 || scene.getDepthTextureId() <= 0
                || scene.viewWidth <= 0 || scene.viewHeight <= 0) return;

        // A post pass can leave a different draw target or viewport active. Keep the read
        // binding intact, including when GGTU promotes the hand before the final resolve.
        int previous = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            var viewport = stack.mallocInt(4);
            GL11.glGetIntegerv(GL11.GL_VIEWPORT, viewport);
            boolean resize = viewport.get(0) != 0 || viewport.get(1) != 0
                    || viewport.get(2) != scene.viewWidth || viewport.get(3) != scene.viewHeight;
            try {
                if (previous != scene.frameBufferId) {
                    GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, scene.frameBufferId);
                }
                if (resize) RenderSystem.viewport(0, 0, scene.viewWidth, scene.viewHeight);
                beforeWorldCopy();
            } finally {
                if (resize) RenderSystem.viewport(viewport.get(0), viewport.get(1), viewport.get(2), viewport.get(3));
                if (previous != scene.frameBufferId) {
                    GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, previous);
                }
            }
        }
    }

    public static void beforeWorldCopy() {
        var renderer = pending;
        if (renderer == null) return;
        pending = null;
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;

        // OpalLight uses its own captured level matrices and reads just the stage and camera.
        // The first scene resolve or native frame capture consumes this view exactly once.
        renderer.accept(new RenderLevelStageEvent(RenderLevelStageEvent.Stage.AFTER_LEVEL,
                mc.levelRenderer, new PoseStack(), RenderSystem.getProjectionMatrix(),
                mc.levelRenderer.getTicks(), mc.getPartialTick(), mc.gameRenderer.getMainCamera(),
                mc.levelRenderer.getFrustum()));
        drawn = true;
    }

    public static boolean consumeDrawn() {
        pending = null;
        boolean result = drawn;
        drawn = false;
        return result;
    }
}
