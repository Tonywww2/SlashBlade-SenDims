package com.tonywww.slashblade_sendims.mixin.port.server;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;


@Pseudo
@Mixin(targets = {"se.mickelus.tetra.blocks.multischematic.MultiblockSchematicBlock"}, remap = false, priority = 650)
public abstract class MultiblockSchematicBlockMixin {
    // This target needs a structural edit in PackMixinHooks during Mixin application.
}
