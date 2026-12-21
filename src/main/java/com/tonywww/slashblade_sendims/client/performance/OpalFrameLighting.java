package com.tonywww.slashblade_sendims.client.performance;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.RenderLevelStageEvent;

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

    public static void beforeWorldCopy() {
        var renderer = pending;
        if (renderer == null) return;
        pending = null;
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;

        // OpalLight uses its own captured level matrices and reads just the stage and camera.
        // GGTU has finished upscaling here, but has not yet copied color or swapped depth.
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
