package com.tonywww.slashblade_sendims.mixin.mega;

import com.tonywww.slashblade_sendims.worldgen.mega.MegaProtectionBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "de.maxhenkel.gravestone.GraveUtils", remap = false)
public abstract class MegaProtectionGraveMixin {
    @Inject(method = "getGraveStoneLocation", at = @At("RETURN"), cancellable = true, remap = false)
    private static void sendims$keepWalkwayClear(Level world, BlockPos death,
                                                 CallbackInfoReturnable<BlockPos> cir) {
        if (world instanceof ServerLevel level && level.getServer().isSameThread()) {
            BlockPos original = cir.getReturnValue();
            BlockPos safe = MegaProtectionBlocks.graveSite(level, original);
            if (safe != original) cir.setReturnValue(safe);
        }
    }
}
