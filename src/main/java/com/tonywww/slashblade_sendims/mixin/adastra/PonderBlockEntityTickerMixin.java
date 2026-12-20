package com.tonywww.slashblade_sendims.mixin.adastra;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "earth.terrarium.adastra.common.blocks.base.BasicEntityBlock", remap = false)
public abstract class PonderBlockEntityTickerMixin {
    @Inject(method = "lambda$getTicker$2", at = @At("HEAD"), cancellable = true)
    private static void sdbf$skipSimulatedClientTick(Level tickerLevel, BlockState tickerState,
            Level level, BlockPos pos, BlockState state, BlockEntity blockEntity, CallbackInfo ci) {
        // PonderLevel reports client-side but cannot run Ad Astra's ClientLevel-only ticker.
        if (tickerLevel.isClientSide() && !(tickerLevel instanceof ClientLevel)) {
            ci.cancel();
        }
    }
}
