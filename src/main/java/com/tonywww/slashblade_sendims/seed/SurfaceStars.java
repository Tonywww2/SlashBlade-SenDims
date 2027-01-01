package com.tonywww.slashblade_sendims.seed;

import com.tonywww.slashblade_sendims.SenDims;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.confluence.lib.common.LibDamageTypes;

import java.util.Map;
import java.util.WeakHashMap;

/** Don't Dig Up surface hazard. Separate from Confluence's natural item entities and meteor showers. */
@Mod.EventBusSubscriber(modid = SenDims.MOD_ID)
public final class SurfaceStars {
    private static final String COOLDOWN = "sendims.surfaceStarNext";
    private static final Map<ServerPlayer, Exposure> EXPOSURE = new WeakHashMap<>();
    private static final int GRACE = 24000;
    private static final int WARNING = 40;
    private static final double RADIUS = 3;

    private SurfaceStars() {}

    private static final class Exposure {
        private int exposed;
        private int covered;
        private Vec3 pending;
        private long impact;
    }

    @SubscribeEvent
    public static void leave(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) EXPOSURE.remove(p);
    }

    @SubscribeEvent
    public static void changeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) EXPOSURE.remove(p);
    }

    private static boolean inSpacecraft(ServerPlayer p) {
        if (!p.isPassenger()) return false;
        var id = EntityType.getKey(p.getRootVehicle().getType());
        return ("ad_astra".equals(id.getNamespace()) || "ad_astra_rocketed".equals(id.getNamespace()))
                && ("lander".equals(id.getPath()) || id.getPath().endsWith("_rocket"));
    }

    private static boolean canTarget(ServerPlayer p) {
        return p.isAlive() && !p.isSpectator() && !p.isCreative() && p.getY() < 280
                && p.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME)) >= GRACE
                && !inSpacecraft(p) && !SeedRules.protectedNow(p)
                && SeedRules.anchored(p) && !SeedRules.inEncounter(p);
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        ServerLevel level = player.serverLevel();
        if (level.dimension() != Level.OVERWORLD || !SeedRules.underground(level) || SeedRules.zenith(level)) return;
        long now = level.getGameTime();
        Exposure state = EXPOSURE.get(player);
        if (state != null && state.pending != null) {
            Vec3 target = state.pending;
            if (now >= state.impact) {
                state.pending = null;
                if (level.hasChunkAt(BlockPos.containing(target))) land(level, target);
                return;
            }
            if (level.hasChunkAt(BlockPos.containing(target))) {
                telegraph(level, target, (int) (state.impact - now));
            }
            return;
        }
        if (player.getPersistentData().getLong(COOLDOWN) > now) return;
        if (!canTarget(player)) {
            if (state != null) EXPOSURE.remove(player);
            return;
        }
        if (!level.canSeeSky(BlockPos.containing(player.getEyePosition()))) {
            if (state != null && ++state.covered >= 40) EXPOSURE.remove(player);
            return;
        }
        if (state == null) {
            state = new Exposure();
            EXPOSURE.put(player, state);
        }
        state.covered = 0;
        if (++state.exposed < 100) return;
        state.exposed = 0;
        state.impact = now + WARNING;
        state.pending = player.position();
        player.getPersistentData().putLong(COOLDOWN, state.impact + 200);
        player.displayClientMessage(Component.translatableWithFallback(
                "message.slashblade_sendims.seed.surface_star", "坠星将落在刚才的位置！"), true);
        level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_RETURN, SoundSource.WEATHER, 1.2f, 1.5f);
        telegraph(level, state.pending, WARNING);
    }

    private static void telegraph(ServerLevel level, Vec3 at, int remaining) {
        if (remaining % 8 == 0) {
            for (int i = 0; i < 16; i++) {
                double angle = i * Math.PI / 8;
                level.sendParticles(ParticleTypes.END_ROD, at.x + RADIUS * Math.cos(angle), at.y + 0.15,
                        at.z + RADIUS * Math.sin(angle), 1, 0, 0, 0, 0.005);
            }
        }
        if (remaining <= 20) {
            level.sendParticles(ParticleTypes.FIREWORK, at.x, at.y + remaining * 1.4, at.z, 8, 0.15, 0.3, 0.15, 0.03);
            level.sendParticles(ParticleTypes.FLAME, at.x, at.y + remaining * 1.4, at.z, 4, 0.1, 0.2, 0.1, 0.02);
        }
    }

    private static void land(ServerLevel level, Vec3 target) {
        level.playSound(null, BlockPos.containing(target), SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.WEATHER, 1, 0.7f);
        level.sendParticles(ParticleTypes.FLASH, target.x, target.y + 0.4, target.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.FIREWORK, target.x, target.y + 0.4, target.z, 36, 0.5, 0.1, 0.5, 0.25);
        for (ServerPlayer victim : level.getEntitiesOfClass(ServerPlayer.class, new AABB(target, target).inflate(RADIUS))) {
            double distance = target.distanceTo(victim.position());
            if (distance >= RADIUS || !canTarget(victim)) continue;
            float amount = (float) (victim.getMaxHealth() * 0.12 * (1.0 - distance / RADIUS));
            SeedRules.hurt(victim, "star", amount, LibDamageTypes.of(level, LibDamageTypes.FALLING_STAR));
        }
    }
}
