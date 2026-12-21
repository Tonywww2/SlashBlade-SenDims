package com.tonywww.slashblade_sendims.mixin.port.client;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;

@Pseudo
@Mixin(targets = {"se.mickelus.tetra.items.modular.impl.shield.ModularShieldItem$1"}, remap = false, priority = 1000)
public abstract class ModularShieldItem1Mixin {
    @Inject(method = "getCustomRenderer", at = @At("HEAD"), cancellable = true)
    private void sdbf$defaultShieldRenderer(CallbackInfoReturnable<BlockEntityWithoutLevelRenderer> ci) {
        ci.setReturnValue(IClientItemExtensions.DEFAULT.getCustomRenderer());
    }
}
