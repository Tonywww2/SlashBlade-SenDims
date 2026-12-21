package com.tonywww.slashblade_sendims.mixin.port.client;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import java.util.Set;
import java.util.Collections;
import com.google.common.collect.MapMaker;
import net.minecraft.world.inventory.AbstractContainerMenu;

@Pseudo
@Mixin(targets = {"mezz.jei.library.recipes.RecipeTransferManager"}, remap = false, priority = 1000)
public abstract class RecipeTransferManagerMixin {
    @Shadow @Final @Mutable private Set<AbstractContainerMenu> unsupportedContainers;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void sdbf$weakMenuKeys(CallbackInfo ci) {
        unsupportedContainers = Collections.newSetFromMap(new MapMaker().weakKeys().makeMap());
    }
}
