package com.tonywww.slashblade_sendims.mixin.minecraft;

import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Camera.class)
public interface ArtCameraAccess {
    @Invoker("setPosition")
    void sendims$moveView(Vec3 position);
}
