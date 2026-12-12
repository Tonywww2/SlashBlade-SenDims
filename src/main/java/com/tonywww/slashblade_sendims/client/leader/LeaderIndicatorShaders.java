package com.tonywww.slashblade_sendims.client.leader;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.tonywww.slashblade_sendims.SenDims;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.IOException;

@Mod.EventBusSubscriber(modid = SenDims.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class LeaderIndicatorShaders {
    static ShaderInstance shader;
    static ShaderInstance refraction;

    private LeaderIndicatorShaders() {}

    @SubscribeEvent
    public static void register(RegisterShadersEvent event) {
        shader = null;
        refraction = null;
        try {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), SenDims.prefix("leader_indicator"),
                    DefaultVertexFormat.POSITION_TEX_COLOR), loaded -> shader = loaded);
        } catch (IOException error) {
            SenDims.LOGGER.error("Unable to load the Leader indicator shader", error);
        }
        try {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), SenDims.prefix("leader_refraction"),
                    DefaultVertexFormat.POSITION_TEX_COLOR), loaded -> refraction = loaded);
        } catch (IOException error) {
            SenDims.LOGGER.error("Unable to load the Leader parry refraction shader", error);
        }
    }
}
