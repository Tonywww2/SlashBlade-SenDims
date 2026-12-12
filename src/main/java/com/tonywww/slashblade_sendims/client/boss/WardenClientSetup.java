package com.tonywww.slashblade_sendims.client.boss;

import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.api.leader.client.ClientLeaderIndicatorApi;
import com.tonywww.slashblade_sendims.client.renderer.entity.TwilightBladeWardenRenderer;
import com.tonywww.slashblade_sendims.entities.boss.TwilightBladeWarden;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

import java.util.OptionalDouble;

@Mod.EventBusSubscriber(modid = SenDims.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class WardenClientSetup {
    private WardenClientSetup() {
    }

    @SubscribeEvent
    public static void registerModels(ModelEvent.RegisterAdditional event) {
        event.register(TwilightBladeWardenRenderer.SWORD_MODEL);
    }

    /** Leader 客户端负责红刀预警与钟声，这里提供可按渲染帧插值的前摇进度。 */
    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ClientLeaderIndicatorApi.registerExternalWarningProvider((entity, partialTick) ->
                entity instanceof TwilightBladeWarden warden
                        ? warden.redWarningProgress(partialTick)
                        : OptionalDouble.empty()));
    }
}
