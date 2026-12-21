package com.tonywww.slashblade_sendims.mixin.port.common;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import net.minecraft.nbt.CompoundTag;
import com.tonywww.slashblade_sendims.compat.port.TetraKeys;

@Pseudo
@Mixin(targets = {"se.mickelus.tetra.items.modular.IModularItem"}, remap = false, priority = 1000)
public interface IModularItemMixin {
    @Redirect(method = "lambda$getDataCacheKey$8", at = @At(value = "INVOKE", target = "Lnet/minecraft/nbt/CompoundTag;toString()Ljava/lang/String;"))
    private String sdbf$cachedKey(CompoundTag tag) { return TetraKeys.key(tag); }
}
