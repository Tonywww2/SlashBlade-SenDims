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

/** 跳过引导的按键，默认 Delete，可在按键设置里改；界面里也有效。 */
@Mod.EventBusSubscriber(modid = SenDims.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class GuideKeys {
    private GuideKeys() {
    }

    public static final KeyMapping SKIP = new KeyMapping("key.sdbf_guide.skip", KeyConflictContext.UNIVERSAL,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_DELETE, "key.categories.sdbf_guide");

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        event.register(SKIP);
    }

    static boolean isSkip(int keyCode, int scanCode) {
        return SKIP.isActiveAndMatches(InputConstants.getKey(keyCode, scanCode));
    }
}
