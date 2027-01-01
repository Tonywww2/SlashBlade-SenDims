package com.tonywww.slashblade_sendims.seed;

import com.mojang.logging.LogUtils;
import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.events.WorldAccess;
import dev.latvian.mods.kubejs.stages.Stages;
import dev.shadowsoffire.gateways.entity.GatewayEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.confluence.mod.common.init.ModSecretSeeds;
import org.confluence.mod.common.worldgen.secret_seed.SecretSeed;
import org.confluence.mod.mixed.IMinecraftServer;
import org.confluence.mod.mixed.IWorldOptions;

import java.util.ArrayDeque;
import java.util.WeakHashMap;

/** The local server is authoritative, including integrated-server worlds. */
@Mod.EventBusSubscriber(modid = SenDims.MOD_ID)
public final class SeedRules {
    private SeedRules() {}
    private static final String GRACE = "sdbf.seedGraceUntil";
    private static final String JOINED = "sdbf.seedJoined";
    private static final TagKey<EntityType<?>> BOSSES = TagKey.create(Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath("forge", "bosses"));
    private static final TagKey<EntityType<?>> PACK_BOSSES = TagKey.create(Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath("sdbf", "bosses"));
    private static final TagKey<EntityType<?>> COMMON_BOSSES = TagKey.create(Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath("c", "bosses"));
    private static final ResourceKey<DamageType> AFFLICTION = damageType("seed_affliction");
    private static final ResourceKey<DamageType> IMPACT = damageType("seed_impact");

    private static ResourceKey<DamageType> damageType(String path) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(SenDims.MOD_ID, path));
    }

    private static boolean has(Level level, SecretSeed seed) {
        return level instanceof ServerLevel server ? seed.match(server) : level != null && level.isClientSide && seed.match();
    }

    public static boolean constant(Level l) { return has(l, ModSecretSeeds.THE_CONSTANT); }
    public static boolean traps(Level l) { return has(l, ModSecretSeeds.NO_TRAPS); }
    public static boolean sleepless(Level l) { return has(l, ModSecretSeeds.NEVER_SLEEP); }
    public static boolean small(Level l) { return has(l, ModSecretSeeds.REALLY_SMALL); }
    public static boolean zenith(Level l) { return has(l, ModSecretSeeds.GET_FIXED_BOI); }
    public static boolean bees(Level l) { return has(l, ModSecretSeeds.NOT_THE_BEES); }
    public static boolean easy(Level l) { return has(l, ModSecretSeeds.TOO_EASY); }
    public static boolean boulders(Level l) { return has(l, ModSecretSeeds.BOULDER_WORLD); }
    public static boolean underground(Level l) { return has(l, ModSecretSeeds.DONT_DIG_UP); }
    public static boolean anchored(ServerPlayer player) { return Stages.get(player).has(WorldAccess.STAGE); }

    @SubscribeEvent
    public static void sanitize(ServerAboutToStartEvent event) {
        var server = event.getServer();
        IWorldOptions options = IWorldOptions.of(server.getWorldData().worldGenOptions());
        long raw = options.confluence$getSecretFlag();
        long flags = raw & ~ModSecretSeeds.SKYBLOCK.getFlag();
        if (ModSecretSeeds.GET_FIXED_BOI.match(flags)) flags = ModSecretSeeds.GET_FIXED_BOI.applyFlag(flags);
        if (flags != raw) {
            options.confluence$resetSecretFlag();
            IMinecraftServer.of(server).confluence$updateSecretFlag(flags);
        }
        var enabled = ModSecretSeeds.VALUES.stream().filter(seed -> seed.match(server))
                .map(seed -> seed.getId().getPath()).toList();
        if (!enabled.isEmpty()) LogUtils.getLogger().info("[SenDims] Confluence world rules {}", enabled);
    }

    private static void protect(Player p) {
        p.getPersistentData().putLong(GRACE, p.level().getGameTime() + 300L);
    }
    @SubscribeEvent
    public static void join(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && !p.getPersistentData().getBoolean(JOINED)) {
            p.getPersistentData().putBoolean(JOINED, true);
            protect(p);
        }
    }
    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            p.getPersistentData().putBoolean(JOINED, true);
            protect(p);
        }
    }
    @SubscribeEvent
    public static void dimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) protect(p);
    }
    public static boolean protectedNow(Player player) {
        return player.getPersistentData().getLong(GRACE) > player.level().getGameTime();
    }

    public static boolean inEncounter(ServerPlayer p) {
        long now = p.level().getGameTime();
        var data = p.getPersistentData();
        if (data.getLong("sdbf.seedEncounterCheck") > now) return data.getBoolean("sdbf.seedEncounter");
        boolean encounter = !p.level().getEntities(p, p.getBoundingBox().inflate(48), e -> {
            if (e instanceof GatewayEntity) return true;
            if (!(e instanceof LivingEntity) || !e.isAlive()) return false;
            if (e.getType().is(BOSSES) || e.getType().is(PACK_BOSSES) || e.getType().is(COMMON_BOSSES) || e.getPersistentData().hasUUID("gateways.owner")
                    || e.getPersistentData().getBoolean("apoth.boss")) return true;
            var id = EntityType.getKey(e.getType());
            return id.getNamespace().equals("botania") && id.getPath().equals("doppleganger");
        }).isEmpty();
        data.putLong("sdbf.seedEncounterCheck", now + 20);
        data.putBoolean("sdbf.seedEncounter", encounter);
        return encounter;
    }

    private record Hit(long tick, float fraction) {}
    private static final WeakHashMap<ServerPlayer, ArrayDeque<Hit>> RECENT = new WeakHashMap<>();
    private static final ThreadLocal<DamageSource> LIMITED = new ThreadLocal<>();

    public static boolean hurt(ServerPlayer player, String kind, float base) {
        boolean affliction = kind.equals("darkness") || kind.equals("hunger");
        var type = player.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(affliction ? AFFLICTION : IMPACT);
        return hurt(player, kind, base, new DamageSource(type));
    }

    public static boolean hurt(ServerPlayer player, String kind, float base, DamageSource source) {
        if (!player.isAlive() || player.isCreative() || player.isSpectator() || !(base > 0)) return false;
        boolean activeTrap = kind.equals("potato") || kind.equals("cherry") || kind.equals("sculk");
        if (!activeTrap && protectedNow(player)) return false;
        boolean limit = kind.equals("grenade") || kind.equals("star") || kind.equals("rain");
        if (!limit) return player.hurt(source, base);
        DamageSource previous = LIMITED.get();
        LIMITED.set(source);
        try {
            return player.hurt(source, base);
        } finally {
            if (previous == null) LIMITED.remove();
            else LIMITED.set(previous);
        }
    }

    /** Called at the end of difficulty_damage.js, after N and before armor. */
    public static float afterDifficulty(Player player, DamageSource source, float amount) {
        if (!(player instanceof ServerPlayer sp) || LIMITED.get() != source || amount <= 0) return amount;
        long now = sp.level().getGameTime();
        float max = sp.getMaxHealth();
        var hits = RECENT.computeIfAbsent(sp, p -> new ArrayDeque<>());
        while (!hits.isEmpty() && hits.getFirst().tick <= now - 40) hits.removeFirst();
        float left = 0.25F;
        for (Hit hit : hits) left -= hit.fraction;
        if (left <= 0 || max <= 0) return 0;
        float dealt = Math.min(amount, left * max);
        hits.addLast(new Hit(now, dealt / max));
        return dealt;
    }
}
