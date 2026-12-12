package com.tonywww.slashblade_sendims.mixin.confluence;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 深境一层、二层里的事件刷怪位置：原版取这一格的最高地面，深境二层会落在树冠顶上，深境一层（有顶）会落在最上层的洞穴；
 * 改为以水平最近的玩家高度为准，上下 16 格内找两格高的空位（脚下实心、没有液体），找不到就不刷这一只。
 * 只改生成那一步：先照原版算出 x、z，深境一层、二层里再重新取高度。
 * 其他维度保持原样。
 */
@Pseudo
@Mixin(targets = "org.confluence.mod.common.gameevent.GameEventSystem", remap = false)
public abstract class GameEventSystemMixin {
    @Unique
    private static final int SENDIMS$SEARCH_RANGE = 16;

    @Unique
    private static boolean sendims$isDeepRealm(ServerLevel level) {
        String dimension = level.dimension().location().toString();
        return "sdbf:deep_realm_level_1".equals(dimension) || "sdbf:deep_realm_level_2".equals(dimension);
    }

    @Unique
    private static boolean sendims$canStand(ServerLevel level, EntityType<?> type, BlockPos pos) {
        if (pos.getY() <= level.getMinBuildHeight() || pos.getY() + 1 >= level.getMaxBuildHeight()) {
            return false;
        }
        BlockPos below = pos.below();
        if (!level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) {
            return false;
        }
        if (!level.getFluidState(pos).isEmpty() || !level.getFluidState(pos.above()).isEmpty()) {
            return false;
        }
        return level.noCollision(type.getAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5));
    }

    @Redirect(
            method = "customSpawner(Lorg/confluence/mod/common/gameevent/GameEvent;Lnet/minecraft/server/level/ServerLevel;Ljava/util/Set;IIFLnet/minecraft/util/random/WeightedRandomList;Ljava/lang/String;Z)I",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/EntityType;m_262496_(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/MobSpawnType;)Lnet/minecraft/world/entity/Entity;"),
            remap = false)
    private static Entity sendims$spawn(EntityType<?> type, ServerLevel level, BlockPos pos, MobSpawnType spawnType) {
        if (!sendims$isDeepRealm(level)) {
            return type.spawn(level, pos, spawnType);
        }
        BlockPos target = sendims$findSpawnPos(level, type, pos.getX(), pos.getZ());
        return target == null ? null : type.spawn(level, target, spawnType);
    }

    @Unique
    private static BlockPos sendims$findSpawnPos(ServerLevel level, EntityType<?> type, int x, int z) {
        ServerPlayer nearest = null;
        double best = Double.MAX_VALUE;
        for (ServerPlayer player : level.players()) {
            double dx = player.getX() - x;
            double dz = player.getZ() - z;
            double dist = dx * dx + dz * dz;
            if (dist < best) {
                best = dist;
                nearest = player;
            }
        }
        if (nearest == null) {
            return null;
        }
        int baseY = nearest.blockPosition().getY();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dy = 0; dy <= SENDIMS$SEARCH_RANGE; dy++) {
            pos.set(x, baseY + dy, z);
            if (sendims$canStand(level, type, pos)) {
                return pos.immutable();
            }
            if (dy > 0) {
                pos.set(x, baseY - dy, z);
                if (sendims$canStand(level, type, pos)) {
                    return pos.immutable();
                }
            }
        }
        return null;
    }
}
