package com.tonywww.slashblade_sendims.mixin.confluence.seed;

import net.minecraft.server.MinecraftServer;
import org.confluence.mod.common.worldgen.secret_seed.SecretSeed;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Keep the injector on its normal overworld path, including drunk-world evil regions. */
@Mixin(targets = "org.confluence.mod.common.worldgen.biome.injector.ConfluenceBiomeInjector", remap = false)
public abstract class BeeInjectorMixin {
    @Redirect(method = "install", at = @At(value = "INVOKE",
            target = "Lorg/confluence/mod/common/worldgen/secret_seed/SecretSeed;match(Lnet/minecraft/server/MinecraftServer;)Z"))
    private static boolean sendims$keepRegions(SecretSeed seed, MinecraftServer server) {
        return seed != org.confluence.mod.common.init.ModSecretSeeds.NOT_THE_BEES && seed.match(server);
    }
}
