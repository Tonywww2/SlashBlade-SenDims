package com.tonywww.slashblade_sendims.mixin.port.common;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;


@Pseudo
@Mixin(targets = {"com.davenonymous.bonsaitrees3.blocks.BonsaiPotBlock"}, remap = false, priority = 650)
public abstract class BonsaiPotBlockMixin {
    // This target needs a structural edit in PackMixinHooks during Mixin application.
}
