package com.tonywww.slashblade_sendims.client.performance;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.chunk.ChunkStatus;

/** A chunk-local negative check. Positive results always use Twilight Forest's own rumble code. */
public interface BeanstalkPresence {
    boolean sdbf$mayHaveBeanstalk();

    static boolean nearby() {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return true;
        var source = mc.level.getChunkSource();
        double x = mc.player.getX(), z = mc.player.getZ();
        // TF truncates before shifting, which matters around negative fractional coordinates.
        for (int dx = -16; dx <= 16; dx += 16) {
            for (int dz = -16; dz <= 16; dz += 16) {
                var chunk = source.getChunk((int)(x + dx) >> 4, (int)(z + dz) >> 4, ChunkStatus.FULL, false);
                if (chunk != null && (!(chunk instanceof BeanstalkPresence view) || view.sdbf$mayHaveBeanstalk())) {
                    return true;
                }
            }
        }
        return false;
    }
}
