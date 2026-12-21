package com.tonywww.slashblade_sendims.mixin.port.client;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import java.util.function.Supplier;
import mods.flammpfeil.slashblade.compat.playerAnim.VmdAnimation;

@Pseudo
@Mixin(targets = {"mods.flammpfeil.slashblade.compat.playerAnim.VmdAnimation"}, remap = false, priority = 1000)
public abstract class VmdAnimationMixin implements Supplier<Object> {
    @Override
    public Object get() { return ((VmdAnimation)(Object)this).getClone(); }
}
