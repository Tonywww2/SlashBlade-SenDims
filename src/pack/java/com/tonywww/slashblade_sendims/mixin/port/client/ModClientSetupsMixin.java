package com.tonywww.slashblade_sendims.mixin.port.client;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;


@Pseudo
@Mixin(targets = {"org.confluence.mod.client.event.ModClientSetups"}, remap = false, priority = 1000)
public abstract class ModClientSetupsMixin {
    @ModifyConstant(method = "asCustomModel", constant = @Constant(stringValue = "standalone"))
    private static String sdbf$inventoryVariant(String old) { return "inventory"; }
}
