package com.tonywww.slashblade_sendims.seed;

import com.tonywww.slashblade_sendims.SenDims;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid = SenDims.MOD_ID)
public final class SeedTraps {
    private SeedTraps() {}

    private record Grenade(UUID target, Vec3 origin, Vec3 point, long impact) {}
    private record Cooldown(Vec3 point, long expires) {}
    private static class Field {
        final List<Grenade> grenades = new ArrayList<>();
        final List<Cooldown> cooldowns = new ArrayList<>();
    }

    // Server thread only. No strong world, entity or player references survive a level unload.
    private static final Map<ServerLevel, Field> ACTIVE = new WeakHashMap<>();

    public static void blast(ServerLevel level, Vec3 point, float power, ServerPlayer target,
                             String kind, float fraction) {
        // Use vanilla's visual/sound packet. No server-side area explosion, knockback or block damage.
        var packet = new ClientboundExplodePacket(point.x, point.y, point.z, power, List.of(), Vec3.ZERO);
        for (ServerPlayer observer : level.players()) {
            if (observer.distanceToSqr(point) < 4096) observer.connection.send(packet);
        }
        if (target != null && target.isAlive() && fraction > 0) {
            SeedRules.hurt(target, kind, target.getMaxHealth() * fraction);
        }
    }

    public static void onDeath(ServerLevel level, LivingEntity dead, DamageSource source) {
        boolean zenith = SeedRules.zenith(level);
        ServerPlayer target;
        if (zenith) {
            // Preserve the draw before the player lookup, exactly as in NoTraps.entityDropsGrenade.
            if (dead.getRandom().nextFloat() >= .03F
                    || !(level.getNearestPlayer(dead, 16) instanceof ServerPlayer nearest)) return;
            target = nearest;
        } else {
            if (!(dead instanceof Mob mob) || !(dead instanceof Enemy)
                    || mob.getSpawnType() != MobSpawnType.NATURAL || dead.getPersistentData().hasUUID("gateways.owner")
                    || !(source.getEntity() instanceof ServerPlayer killer) || killer.distanceToSqr(dead) > 256
                    || dead.getRandom().nextFloat() >= .03F) return;
            target = killer;
        }
        Field field = ACTIVE.computeIfAbsent(level, k -> new Field());
        long now = level.getGameTime();
        Vec3 point = target.position();
        if (!zenith) {
            for (Cooldown cooldown : field.cooldowns) {
                if (cooldown.expires > now && cooldown.point.distanceToSqr(point) <= 32 * 32) return;
            }
            field.cooldowns.add(new Cooldown(point, now + 160));
        }
        field.grenades.add(new Grenade(target.getUUID(), dead.getEyePosition(), point, now + 40));
        target.displayClientMessage(Component.translatable("sdbf.seed.action.grenade"), true);
        level.playSound(null, target.blockPosition(), SoundEvents.TNT_PRIMED, SoundSource.HOSTILE, 1F, 1.5F);
    }

    @SubscribeEvent
    public static void tick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        Field field = ACTIVE.get(level);
        if (field == null) return;
        long now = level.getGameTime();
        field.cooldowns.removeIf(c -> c.expires <= now);
        // Damage may itself trigger a death grenade, so avoid iterating with a fail-fast iterator.
        for (int i = field.grenades.size() - 1; i >= 0; i--) {
            Grenade grenade = field.grenades.get(i);
            long remaining = grenade.impact - now;
            Vec3 point = grenade.point;
            if (remaining <= 0) {
                field.grenades.remove(i);
                ServerPlayer target = level.getServer().getPlayerList().getPlayer(grenade.target);
                if (target != null && target.level() != level) target = null;
                float multiplier = target == null ? 0 : Math.max(0, 1 - (float)target.position().distanceTo(point) / 3);
                blast(level, point, 3, target, "grenade", .10F * multiplier);
            } else if ((remaining & 1) == 0) {
                double t = Math.min(1, (40 - remaining) / 14.0);
                Vec3 flight = grenade.origin.lerp(point, t).add(0, 6 * t * (1 - t) + .12, 0);
                level.sendParticles(ParticleTypes.SMOKE, flight.x, flight.y, flight.z, 3, .05, .05, .05, .01);
                level.sendParticles(ParticleTypes.FLAME, point.x, point.y + .12, point.z, 3, .22, .04, .22, .01);
            }
        }
        if (field.cooldowns.isEmpty() && field.grenades.isEmpty()) ACTIVE.remove(level);
    }
}
