package com.tonywww.slashblade_sendims.mixin.confluence;

import com.tonywww.slashblade_sendims.compat.confluence.ConfluenceSpawnContext;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 原版刷怪位置检查的开头和结尾：记录这次检查所在的维度，供 Confluence 的高度带判断使用。
 * 自然刷怪、刷怪笼、区块生成时的刷怪都经过这里。
 */
@Mixin(SpawnPlacements.class)
public abstract class SpawnPlacementsContextMixin {
    @Inject(method = "checkSpawnRules", at = @At("HEAD"))
    private static <T extends Entity> void sendims$enterConfluenceSpawnContext(EntityType<T> type, ServerLevelAccessor level,
            MobSpawnType spawnType, BlockPos pos, RandomSource random, CallbackInfoReturnable<Boolean> cir) {
        ConfluenceSpawnContext.enter(level);
    }

    @Inject(method = "checkSpawnRules", at = @At("RETURN"))
    private static <T extends Entity> void sendims$exitConfluenceSpawnContext(EntityType<T> type, ServerLevelAccessor level,
            MobSpawnType spawnType, BlockPos pos, RandomSource random, CallbackInfoReturnable<Boolean> cir) {
        ConfluenceSpawnContext.exit();
    }
}
