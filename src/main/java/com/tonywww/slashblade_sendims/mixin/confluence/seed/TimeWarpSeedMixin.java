package com.tonywww.slashblade_sendims.mixin.confluence.seed;

import com.tonywww.slashblade_sendims.seed.SeedSurvival;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.brandon3055.draconicevolution.blocks.tileentity.TileCelestialManipulator", remap = false)
public abstract class TimeWarpSeedMixin {
    // Stop the warp before the machine starts drawing power. Leave weather controls unchanged.
    @Inject(method = "startTimeWarp", at = @At("HEAD"), cancellable = true)
    private void sendims$keepNight(long target, CallbackInfo ci) {
        if (SeedSurvival.skipsNight(((BlockEntity)(Object)this).getLevel(), target, 24000)) ci.cancel();
    }
}
