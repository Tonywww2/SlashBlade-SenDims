package com.tonywww.slashblade_sendims.worldgen.mega;

import com.tonywww.slashblade_sendims.SBSDValues;
import com.tonywww.slashblade_sendims.api.leader.event.LeaderParriedEvent;
import com.tonywww.slashblade_sendims.api.leader.event.LeaderParryAbsorbedEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.EntityMobGriefingEvent;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingConversionEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDestroyBlockEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;
import net.minecraftforge.event.entity.living.ZombieEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Set;

import static com.tonywww.slashblade_sendims.worldgen.mega.MegaCombat.*;

@Mod.EventBusSubscriber(modid = "slashblade_sendims")
public final class MegaCombatHooks {
    private MegaCombatHooks() {}

    // Some modded spell entities do not implement Projectile or even expose an owner.
    private static final ThreadLocal<Entity> CASTING = new ThreadLocal<>();
    private static final ResourceKey<DamageType> OXYGEN =
            ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation("ad_astra", "oxygen"));
    private static final Set<String> SPELLS = Set.of("cataclysm:death_laser_beam", "cataclysm:void_rune",
            "cataclysm:void_vortex", "cataclysm:wither_smoke_effect", "block_factorys_bosses:knight_mark",
            "block_factorys_bosses:sword_wave", "block_factorys_bosses:rift", "block_factorys_bosses:soul_shockwave",
            "final_samurai:slash", "confluence:little_hornet");

    public static void tick(Entity entity, Runnable original) {
        ServerLevel level = (ServerLevel) entity.level();
        MegaRoom room = current(level, entity);
        if (room == null || level.getDifficulty() == Difficulty.PEACEFUL) {
            entity.discard();
            return;
        }
        boolean child = mark(entity).getBoolean("Child");
        if (!room.box().isInside(entity.blockPosition()) || child && !room.box().isInside(BlockPos.containing(
                entity.position().add(entity.getDeltaMovement())))) {
            if (child || !(entity instanceof Mob mob) || !recall(level, room, mob)) {
                entity.discard();
                return;
            }
        }
        if (entity instanceof Mob mob && !child && mob.tickCount % 20 == 0) {
            if (!mob.isAlive()) {
                mob.discard();
                return;
            }
            boolean stuck = mob.isInWall();
            if (room.site().equals("ring") && !mob.onGround() && mob.getY() > room.center().getY() + 1.5) {
                mob.setDeltaMovement(mob.getDeltaMovement().multiply(.8, 0, .8).add(0, -.35, 0));
                mob.fallDistance = 0;
                var data = mark(mob);
                data.putInt("Air", data.getInt("Air") + 1);
                stuck |= data.getInt("Air") >= 4;
            } else mark(mob).remove("Air");
            if (stuck && !recall(level, room, mob)) {
                mob.discard();
                return;
            }
        }
        Entity previous = CASTING.get();
        CASTING.set(entity);
        try {
            original.run();
        } finally {
            if (previous == null) CASTING.remove();
            else CASTING.set(previous);
        }
    }

    private static boolean recall(ServerLevel level, MegaRoom room, Mob mob) {
        for (ServerPlayer player : level.players()) {
            if (participant(player, room) && MegaBoss.place(level, room, mob, mark(mob).getString("Unit"),
                    player, room.role().equals("arena"))) {
                mob.getNavigation().stop();
                mob.setTarget(player);
                return true;
            }
        }
        return false;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void join(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        Entity entity = event.getEntity();
        if (marked(entity)) {
            // Never query blocks from the chunk load callback.
            MegaRoom room = current(level, entity);
            if (room == null) event.setCanceled(true);
            else MegaBoss.configureDockLeader(entity, room);
            return;
        }
        if (event.loadedFromDisk() || entity instanceof Player) return;
        Entity parent = CASTING.get();
        if (parent == null || parent.level() != level) return;
        if (entity instanceof Projectile shot) {
            if (shot.getOwner() != null && !marked(shot.getOwner())) return;
            if (shot instanceof AbstractArrow arrow) arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        } else {
            String id = String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(entity.getType()));
            if (!SPELLS.contains(id)) return;
        }
        MegaRoom room = current(level, parent);
        if (room == null || !room.box().isInside(entity.blockPosition())) {
            event.setCanceled(true);
            return;
        }
        if (entity instanceof Mob mob && room.site().equals("wax")) {
            // Three places are reserved for the Queen's own hornets in the instance budget.
            long count = level.getEntitiesOfClass(Mob.class, AABB.of(room.box()),
                    e -> e.getType() == mob.getType() && marked(e)).size();
            if (count >= 3) {
                event.setCanceled(true);
                return;
            }
        }
        var tag = mark(parent).copy();
        tag.putBoolean("Child", true);
        entity.addTag(MARK);
        entity.getPersistentData().put(MARK, tag);
    }

    @SubscribeEvent
    public static void leave(EntityLeaveLevelEvent event) {
        Entity e = event.getEntity();
        if (event.getLevel() instanceof ServerLevel level && marked(e) && e instanceof Mob
                && e.getTeam() != null && SBSDValues.LEADER_TEAM_NAME.equals(e.getTeam().getName())) {
            level.getScoreboard().removePlayerFromTeam(e.getScoreboardName());
        }
    }

    private static ServerPlayer player(Entity source) {
        if (source instanceof Projectile projectile) source = projectile.getOwner();
        if (source instanceof OwnableEntity tame) source = tame.getOwner();
        return source instanceof ServerPlayer p ? p : null;
    }

    private static boolean allowed(ServerLevel level, Entity source, Entity target) {
        MegaRoom room = current(level, source);
        return room != null && target instanceof ServerPlayer p && p.serverLevel() == level && participant(p, room);
    }

    private static void contribute(Entity guard, ServerPlayer player) {
        if (player == null || !(guard.level() instanceof ServerLevel level) || player.serverLevel() != level
                || level.getDifficulty() == Difficulty.PEACEFUL) return;
        MegaRoom room = current(level, guard);
        if (room != null && room.box().isInside(guard.blockPosition()) && participant(player, room)) {
            MegaEvents.enroll(player, MegaRun.of(level, room.id()));
        }
    }

    // Credit each contributor independently, after mitigation and without requiring the last hit.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void damage(LivingDamageEvent event) {
        if (event.getAmount() > 0 && marked(event.getEntity())) {
            contribute(event.getEntity(), player(event.getSource().getEntity()));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void block(ShieldBlockEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getBlockedDamage() > 0)) return;
        DamageSource source = event.getDamageSource();
        Entity guard = marked(source.getEntity()) ? source.getEntity() : source.getDirectEntity();
        if (marked(guard)) contribute(guard, player);
    }

    // Both events follow a committed parry. An attempt by itself gives no credit.
    @SubscribeEvent
    public static void parried(LeaderParriedEvent event) {
        if (marked(event.getTarget())) contribute(event.getTarget(), player(event.getActor()));
    }

    @SubscribeEvent
    public static void absorbed(LeaderParryAbsorbedEvent event) {
        if (marked(event.getTarget())) contribute(event.getTarget(), player(event.getActor()));
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void target(LivingChangeTargetEvent event) {
        LivingEntity e = event.getEntity();
        if (event.getNewTarget() != null && marked(e) && e.level() instanceof ServerLevel level
                && !allowed(level, e, event.getNewTarget())) event.setNewTarget(null);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void attack(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel level)) return;
        Entity attacker = event.getSource().getEntity();
        Entity direct = event.getSource().getDirectEntity();
        Entity guard = marked(attacker) ? attacker : marked(direct) ? direct : null;
        if (guard != null && !allowed(level, guard, victim)) {
            event.setCanceled(true);
        } else if (marked(victim)) {
            if (attacker != null && !allowed(level, victim, player(attacker))) event.setCanceled(true);
            if (attacker == null && (event.getSource().is(OXYGEN) || event.getSource().is(DamageTypes.FREEZE))) {
                switch (mark(victim).getString("Site")) {
                    case "port", "ring", "dock" -> event.setCanceled(true);
                }
            }
        }
    }

    /** Called at die(), after native locks/fake deaths and before Forge, loot tables and kill criteria. */
    public static boolean die(LivingEntity entity, DamageSource source) {
        if (!(entity instanceof Mob mob) || !marked(mob) || !(mob.level() instanceof ServerLevel level)) return false;
        if (mob.isRemoved()) return true;
        ServerPlayer winner = player(source.getEntity());
        if (winner == null && source.getEntity() == null && !source.is(DamageTypes.GENERIC_KILL)
                && !source.is(DamageTypes.FELL_OUT_OF_WORLD)) winner = player(mob.getKillCredit());
        // Honey slimes split in remove() if their health is zero, including DISCARDED.
        mob.setHealth(mob.getMaxHealth());
        mob.discard();
        level.sendParticles(ParticleTypes.POOF, mob.getX(), mob.getY() + .6, mob.getZ(), 12, .4, .35, .4, .03);
        defeat(level, mob, winner);
        return true;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void death(LivingDeathEvent event) {
        if (die(event.getEntity(), event.getSource())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void drops(LivingDropsEvent event) {
        if (marked(event.getEntity())) {
            event.getDrops().clear();
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void experience(LivingExperienceDropEvent event) {
        if (marked(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void aid(ZombieEvent.SummonAidEvent event) {
        if (marked(event.getEntity())) event.setResult(Event.Result.DENY);
    }

    @SubscribeEvent
    public static void change(LivingConversionEvent.Pre event) {
        if (marked(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void ride(EntityMountEvent event) {
        if (event.isMounting() && (marked(event.getEntityMounting()) || marked(event.getEntityBeingMounted())))
            event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void interact(PlayerInteractEvent.EntityInteract event) {
        if (marked(event.getTarget())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void interactAt(PlayerInteractEvent.EntityInteractSpecific event) {
        if (marked(event.getTarget())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void travel(EntityTravelToDimensionEvent event) {
        if (marked(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void teleport(EntityTeleportEvent event) {
        Entity e = event.getEntity();
        if (!marked(e) || !(e.level() instanceof ServerLevel level)) return;
        MegaRoom room = current(level, e);
        BlockPos pos = BlockPos.containing(event.getTarget());
        if (room == null || !room.box().isInside(pos) || !level.isPositionEntityTicking(pos)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void grief(EntityMobGriefingEvent event) {
        if (marked(event.getEntity())) event.setResult(Event.Result.DENY);
    }

    @SubscribeEvent
    public static void destroy(LivingDestroyBlockEvent event) {
        if (marked(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void blast(ExplosionEvent.Detonate event) {
        var explosion = event.getExplosion();
        Entity source = explosion.getDirectSourceEntity();
        if (!marked(source)) source = explosion.getIndirectSourceEntity();
        if (!marked(source) || !(source.level() instanceof ServerLevel level)) return;
        event.getAffectedBlocks().clear();
        Entity owner = source;
        event.getAffectedEntities().removeIf(e -> !allowed(level, owner, e));
    }
}
