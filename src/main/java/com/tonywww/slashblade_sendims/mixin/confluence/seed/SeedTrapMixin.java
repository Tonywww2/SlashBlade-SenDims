package com.tonywww.slashblade_sendims.mixin.confluence.seed;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Pseudo
@Mixin(targets = "org.confluence.mod.common.worldgen.secret_seed.NoTraps", remap = false)
public abstract class SeedTrapMixin {
    // NoTraps filters mobs from *all* blasts, including unrelated TNT. Only seed blasts need filtering.
    @Inject(method = "entityInvulnerableToExplosion", at = @At("HEAD"), cancellable = true)
    private static void sendims$allowNormalExplosions(Level level, List<Entity> entities, CallbackInfo ci) {
        ci.cancel();
    }
}
