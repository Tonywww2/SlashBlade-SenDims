package com.tonywww.slashblade_sendims.mixin.confluence.seed;

import com.tonywww.slashblade_sendims.seed.SeedRules;
import net.minecraft.server.level.ServerPlayer;
import org.confluence.mod.common.data.saved.KillBoard;
import org.confluence.mod.common.entity.npc.BaseNPC;
import org.confluence.mod.common.init.entity.BossEntities;
import org.confluence.mod.common.init.entity.NpcEntities;
import org.confluence.mod.mixed.IWorldOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "org.confluence.mod.common.entity.npc.trade.conditions.WorldFlagCondition", remap = false)
public abstract class SolutionTradeMixin {
    @Shadow public abstract long flag();

    // Only unwrap the two negated seed flags. The biome, moon, graduate and evil checks remain in the offer.
    @Inject(method = "test", at = @At("RETURN"), cancellable = true, require = 1)
    private void sendims$restoreSolutions(ServerPlayer player, BaseNPC npc, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() || (flag() != IWorldOptions.DDU_MASK && flag() != IWorldOptions.GFB_MASK)) return;
        if (npc != null && (npc.getType() == NpcEntities.STEAMPUNKER.get() || npc.getType() == NpcEntities.TRUFFLE.get())
                && SeedRules.anchored(player) && KillBoard.INSTANCE.isDefeated(BossEntities.PLANTERA.get())) {
            cir.setReturnValue(false);
        }
    }
}
