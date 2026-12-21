package com.tonywww.slashblade_sendims.mixin.port.server;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;


@Pseudo
@Mixin(targets = {"com.yungnickyoung.minecraft.yungscavebiomes.world.NoiseSamplerBiomeHolder"}, remap = false, priority = 1000)
public interface NoiseSamplerBiomeHolderMixin {
    default net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> getLevel() { return null; }
}
