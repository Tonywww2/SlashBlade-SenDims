package com.tonywww.slashblade_sendims.mixin.lightspeed;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Pseudo
@Mixin(targets = "com.ccr4ft3r.lightspeed.client.screen.StartupAdviceScreen", remap = false)
public abstract class AdviceScrollHintMixin {
    // Use the gap below the clipped text panel, above the first row of buttons.
    @ModifyArg(method = {"render", "m_88315_"}, at = @At(value = "INVOKE", remap = true, ordinal = 1,
            target = "Lnet/minecraft/client/gui/GuiGraphics;drawCenteredString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)V"),
            index = 3, require = 0, allow = 1)
    private int sdbf$scrollHintY(int originalY) {
        return originalY + 12;
    }
}
