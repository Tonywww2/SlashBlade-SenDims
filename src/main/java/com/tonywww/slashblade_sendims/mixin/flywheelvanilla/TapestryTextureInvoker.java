package com.tonywww.slashblade_sendims.mixin.flywheelvanilla;

import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Invoker;

@Pseudo
@Mixin(targets = "party.lemons.biomemakeover.block.AbstractTapestryBlock", remap = false)
public interface TapestryTextureInvoker {
    @Invoker(value = "getRenderTexture", remap = false)
    ResourceLocation sdbf$tapestryTexture();
}
