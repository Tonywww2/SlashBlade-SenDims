package com.tonywww.slashblade_sendims.client.bladevfx;

import com.tonywww.slashblade_sendims.config.SenDimsConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraftforge.client.event.ViewportEvent;

/**
 * 轻微震屏：暴击、连段收尾和 SA 命中时给一点「创伤值」，按平方换成几度以内的抖动，每 tick 衰减。
 * 抖动用几个不同频率的正弦叠加，平滑不跳帧。只影响本地玩家的镜头。
 */
public final class BladeVfxShake {
    private static final float MAX_DEGREES = 2.2F;
    private static float trauma;

    private BladeVfxShake() {
    }

    public static void add(float amount) {
        if (SenDimsConfig.BLADE_VFX_SHAKE.get() <= 0) return;
        trauma = Math.min(1.0F, trauma + amount);
    }

    static void tick() {
        trauma = Math.max(0.0F, trauma - 0.085F);
    }

    static void apply(ViewportEvent.ComputeCameraAngles event) {
        if (trauma <= 0) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused()) return;
        float k = trauma * trauma * MAX_DEGREES * SenDimsConfig.BLADE_VFX_SHAKE.get().floatValue();
        float t = (float) (mc.level.getGameTime() + event.getPartialTick());
        event.setYaw(event.getYaw() + k * wave(t, 1.9F, 0.0F));
        event.setPitch(event.getPitch() + k * wave(t, 2.3F, 1.7F));
        event.setRoll(event.getRoll() + k * 1.3F * wave(t, 1.6F, 4.1F));
    }

    private static float wave(float t, float freq, float phase) {
        return 0.6F * Mth.sin(t * freq + phase) + 0.4F * Mth.sin(t * freq * 2.7F + phase * 1.9F);
    }
}
