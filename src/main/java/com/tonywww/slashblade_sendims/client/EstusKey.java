package com.tonywww.slashblade_sendims.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.network.UseEstusPacket;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = SenDims.MOD_ID, value = Dist.CLIENT)
public final class EstusKey {
    private static final KeyMapping DRINK = new KeyMapping("key.slashblade_sendims.estus_flask",
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, "key.categories.sdbf.special");

    @Mod.EventBusSubscriber(modid = SenDims.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class Registration {
        @SubscribeEvent
        public static void register(RegisterKeyMappingsEvent event) {
            event.register(DRINK);
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !DRINK.consumeClick()) return;
        while (DRINK.consumeClick()) { /* Collapse repeated clicks from this frame. */ }
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null || mc.isPaused() || mc.player == null || !mc.player.isAlive() || mc.player.isSpectator()) return;
        SenDims.NETWORK.sendToServer(new UseEstusPacket());
    }
}
