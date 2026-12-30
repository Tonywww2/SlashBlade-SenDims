package com.tonywww.slashblade_sendims.mixin.confluence;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import com.tonywww.slashblade_sendims.compat.confluence.ConfluenceBossDimensions;
import com.tonywww.slashblade_sendims.compat.confluence.ConfluenceBossTime;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.level.LevelAccessor;
import org.confluence.mod.util.OverworldUtils;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;
import java.util.Map;

/**
 * 事件仍由主世界的 19:30 驱动，沿用汇流的祭坛、击杀进度、概率及延时。
 * 排队和到时分别查询深二玩家，避免换维后在主世界刷出，或让其他首领的队列跟着换维。
 */
@Pseudo
@Mixin(targets = "org.confluence.mod.common.data.spawner.BossDelaySpawner", remap = false)
public abstract class MechanicalBossSpawnerMixin {
    @Shadow @Final public static ResourceLocation MECH_SPAWN_ID;
    @Unique private static final String SENDIMS$PLAYERS = "Lnet/minecraft/server/level/ServerLevel;m_6907_()Ljava/util/List;";

    @Unique
    private static List<ServerPlayer> sendims$candidates(ServerLevel clock) {
        ServerLevel deep = clock.getServer().getLevel(ConfluenceBossDimensions.DEEP_TWO);
        if (deep == null) return List.of();
        return deep.players().stream().filter(player -> player.isAlive() && !player.isSpectator()
                && !OverworldUtils.belowSurface(player.getY())).toList();
    }

    @WrapOperation(method = "spawnMech", at = @At(value = "INVOKE", target = SENDIMS$PLAYERS), require = 1)
    private static List<ServerPlayer> sendims$selectDeepTwo(ServerLevel clock, Operation<List<ServerPlayer>> original) {
        return sendims$candidates(clock);
    }

    @WrapOperation(method = "spawnMech", require = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/players/PlayerList;m_240416_(Lnet/minecraft/network/chat/Component;Z)V"))
    private static void sendims$warnDeepTwo(PlayerList players, Component message, boolean overlay, Operation<Void> original) {
        ServerLevel deep = players.getServer().getLevel(ConfluenceBossDimensions.DEEP_TWO);
        if (deep == null) return;
        for (ServerPlayer player : deep.players()) player.sendSystemMessage(message, overlay);
    }

    @WrapOperation(method = "tick", require = 1,
            at = @At(value = "INVOKE", target = "Ljava/util/Map$Entry;getValue()Ljava/lang/Object;"))
    private Object sendims$identifyQueueEntry(Map.Entry<?, ?> entry, Operation<Object> original,
                                              @Share("mechanical") LocalBooleanRef mechanical) {
        mechanical.set(MECH_SPAWN_ID.equals(entry.getKey()));
        return original.call(entry);
    }

    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = SENDIMS$PLAYERS), require = 1)
    private List<ServerPlayer> sendims$delayedCandidates(ServerLevel clock, Operation<List<ServerPlayer>> original,
                                                        @Share("mechanical") LocalBooleanRef mechanical) {
        return mechanical.get() ? sendims$candidates(clock) : original.call(clock);
    }

    @WrapOperation(method = "lambda$spawnMech$7", at = @At(value = "INVOKE", target = ConfluenceBossTime.IS_DAY), require = 1)
    private static boolean sendims$ignoreDawnInDeepTwo(LevelAccessor level, Operation<Boolean> original) {
        return !ConfluenceBossTime.isTimeless(level) && original.call(level);
    }
}
