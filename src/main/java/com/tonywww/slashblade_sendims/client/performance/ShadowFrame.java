package com.tonywww.slashblade_sendims.client.performance;

import com.tonywww.slashblade_sendims.SenDims;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Scoped to the render thread. Xaero writes the map during RenderTickEvent.END. */
@Mod.EventBusSubscriber(modid = SenDims.MOD_ID, value = Dist.CLIENT)
public final class ShadowFrame {
    public static boolean rendered;
    private ShadowFrame() {}

    @SubscribeEvent
    public static void begin(TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.START) rendered = false;
    }
}
