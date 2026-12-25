package com.tonywww.slashblade_sendims.mixin.deeprealm4th;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import com.tonywww.slashblade_sendims.compat.deeprealm4th.FissurePlacement;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

@Pseudo
@Mixin(targets = {"com.tonywww.deeprealm4th.worldgen.surface.DecorationGuard"}, remap = false)
public abstract class DecorationGuardMixin {
    @Shadow @Final private boolean structure;

    // The fissure keeps its own closed shell, so its lower half may hang below the land.
    @Inject(method = "test", at = @At("HEAD"), cancellable = true)
    private void sdbf$allowFissure(BlockPos pos, BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (structure && FissurePlacement.active()) cir.setReturnValue(true);
    }
}
