package com.tonywww.slashblade_sendims.ritual;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Server-thread state for the three-hit bedrock tool. Each reload owns its own instance. */
public final class BedrockBreach {
    private record Hit(ServerLevel level, BlockPos pos, int tick, int count) {}
    private final Map<UUID, Hit> hits = new HashMap<>();
    private final int timeout;

    public BedrockBreach(int timeout) {
        this.timeout = timeout;
    }

    private static void crack(ServerLevel level, BlockPos pos, int stage) {
        int id = pos.getX() * 73856093 ^ pos.getY() * 19349663 ^ pos.getZ() * 83492791;
        level.destroyBlockProgress(-1 - Math.abs(id % 1000000), pos, stage);
    }

    public void clearCrack(ServerLevel level, BlockPos pos) {
        crack(level, pos, -1);
    }

    public int strike(ServerPlayer player, BlockPos pos) {
        ServerLevel level = player.serverLevel();
        int now = level.getServer().getTickCount();
        Hit old = hits.remove(player.getUUID());
        int count = 1;
        if (old != null) {
            if (old.level == level && old.pos.equals(pos) && now - old.tick <= timeout) count += old.count;
            else clearCrack(old.level, old.pos);
        }
        if (count < 3) hits.put(player.getUUID(), new Hit(level, pos.immutable(), now, count));
        crack(level, pos, count * 3);
        return count;
    }

    /** Older scheduled callbacks must not clear a more recent hit. */
    public void expire(UUID player) {
        Hit hit = hits.get(player);
        if (hit != null && hit.level.getServer().getTickCount() - hit.tick > timeout) {
            hits.remove(player);
            clearCrack(hit.level, hit.pos);
        }
    }

    public boolean travel(ServerPlayer player, ServerLevel target) {
        if (target == null || player.hasDisconnected() || !player.isAlive()) return false;
        double x = player.getX(), y = player.getY() + 150, z = player.getZ();
        BlockPos center = BlockPos.containing(x, y, z);
        if (target.isOutsideBuildHeight(center.below(3)) || target.isOutsideBuildHeight(center.above())
                || !target.getWorldBorder().isWithinBounds(center)) return false;
        player.teleportTo(target, x, y, z, player.getYRot(), player.getXRot());
        if (player.level() != target) return false;
        for (int dx = -2; dx < 2; dx++) {
            for (int dz = -2; dz < 2; dz++) {
                for (int dy = -2; dy < 2; dy++) target.removeBlock(center.offset(dx, dy, dz), true);
                target.setBlock(center.offset(dx, -3, dz), Blocks.OBSIDIAN.defaultBlockState(), 2);
            }
        }
        return true;
    }
}
