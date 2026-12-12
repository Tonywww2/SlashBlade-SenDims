package com.tonywww.slashblade_sendims.mixin.confluence;

import com.tonywww.slashblade_sendims.compat.confluence.ConfluenceEventCompat;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.world.entity.Entity;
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
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 血月同时在主世界和深境一层发生：
 * <ul>
 *   <li>开始和结束仍按主世界的时间；自然开始时判定的玩家只看主世界和深境一层（原版是全服玩家）。</li>
 *   <li>主世界照常刷怪；刷怪器每次运行后，再用同样的配置和怪物表在深境一层调用一次 customSpawner。
 *       深境一层刷出的怪单独记录：customSpawner 会清掉记录里所在区块没加载的怪，两个维度共用一份记录会互相清掉。</li>
 *   <li>血月结束或服务器关闭时，深境一层的怪和主世界一样清掉。</li>
 * </ul>
 */
@Pseudo
@Mixin(targets = "org.confluence.mod.common.gameevent.BloodMoonGameEvent", remap = false)
public abstract class BloodMoonGameEventMixin {
    @Unique
    private static final String SENDIMS$ENTITY_TAG = "spawn_during_blood_moon";

    @Shadow
    private boolean started;

    @Shadow
    private WeightedRandomList<MobSpawnSettings.SpawnerData> spawnerData;

    @Unique
    private Set<Entity> sendims$deepSpawned;

    @Unique
    private Set<Entity> sendims$deepSpawned() {
        if (this.sendims$deepSpawned == null) {
            this.sendims$deepSpawned = new HashSet<>();
        }
        return this.sendims$deepSpawned;
    }

    @Inject(
            method = "lambda$new$0(Lnet/minecraft/server/level/ServerLevel;ZZ)I",
            at = @At("RETURN"),
            remap = false)
    private void sendims$spawnInDeepRealm1(ServerLevel level, boolean spawnEnemies, boolean spawnFriendlies,
                                           CallbackInfoReturnable<Integer> cir) {
        if (!this.started || !spawnEnemies) {
            return;
        }
        ServerLevel deep = level.getServer().getLevel(ConfluenceEventCompat.DEEP_REALM_1);
        if (deep == null) {
            return;
        }
        ConfluenceEventCompat.customSpawner(this, deep, sendims$deepSpawned(),
                ConfluenceEventCompat.intConfig("BLOOD_MOON_EVENT_MAX_ENEMIES_BASE", 30),
                ConfluenceEventCompat.intConfig("BLOOD_MOON_EVENT_MAX_ENEMIES_PER_PLAYER", 30),
                (float) ConfluenceEventCompat.doubleConfig("BLOOD_MOON_EVENT_SPAWN_ENEMIES_INTERVAL_FACTOR", 1.5),
                this.spawnerData, SENDIMS$ENTITY_TAG, true);
    }

    @Redirect(
            method = "canStart()Z",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/server/players/PlayerList;m_11314_()Ljava/util/List;"),
            remap = false)
    private List<ServerPlayer> sendims$candidates(PlayerList list) {
        return ConfluenceEventCompat.playersIn(list.getServer(), Level.OVERWORLD, ConfluenceEventCompat.DEEP_REALM_1);
    }

    @Inject(method = "onEnd()V", at = @At("TAIL"), remap = false)
    private void sendims$endDeepRealm1(CallbackInfo ci) {
        ConfluenceEventCompat.discardAll(sendims$deepSpawned());
    }

    @Inject(method = "close(Lnet/minecraft/server/MinecraftServer;)V", at = @At("TAIL"), remap = false)
    private void sendims$closeDeepRealm1(MinecraftServer server, CallbackInfo ci) {
        ConfluenceEventCompat.discardAll(sendims$deepSpawned());
    }
}
