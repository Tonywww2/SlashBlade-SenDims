package com.tonywww.slashblade_sendims.mixin.port.client;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;


@Pseudo
@Mixin(targets = {"net.minecraft.world.entity.Entity", "net.minecraft.world.level.block.entity.BlockEntity"}, remap = false, priority = 650)
public abstract class CinematicRendererMixin {
    // This target needs a structural edit in PackMixinHooks during Mixin application.
}
