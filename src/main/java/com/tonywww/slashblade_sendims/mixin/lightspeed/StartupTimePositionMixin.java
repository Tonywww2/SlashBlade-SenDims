package com.tonywww.slashblade_sendims.mixin.lightspeed;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Pseudo
@Mixin(targets = "com.ccr4ft3r.lightspeed.events.TitleScreenInjector", remap = false)
public abstract class StartupTimePositionMixin {
    @ModifyArg(method = "onScreenRender", at = @At(value = "INVOKE", remap = true,
            target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)I"),
            index = 3, require = 0, allow = 1)
    private static int sdbf$startupTimeY(int originalY) {
        Screen screen = Minecraft.getInstance().screen;
        // Ancient Aether moves Forge branding to the right. Reserving its lines on
        // the left puts the timing label over the Options button on short screens.
        if (screen != null && screen.getClass().getName().equals(
                "net.builderdog.ancient_aether.client.gui.screen.AncientAetherTitleScreen")) {
            return screen.height - 10;
        }
        return originalY;
    }
}
