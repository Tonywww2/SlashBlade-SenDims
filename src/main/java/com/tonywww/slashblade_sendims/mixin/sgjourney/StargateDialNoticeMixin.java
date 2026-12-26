package com.tonywww.slashblade_sendims.mixin.sgjourney;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.compat.sgjourney.StargateDialNotice;
import net.povstalec.sgjourney.common.block_entities.stargate.AbstractStargateEntity;
import net.povstalec.sgjourney.common.sgjourney.Address;
import net.povstalec.sgjourney.common.sgjourney.Dialing;
import net.povstalec.sgjourney.common.sgjourney.StargateInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** 所有拨号（DHD、红石、接口）都经过 engageStargate(boolean, Action)，在这里取得结果并提示玩家。 */
@Mixin(value = AbstractStargateEntity.class, remap = false)
public abstract class StargateDialNoticeMixin {
    @Unique
    private static final String sendims$ENGAGE = "engageStargate(ZLnet/povstalec/sgjourney/common/sgjourney/Dialing$Action;)"
            + "Lnet/povstalec/sgjourney/common/sgjourney/StargateInfo$FeedbackMessage;";

    /** 拨号途中的异常原本到不了玩家：DHD 按键由网络包触发，异常会被 Forge 丢弃；红石拨号时则会让服务器崩溃。 */
    @WrapOperation(method = sendims$ENGAGE, at = @At(value = "INVOKE",
            target = "Lnet/povstalec/sgjourney/common/block_entities/stargate/AbstractStargateEntity;engageStargate("
                    + "Lnet/povstalec/sgjourney/common/sgjourney/Address;ZLnet/povstalec/sgjourney/common/sgjourney/Dialing$Action;)"
                    + "Lnet/povstalec/sgjourney/common/sgjourney/StargateInfo$FeedbackMessage;"))
    private StargateInfo.FeedbackMessage sendims$reportException(AbstractStargateEntity<?> gate, Address address, boolean doKawoosh,
                                                                Dialing.Action action, Operation<StargateInfo.FeedbackMessage> original) {
        try {
            return original.call(gate, address, doKawoosh, action);
        } catch (RuntimeException | LinkageError e) {
            SenDims.LOGGER.error("Stargate at {} in {} failed to dial {}", gate.getBlockPos().toShortString(),
                    gate.getLevel().dimension().location(), address, e);
            StargateInfo.FeedbackMessage error = StargateInfo.Feedback.UNKNOWN_ERROR.withInfo();
            return action.simulate() ? error : gate.resetStargate(error);
        }
    }

    @ModifyExpressionValue(method = sendims$ENGAGE, at = @At(value = "INVOKE",
            target = "Lnet/povstalec/sgjourney/common/block_entities/stargate/AbstractStargateEntity;makeDialAttempt("
                    + "Lnet/povstalec/sgjourney/common/sgjourney/StargateInfo$FeedbackMessage;)"
                    + "Lnet/povstalec/sgjourney/common/sgjourney/StargateInfo$FeedbackMessage;"))
    private StargateInfo.FeedbackMessage sendims$notifyPlayers(StargateInfo.FeedbackMessage result, boolean doKawoosh, Dialing.Action action) {
        if (!action.simulate()) {
            AbstractStargateEntity<?> gate = (AbstractStargateEntity<?>) (Object) this;
            StargateDialNotice.result(gate.getLevel(), gate.getCenter(), result);
        }
        return result;
    }
}
