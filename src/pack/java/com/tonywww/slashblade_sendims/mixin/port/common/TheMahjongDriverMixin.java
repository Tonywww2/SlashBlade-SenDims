package com.tonywww.slashblade_sendims.mixin.port.common;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.themahjong.TheMahjongRound;
import com.themahjong.driver.PlayerAction;

@Pseudo
@Mixin(targets = {"com.themahjong.driver.TheMahjongDriver"}, remap = false, priority = 1000)
public abstract class TheMahjongDriverMixin {
    @Shadow public abstract TheMahjongRound currentRound();

    @Unique
    private static boolean sdbf$hasKanDoraSlot(TheMahjongRound round) {
        return round.revealedDoraCount() + round.pendingKanDoraReveals() < TheMahjongRound.MAX_DORA_INDICATORS;
    }

    @ModifyConstant(method = "computeClaimActions", constant = @Constant(intValue = 3, ordinal = 0))
    private int sdbf$gateDaiminkan(int count) {
        return sdbf$hasKanDoraSlot(currentRound()) ? count : Integer.MAX_VALUE;
    }

    // Recheck on the claim path. A queued action can outlive its original options.
    @ModifyExpressionValue(method = "advanceOnce", at = @At(value = "INVOKE", ordinal = 2,
            target = "Lcom/themahjong/driver/TheMahjongDriver;pollSeat(IDLjava/util/Set;)Lcom/themahjong/driver/PlayerAction;"))
    private PlayerAction sdbf$validateClaim(PlayerAction action) {
        return action instanceof PlayerAction.Daiminkan && !sdbf$hasKanDoraSlot(currentRound())
            ? PlayerAction.Pass.INSTANCE : action;
    }
}
