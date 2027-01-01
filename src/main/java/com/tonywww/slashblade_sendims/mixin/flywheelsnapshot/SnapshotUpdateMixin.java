package com.tonywww.slashblade_sendims.mixin.flywheelsnapshot;

import com.tonywww.slashblade_sendims.client.flywheel.SdbfVisuals;
import com.tonywww.slashblade_sendims.client.flywheel.snapshot.SnapshotVisuals;
import com.tonywww.slashblade_sendims.client.performance.StaticShadowCache;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class SnapshotUpdateMixin {
    @Inject(method = {"handleBlockEntityData", "m_7545_"}, at = @At("RETURN"), remap = false, require = 0)
    private void sdbf$invalidate(ClientboundBlockEntityDataPacket packet, CallbackInfo ci) {
        var level = Minecraft.getInstance().level;
        if (level != null && level.hasChunkAt(packet.getPos())) {
            var owner = level.getBlockEntity(packet.getPos());
            if (owner != null) {
                StaticShadowCache.dirty(owner);
                if (SdbfVisuals.snapshotsEnabled()) SnapshotVisuals.dirty(owner);
            }
        }
    }
}
