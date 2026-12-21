package com.tonywww.slashblade_sendims.mixin.port.server;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;


@Pseudo
@Mixin(targets = {"org.confluence.terraentity.entity.npc.AbstractTerraNPC"}, remap = false, priority = 650)
public abstract class TerraNpcMixin {
    // This target needs a structural edit in PackMixinHooks during Mixin application.
}
