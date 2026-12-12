package com.tonywww.slashblade_sendims.mixin.achievements;

import com.tonywww.slashblade_sendims.api.achievement.AchievementObservations;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.telepathicgrunt.the_bumblezone.entities.mobs.BeeQueenEntity", remap = false)
public abstract class BeeQueenPrizeMixin {
    @Inject(method = {"lambda$mobInteract$5", "lambda$mobInteract$6"},
            at = @At(value = "FIELD",
                    target = "Lcom/telepathicgrunt/the_bumblezone/modules/PlayerDataModule;receivedEssencePrize:Z",
                    opcode = Opcodes.PUTFIELD, shift = At.Shift.AFTER))
    private void sendims$reportDirectPrize(ServerPlayer player, @Coerce Object data, CallbackInfo ci) {
        AchievementObservations.queenPrize(player);
    }

    @Inject(method = "lambda$tradeItemEntity$4",
            at = @At(value = "FIELD",
                    target = "Lcom/telepathicgrunt/the_bumblezone/modules/PlayerDataModule;receivedEssencePrize:Z",
                    opcode = Opcodes.PUTFIELD, shift = At.Shift.AFTER))
    private void sendims$reportTradePrize(Vec3 origin, Vec3 direction, ServerPlayer player,
                                          @Coerce Object data, CallbackInfo ci) {
        AchievementObservations.queenPrize(player);
    }
}
