package com.tonywww.slashblade_sendims.mixin.achievements;

import com.tonywww.slashblade_sendims.api.achievement.SkyblockTeamObservationEvent;
import net.minecraft.server.level.ServerLevel;
import org.apache.commons.lang3.tuple.Pair;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "de.melanx.skyblockbuilder.data.SkyblockSavedData", remap = false)
public abstract class SkyblockIslandCreationMixin {
    @Shadow public abstract ServerLevel getLevel();

    // Team NBT does not retain the template. Observe it before a creator can join.
    @Inject(method = "create", at = @At("RETURN"))
    private void sendims$recordIsland(String name, @Coerce Object template,
                                      CallbackInfoReturnable<Pair<?, ?>> cir) {
        ServerLevel level = getLevel();
        if (level != null && cir.getReturnValue() != null) {
            SkyblockTeamObservationEvent.created(level, cir.getReturnValue().getRight(), template);
        }
    }
}
