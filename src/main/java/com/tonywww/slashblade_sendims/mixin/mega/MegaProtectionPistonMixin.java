package com.tonywww.slashblade_sendims.mixin.mega;

import com.tonywww.slashblade_sendims.worldgen.mega.MegaProtectionBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.piston.PistonStructureResolver;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PistonStructureResolver.class)
public abstract class MegaProtectionPistonMixin {
    @Shadow @Final private Level level;

    // Reuse the vanilla result. Resolving twice can load additional slime branches.
    @Inject(method = "resolve", at = @At("RETURN"), cancellable = true)
    private void sendims$checkPiston(CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue() || !(level instanceof ServerLevel server) || !server.getServer().isSameThread()) return;
        var resolver = (PistonStructureResolver) (Object) this;
        for (BlockPos p : resolver.getToPush()) {
            if (MegaProtectionBlocks.protectedCell(server, p)
                    || MegaProtectionBlocks.protectedCell(server, p.relative(resolver.getPushDirection()))) {
                cir.setReturnValue(false);
                return;
            }
        }
        for (BlockPos p : resolver.getToDestroy()) {
            if (MegaProtectionBlocks.protectedCell(server, p)) {
                cir.setReturnValue(false);
                return;
            }
        }
    }
}
