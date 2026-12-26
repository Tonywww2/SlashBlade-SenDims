package com.tonywww.slashblade_sendims.events;

import de.melanx.skyblockbuilder.data.SkyblockSavedData;
import de.melanx.skyblockbuilder.data.Team;
import de.melanx.skyblockbuilder.util.WorldUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;

import java.util.Set;

/** Resolves a living player's return without changing their saved spawn or simulating a death. */
final class OverworldReturn {
    private OverworldReturn() {}

    static void sendHome(ServerPlayer player) {
        if (personalSpawn(player)) return;
        if (ModList.get().isLoaded("skyblockbuilder") && Islands.returnToIsland(player)) return;

        ServerLevel level = player.server.overworld();
        BlockPos spawn = level.getSharedSpawnPos();
        float angle = level.getSharedSpawnAngle();
        if (nearby(player, level, spawn, angle)) return;

        // The spawn column may have been rebuilt above the saved height.
        for (BlockPos column : BlockPos.withinManhattan(spawn, 2, 0, 2)) {
            if (!level.getWorldBorder().isWithinBounds(column)) continue;
            BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
            if (safeSpot(player, level, top, angle)) return;
        }

        // No remaining island or walkable surface. Keep the player above the barrier
        // without placing or destroying any blocks in the world.
        int y = Math.max(level.getMaxBuildHeight(), WorldAccess.BARRIER_Y + 2);
        teleport(player, level, Vec3.atBottomCenterOf(spawn.atY(y)), angle);
    }

    private static boolean personalSpawn(ServerPlayer player) {
        BlockPos spawn = player.getRespawnPosition();
        if (spawn == null) return false;
        ServerLevel level = player.server.getLevel(player.getRespawnDimension());
        if (level == null || !level.isInWorldBounds(spawn) || !level.getWorldBorder().isWithinBounds(spawn)) {
            return false;
        }

        // The final argument means the player is alive. Vanilla checks the anchor's
        // charge and searches for a stand-up position, but doesn't spend a charge.
        float angle = player.getRespawnAngle();
        Vec3 feet = Player.findRespawnPositionAndUseSpawnBlock(
                level, spawn, angle, player.isRespawnForced(), true).orElse(null);
        if (feet == null || !allowed(level, feet)) return false;
        // A forced /spawnpoint may still resolve to air after the island is dismantled.
        if (player.isRespawnForced() && level.dimension() == Level.OVERWORLD && !hasLanding(level, feet)) {
            return false;
        }

        var state = level.getBlockState(spawn);
        if (state.is(BlockTags.BEDS) || state.getBlock() instanceof RespawnAnchorBlock) {
            Vec3 facing = Vec3.atBottomCenterOf(spawn).subtract(feet);
            angle = (float) Mth.wrapDegrees(Mth.atan2(facing.z, facing.x) * Mth.RAD_TO_DEG - 90.0D);
        }
        return teleport(player, level, feet, angle);
    }

    private static boolean hasLanding(ServerLevel level, Vec3 feet) {
        BlockPos.MutableBlockPos below = BlockPos.containing(feet).mutable();
        while (below.getY() >= WorldAccess.BARRIER_Y) {
            below.move(Direction.DOWN);
            var state = level.getBlockState(below);
            if (!state.getCollisionShape(level, below).isEmpty() || state.getFluidState().is(FluidTags.WATER)) {
                return true;
            }
        }
        return false;
    }

    private static boolean allowed(ServerLevel level, Vec3 feet) {
        return (level.dimension() != Level.OVERWORLD || feet.y >= WorldAccess.BARRIER_Y)
                && level.getWorldBorder().isWithinBounds(feet.x, feet.z);
    }

    private static boolean nearby(ServerPlayer player, ServerLevel level, BlockPos center, float angle) {
        // Only the failure path searches a small neighbourhood, never the whole island.
        for (BlockPos pos : BlockPos.withinManhattan(center, 2, 2, 2)) {
            if (safeSpot(player, level, pos, angle)) return true;
        }
        return false;
    }

    private static boolean safeSpot(ServerPlayer player, ServerLevel level, BlockPos pos, float angle) {
        if ((level.dimension() == Level.OVERWORLD && pos.getY() < WorldAccess.BARRIER_Y)
                || !level.isInWorldBounds(pos) || !level.getWorldBorder().isWithinBounds(pos)) return false;
        Vec3 feet = DismountHelper.findSafeDismountLocation(EntityType.PLAYER, level, pos, true);
        return feet != null && allowed(level, feet) && teleport(player, level, feet, angle);
    }

    private static boolean teleport(ServerPlayer player, ServerLevel level, Vec3 feet, float angle) {
        // Use the server teleport path with its chunk ticket, dismount and Forge travel hook.
        if (!player.teleportTo(level, feet.x, feet.y, feet.z, Set.of(), angle, 0.0F)
                || player.serverLevel() != level) return false; // dimension travel was vetoed
        if (player.isFallFlying()) player.stopFallFlying();
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        player.resetFallDistance();
        return true;
    }

    // Keep the optional API out of the class that handles the normal respawn path.
    private static final class Islands {
        static boolean returnToIsland(ServerPlayer player) {
            if (!WorldUtil.isSkyblock(player.serverLevel())) return false;
            ServerLevel level = WorldUtil.getConfiguredLevel(player.server);
            if (level == null) return false;
            SkyblockSavedData data = SkyblockSavedData.get(level);
            Team own = data.getTeamFromPlayer(player);
            if (own != null && visit(player, level, own)) return true;
            Team common = data.getSpawnOption().orElse(null);
            return common != null && common != own && visit(player, level, common);
        }

        private static boolean visit(ServerPlayer player, ServerLevel level, Team team) {
            // WorldUtil.teleportToIsland also sets a new forced respawn. Read the
            // team's points directly so a temporarily obstructed bed stays bound.
            var spawns = team.getPossibleSpawns();
            if (spawns.isEmpty()) spawns = team.getDefaultPossibleSpawns();
            for (var spawn : spawns) {
                BlockPos pos = spawn.pos();
                Vec3 feet = Vec3.atBottomCenterOf(pos).add(0, 0.2D, 0);
                if (allowed(level, feet) && WorldUtil.isValidSpawn(level, pos)) {
                    return teleport(player, level, feet, spawn.direction().getYRot());
                }
            }
            // Template spawn points can be well above and to the side of the island origin.
            if (!spawns.isEmpty()) {
                var first = spawns.iterator().next();
                if (nearby(player, level, first.pos(), first.direction().getYRot())) return true;
            }
            return team.getIsland() != null
                    && nearby(player, level, team.getIsland().getCenter(), level.getSharedSpawnAngle());
        }
    }
}
