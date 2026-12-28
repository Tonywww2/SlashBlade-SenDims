package com.tonywww.slashblade_sendims.client.compat;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;
import net.irisshaders.iris.Iris;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 推迟模组在 AFTER_SKY 事件里画的贴图天空（流星雨、灯笼夜、首领天幕），避免它们在部分光影下穿过方块显示。
 * <p>
 * AFTER_SKY 触发时 Iris 已经离开天空阶段，贴图进入 gbuffers_textured。Photon 把这个程序单独画成一层，
 * 最后叠在整个画面上，所以天空贴图会盖住地形。
 * 这里改到不透明方块和实体之后、水和玻璃之前再画，并把深度固定在最远处，只落在没有东西挡住的天空上。
 * 直接写进主颜色缓冲的光影（例如 Complementary）和不开光影时没有这个问题，保持原来的时机。
 */
public final class ShaderPackSkyBackdrop {
    private static final List<Runnable> PENDING = new ArrayList<>();
    private static boolean drawing;
    private static boolean unavailable;

    private ShaderPackSkyBackdrop() {
    }

    /** 需要推迟时收下这次绘制并返回 true；返回 false 时由调用方照常绘制。 */
    public static boolean defer(Runnable backdrop) {
        if (drawing || unavailable || !ShaderPackState.packInUse() || !texturedIsSeparateLayer()) return false;
        PENDING.add(backdrop);
        return true;
    }

    /** 由 LevelRenderer 在半透明方块之前调用（渲染线程）。 */
    public static void flush() {
        if (PENDING.isEmpty()) return;
        drawing = true;
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(GL11.GL_LEQUAL);
        RenderSystem.defaultBlendFunc();
        GL11.glDepthRange(1.0, 1.0);
        try {
            PENDING.forEach(Runnable::run);
        } finally {
            GL11.glDepthRange(0.0, 1.0);
            RenderSystem.depthMask(true);
            RenderSystem.enableBlend();
            PENDING.clear();
            drawing = false;
        }
    }

    /** 当前维度的 gbuffers_textured 不写主颜色缓冲 colortex0，说明光影会把它单独叠加。 */
    private static boolean texturedIsSeparateLayer() {
        try {
            return Iris.getCurrentPack()
                    .flatMap(pack -> pack.getProgramSet(Iris.getCurrentDimension()).getGbuffersTextured())
                    .map(program -> Arrays.stream(program.getDirectives().getDrawBuffers()).noneMatch(buffer -> buffer == 0))
                    .orElse(false);
        } catch (RuntimeException | LinkageError failure) {
            unavailable = true;
            LogUtils.getLogger().warn("Cannot inspect Iris draw buffers, keeping normal sky order", failure);
            return false;
        }
    }
}
