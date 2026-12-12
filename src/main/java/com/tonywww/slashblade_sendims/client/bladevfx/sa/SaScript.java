package com.tonywww.slashblade_sendims.client.bladevfx.sa;

import com.tonywww.slashblade_sendims.client.bladevfx.BladeVfxStyle;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.MultiBufferSource;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * 一个 SA 的特效时间轴。tick 里按时间点生成粒子与屏幕效果，render 画需要逐帧计算的几何（如蓄力能量刃）。
 * 时间从 SA 施放（进入 SA 招式）那一刻算起，单位 tick。
 */
public interface SaScript {
    /** 刀不在刀表里（Tetra 拔刀剑、初期刀）时用的风格。 */
    BladeVfxStyle defaultStyle();

    /** 刀不在刀表里时用的繁简档：这个 SA 最早出现的阶段。 */
    int defaultTier();

    int duration(SaInstance sa);

    void tick(SaInstance sa, int t);

    default void render(SaInstance sa, float t, Ctx ctx) {
    }

    record Ctx(Matrix4f pose, Matrix3f normal, Camera camera, float partialTick, MultiBufferSource buffers) {
    }
}
