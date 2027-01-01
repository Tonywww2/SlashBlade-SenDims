package com.tonywww.slashblade_sendims.mixin.confluence.seed;

import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The original biome replacement is superseded by generation-time bee groves. */
@Mixin(targets = "org.confluence.mod.util.OverworldUtils", remap = false)
public abstract class BeeBiomeMixin {
    @Shadow private static boolean notTheBees;

    @Inject(method = "open", at = @At("RETURN"))
    private static void sendims$keepBiomes(MinecraftServer server, CallbackInfo ci) {
        notTheBees = false;
    }
}
