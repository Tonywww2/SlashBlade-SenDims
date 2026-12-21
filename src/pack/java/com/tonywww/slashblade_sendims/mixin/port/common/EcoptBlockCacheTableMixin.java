package com.tonywww.slashblade_sendims.mixin.port.common;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;


@Pseudo
@Mixin(targets = {"first.ecopt.EcoptBlockCache$Table"}, remap = false, priority = 650)
public abstract class EcoptBlockCacheTableMixin {
    // This target needs a structural edit in PackMixinHooks during Mixin application.
}
