package com.tonywww.slashblade_sendims.mixin.port.server;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;


@Pseudo
@Mixin(targets = {"net.minecraft.world.level.levelgen.Aquifer$NoiseBasedAquifer"}, remap = false, priority = 650)
public abstract class FrostAquiferMixin {
    // This target needs a structural edit in PackMixinHooks during Mixin application.
}
