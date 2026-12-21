package com.tonywww.slashblade_sendims.mixin.port.client;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;


@Pseudo
@Mixin(targets = {"xaero.common.minimap.write.MinimapWriter"}, remap = false, priority = 650)
public abstract class MinimapWriterMixin {
    // This target needs a structural edit in PackMixinHooks during Mixin application.
}
