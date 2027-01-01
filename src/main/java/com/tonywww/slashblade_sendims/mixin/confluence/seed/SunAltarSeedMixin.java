package com.tonywww.slashblade_sendims.mixin.confluence.seed;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tonywww.slashblade_sendims.seed.SeedSurvival;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.aetherteam.aether.network.packet.serverbound.SunAltarUpdatePacket", remap = false)
public abstract class SunAltarSeedMixin {
    @Shadow public abstract int timeScale();

    @WrapOperation(method = "execute", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;m_8615_(J)V"))
    private void sendims$keepNight(ServerLevel level, long target, Operation<Void> original, Player player) {
        if (SeedSurvival.skipsNight(level, target, timeScale())) {
            player.displayClientMessage(Component.translatable("sdbf.seed.action.skip"), true);
        } else {
            original.call(level, target);
        }
    }
}
