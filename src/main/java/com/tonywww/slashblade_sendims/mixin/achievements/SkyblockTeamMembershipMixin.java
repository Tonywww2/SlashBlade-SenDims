package com.tonywww.slashblade_sendims.mixin.achievements;

import com.tonywww.slashblade_sendims.api.achievement.SkyblockTeamObservationEvent;
import java.util.Collection;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "de.melanx.skyblockbuilder.data.Team", remap = false)
public abstract class SkyblockTeamMembershipMixin {
    @Shadow public abstract ServerLevel getLevel();
    @Shadow public abstract boolean isSpawn();

    // The shared spawn is handled by the world template check, not by transfer to the lobby.
    @Inject(method = "addPlayer(Ljava/util/UUID;)Z", at = @At("RETURN"))
    private void sendims$recordMember(UUID playerId, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && !isSpawn() && getLevel() != null) {
            SkyblockTeamObservationEvent.joined(getLevel(), this, playerId);
        }
    }

    @Inject(method = "addPlayers", at = @At("RETURN"))
    private void sendims$recordMembers(Collection<UUID> playerIds, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && !isSpawn() && getLevel() != null) {
            for (UUID playerId : playerIds) {
                SkyblockTeamObservationEvent.joined(getLevel(), this, playerId);
            }
        }
    }
}
