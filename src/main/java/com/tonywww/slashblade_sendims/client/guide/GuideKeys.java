package com.tonywww.slashblade_sendims.client.guide;

import com.mojang.blaze3d.platform.InputConstants;
import com.tonywww.slashblade_sendims.SenDims;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/** 指南手册默认使用 I。跳过和回看在实操界面打开时也可用。 */
@Mod.EventBusSubscriber(modid = SenDims.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class GuideKeys {
    private GuideKeys() {
    }

    public static final KeyMapping SKIP = new KeyMapping("key.sdbf_guide.skip", KeyConflictContext.UNIVERSAL,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_DELETE, "key.categories.sdbf_guide");
    public static final KeyMapping PREV = new KeyMapping("key.sdbf_guide.previous", KeyConflictContext.UNIVERSAL,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_INSERT, "key.categories.sdbf_guide");
    public static final KeyMapping HANDBOOK = new KeyMapping("key.sdbf_guide.handbook", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_I, "key.categories.sdbf_guide");

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        event.register(SKIP);
        event.register(PREV);
        event.register(HANDBOOK);
    }

    static boolean isSkip(int keyCode, int scanCode) {
        return SKIP.isActiveAndMatches(InputConstants.getKey(keyCode, scanCode));
    }

    public static boolean isPrev(int keyCode, int scanCode) {
        return PREV.isActiveAndMatches(InputConstants.getKey(keyCode, scanCode));
    }

    static boolean isStepBack(int keyCode) {
        return keyCode == GLFW.GLFW_KEY_LEFT;
    }

    static boolean isStepForward(int keyCode) {
        return keyCode == GLFW.GLFW_KEY_RIGHT;
    }
}
