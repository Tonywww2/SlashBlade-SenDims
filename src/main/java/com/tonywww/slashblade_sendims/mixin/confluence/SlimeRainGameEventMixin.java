package com.tonywww.slashblade_sendims.mixin.confluence;

import com.tonywww.slashblade_sendims.compat.confluence.ConfluenceEventCompat;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.MobSpawnSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 史莱姆雨同时在主世界（空岛）、暮色森林和天境发生：
 * <ul>
 *   <li>开始和结束仍按主世界的时间和天气；自然开始时判定的玩家只看这三个维度（原版是全服玩家）。</li>
 *   <li>主世界照常刷；每 tick 再在暮色森林和天境各跑一次同样的刷怪（见 ConfluenceEventCompat.slimeRainTick），
 *       每个维度单独记录刷出的史莱姆。</li>
 *   <li>不再召唤史莱姆王：不统计击杀数。原版到数后在主世界随机玩家附近召唤，主世界没人时会报错。</li>
 *   <li>结束时和原版一样只清空记录（史莱姆留下）；服务器关闭时清掉。</li>
 * </ul>
 */
@Pseudo
@Mixin(targets = "org.confluence.mod.common.gameevent.SlimeRainGameEvent", remap = false)
public abstract class SlimeRainGameEventMixin {
    @Shadow
    private MinecraftServer server;

    @Shadow
    private int duration;

    @Shadow
    private WeightedRandomList<MobSpawnSettings.SpawnerData> spawnerData;

    @Unique
    private Set<Entity> sendims$twilightSpawned;

    @Unique
    private Set<Entity> sendims$aetherSpawned;

    @Unique
    private Set<Entity> sendims$twilightSpawned() {
        if (this.sendims$twilightSpawned == null) {
            this.sendims$twilightSpawned = new HashSet<>();
        }
        return this.sendims$twilightSpawned;
    }

    @Unique
    private Set<Entity> sendims$aetherSpawned() {
        if (this.sendims$aetherSpawned == null) {
            this.sendims$aetherSpawned = new HashSet<>();
        }
        return this.sendims$aetherSpawned;
    }

    @Inject(method = "tick()V", at = @At("HEAD"), remap = false)
    private void sendims$rainInExtraDimensions(CallbackInfo ci) {
        if (this.duration <= 0 || this.server == null) {
            return;
        }
        ServerLevel twilight = this.server.getLevel(ConfluenceEventCompat.TWILIGHT_FOREST);
        if (twilight != null) {
            ConfluenceEventCompat.slimeRainTick(twilight, sendims$twilightSpawned(), this.spawnerData);
        }
        ServerLevel aether = this.server.getLevel(ConfluenceEventCompat.AETHER);
        if (aether != null) {
            ConfluenceEventCompat.slimeRainTick(aether, sendims$aetherSpawned(), this.spawnerData);
        }
    }

    @Inject(method = "countKilled(Lnet/minecraft/world/entity/LivingEntity;)V", at = @At("HEAD"),
            cancellable = true, remap = false)
    private void sendims$noKingSlime(LivingEntity living, CallbackInfo ci) {
        ci.cancel();
    }

    @Redirect(
            method = "canStart()Z",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/server/players/PlayerList;m_11314_()Ljava/util/List;"),
            remap = false)
    private List<ServerPlayer> sendims$candidates(PlayerList list) {
        return ConfluenceEventCompat.playersIn(list.getServer(), Level.OVERWORLD,
                ConfluenceEventCompat.TWILIGHT_FOREST, ConfluenceEventCompat.AETHER);
    }

    @Inject(method = "onEnd()V", at = @At("TAIL"), remap = false)
    private void sendims$endExtraDimensions(CallbackInfo ci) {
        sendims$twilightSpawned().clear();
        sendims$aetherSpawned().clear();
    }

    @Inject(method = "close(Lnet/minecraft/server/MinecraftServer;)V", at = @At("TAIL"), remap = false)
    private void sendims$closeExtraDimensions(MinecraftServer server, CallbackInfo ci) {
        ConfluenceEventCompat.discardAll(sendims$twilightSpawned());
        ConfluenceEventCompat.discardAll(sendims$aetherSpawned());
    }
}
