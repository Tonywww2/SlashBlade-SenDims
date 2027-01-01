package com.tonywww.slashblade_sendims.mixin.flywheelsnapshot;

import net.minecraft.client.renderer.RenderStateShard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RenderStateShard.TextureStateShard.class)
public interface TextureAccess {
    @Accessor("texture") java.util.Optional<net.minecraft.resources.ResourceLocation> sdbf$texture();
}
