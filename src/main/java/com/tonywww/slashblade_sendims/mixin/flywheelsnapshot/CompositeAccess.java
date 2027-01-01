package com.tonywww.slashblade_sendims.mixin.flywheelsnapshot;

import net.minecraft.client.renderer.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net.minecraft.client.renderer.RenderType$CompositeRenderType")
public interface CompositeAccess {
    @Accessor("state") RenderType.CompositeState sdbf$state();
}
