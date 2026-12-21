package com.tonywww.slashblade_sendims.mixin.port.client;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;


@Pseudo
@Mixin(targets = {"net.tracen.umapyoi.compat.jei.JEIPlugin"}, remap = false, priority = 1000)
public abstract class JEIPluginMixin {
    @Inject(method = "registerItemSubtypes", at = @At(value = "FIELD",
            target = "Lnet/tracen/umapyoi/item/ItemRegistry;SKILL_BOOK:Lnet/minecraftforge/registries/RegistryObject;"), cancellable = true)
    private void sdbf$skipFinalBookInterpreter(CallbackInfo ci) { ci.cancel(); }
}
