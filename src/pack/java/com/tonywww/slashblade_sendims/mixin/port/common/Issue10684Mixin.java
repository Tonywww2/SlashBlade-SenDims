package com.tonywww.slashblade_sendims.mixin.port.common;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;


@Pseudo
@Mixin(targets = {"dev.uncandango.alltheleaks.leaks.common.mods.forge.Issue10684"}, remap = false, priority = 650)
public abstract class Issue10684Mixin {
    // This target needs a structural edit in PackMixinHooks during Mixin application.
}
