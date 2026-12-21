package com.tonywww.slashblade_sendims.mixin.port.common;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;


@Pseudo
@Mixin(targets = {"org.cyclops.cyclopscore.infobook.InfoBookParser"}, remap = false, priority = 1000)
public abstract class InfoBookParserMixin {
    @Redirect(method = "getNodeResourceLocation", at = @At(value = "INVOKE", target = "Ljava/lang/String;trim()Ljava/lang/String;"))
    private static String sdbf$appendix(String text) {
        String id = text.trim();
        return "integrateddynamics:crafting/logic_director".equals(id) ? "sdbf:logic_director" : id;
    }
}
