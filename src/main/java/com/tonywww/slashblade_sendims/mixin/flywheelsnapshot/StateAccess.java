package com.tonywww.slashblade_sendims.mixin.flywheelsnapshot;

import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RenderType.CompositeState.class)
public interface StateAccess {
    @Accessor("textureState") RenderStateShard.EmptyTextureStateShard sdbf$textureState();
}
