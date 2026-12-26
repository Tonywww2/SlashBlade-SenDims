package com.tonywww.slashblade_sendims.mixin.sgjourney;

import java.util.function.Supplier;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.povstalec.sgjourney.api.dhd.BlockEntityDHD;
import net.povstalec.sgjourney.api.dhd.DHD;
import net.povstalec.sgjourney.api.stargate.DHDControlledStargate;
import net.povstalec.sgjourney.common.block_entities.dhd.AbstractDHDEntity;
import net.povstalec.sgjourney.common.misc.LocatorHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * 区块重新加载后，DHD 找回原来的星门。
 * 星门网络会一直缓存已卸载的旧 DHD，重新加载的 DHD 因此把星门当成被占用，提示“DHD 未连接星门”。
 * SGJourney 0.6.55 和 0.6.56 都有这个问题，上游已在 0.6.57 开发版修复，更新后可以删除。
 */
@Mixin(value = AbstractDHDEntity.class, remap = false)
public abstract class ReloadedDhdMixin extends BlockEntity {
    @Shadow protected int maxConnectionDistance;

    private ReloadedDhdMixin() {
        super(null, null, null);
    }

    @ModifyArg(method = "setupAutoCache", at = @At(value = "INVOKE", ordinal = 1,
            target = "Lnet/povstalec/sgjourney/common/misc/AutoCache$Receiver;setFetch(Ljava/util/function/Supplier;)V"))
    private Supplier<DHDControlledStargate> sdbf$findStargate(Supplier<DHDControlledStargate> original) {
        return () -> LocatorHelper.getNearestCapability(DHDControlledStargate.DHD_CONTROLLED_STARGATE_CAPABILITY,
                level, worldPosition, maxConnectionDistance, stargate -> {
                    DHD cached = stargate.controllerCache().getCached();
                    return cached == null || cached instanceof BlockEntityDHD<?> old && old.getBlockPos().equals(worldPosition);
                });
    }
}
