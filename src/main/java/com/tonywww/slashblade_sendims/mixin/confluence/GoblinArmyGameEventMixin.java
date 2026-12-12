package com.tonywww.slashblade_sendims.mixin.confluence;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.List;

/**
 * 哥布林军队改到深境二层：事件所在维度、实际刷怪的维度、自然触发时判定的玩家都换成深境二层。
 * 刷怪器仍挂在主世界上由主世界驱动；深境二层不存在时退回原版行为。
 */
@Pseudo
@Mixin(targets = "org.confluence.mod.common.gameevent.GoblinArmyGameEvent", remap = false)
public abstract class GoblinArmyGameEventMixin {
    @Unique
    private static ServerLevel sendims$deepRealm2(MinecraftServer server) {
        ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION,
                new ResourceLocation("sdbf", "deep_realm_level_2"));
        return server.getLevel(key);
    }

    @Redirect(
            method = "open(Lnet/minecraft/server/MinecraftServer;)V",
            at = @At(value = "INVOKE",
                    target = "Lorg/confluence/mod/util/OverworldUtils;getLevel(Lnet/minecraft/server/MinecraftServer;)Lnet/minecraft/server/level/ServerLevel;"),
            remap = false)
    private ServerLevel sendims$eventLevel(MinecraftServer server) {
        ServerLevel level = sendims$deepRealm2(server);
        return level != null ? level : server.overworld();
    }

    @ModifyArg(
            method = "lambda$new$0(Lnet/minecraft/server/level/ServerLevel;ZZ)I",
            at = @At(value = "INVOKE",
                    target = "Lorg/confluence/mod/common/gameevent/GameEventSystem;customSpawner(Lorg/confluence/mod/common/gameevent/GameEvent;Lnet/minecraft/server/level/ServerLevel;Ljava/util/Set;IIFLnet/minecraft/util/random/WeightedRandomList;Ljava/lang/String;Z)I"),
            index = 1,
            remap = false)
    private ServerLevel sendims$spawnLevel(ServerLevel level) {
        ServerLevel deep = sendims$deepRealm2(level.getServer());
        return deep != null ? deep : level;
    }

    @Redirect(
            method = "canStart()Z",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/server/players/PlayerList;m_11314_()Ljava/util/List;"),
            remap = false)
    private List<ServerPlayer> sendims$candidates(PlayerList list) {
        ServerLevel deep = sendims$deepRealm2(list.getServer());
        return deep != null ? deep.players() : list.getPlayers();
    }
}
