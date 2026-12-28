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
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraftforge.common.util.FakePlayer;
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
        if (entity instanceof Mob mob) {
            ServerLevel level = (ServerLevel) entity.level();
            var data = mark(mob);
            int stagger = mob.tickCount + mob.getId();
            if (data.getBoolean("Child")) {
                if (stagger % 20 == 0 && (!mob.isAlive() || !enlisted(level, mob))) {
                    mob.discard();
                    return;
                }
            } else if (mob.isAlive()) {
                // ServerLevel increments tickCount outside this wrapper. A player entering
                // range wakes the same UUID at its current health, including after reload.
                // Never pause a named boss, a projectile, physics in flight or peaceful cleanup.
                if (data.getBoolean("AtRest") && (!mob.onGround() || mob.hurtTime > 0 || mob.isOnFire()
                        || mob.isInWaterOrBubble())) data.remove("AtRest");
                if (mob.tickCount <= 1 || stagger % 10 == 0) {
                    boolean rest = !data.getString("Unit").equals("Boss") && mob.onGround()
                            && !mob.isOnFire() && !mob.isInWaterOrBubble() && mob.hurtTime == 0
                            && level.getNearestPlayer(mob, 56.0) == null;
                    if (rest && !data.getBoolean("AtRest")) {
                        MegaRoom home = home(level, mob);
                        rest = home != null && home.box().isInside(mob.blockPosition());
                    }
                    if (rest && !data.getBoolean("AtRest")) {
                        mob.setTarget(null);
                        mob.getNavigation().stop();
                        data.putBoolean("AtRest", true);
                    } else if (!rest) data.remove("AtRest");
                }
                if (data.getBoolean("AtRest") && level.getDifficulty() != Difficulty.PEACEFUL) return;
                if (stagger % 20 == 0) patrol(level, mob);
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

    /** Unstick the guard, point it at whoever is in its room, and walk it back when nobody is left to fight. */
    private static void patrol(ServerLevel level, Mob mob) {
        MegaRoom room = home(level, mob);
        if (room == null) return;
        boolean inside = room.box().isInside(mob.blockPosition()), stuck = mob.isInWall();
        if (inside && room.site().equals("ring") && !mob.onGround() && mob.getY() > room.center().getY() + 1.5) {
            mob.setDeltaMovement(mob.getDeltaMovement().multiply(.8, 0, .8).add(0, -.35, 0));
            mob.fallDistance = 0;
            var data = mark(mob);
            data.putInt("Air", data.getInt("Air") + 1);
            stuck |= data.getInt("Air") >= 4;
        } else mark(mob).remove("Air");
        if (!inside) {
            // Re-enter at a real post only while a player is inside the home room.
            // Adjacent objectives cannot be dragged into the same corridor indefinitely.
            stuck = true;
            mob.setTarget(null);
        }
        if (!stuck && mob.getTarget() != null) {
            if (room.box().isInside(mob.getTarget().blockPosition())) return;
            // Do not follow a fleeing player into the next department.
            mob.setTarget(null);
            mob.getNavigation().stop();
        }
        for (ServerPlayer player : level.players()) {
            if (player.isCreative() || !participant(player, room) || stuck && !MegaBoss.place(level, room, mob,
                    mark(mob).getString("Unit"), player, room.role().equals("arena")
                            && mark(mob).getString("Unit").equals("Boss"))) continue;
            if (stuck) mob.getNavigation().stop();
            mob.setTarget(player);
            return;
        }
        BlockPos center = room.center();
        if (!inside && level.isPositionEntityTicking(center))
            mob.getNavigation().moveTo(center.getX() + .5, center.getY() + 1, center.getZ() + .5, 1);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void join(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        Entity entity = event.getEntity();
        if (marked(entity)) {
            // Never query blocks from the chunk load callback.
            if (enlisted(level, entity)) MegaBoss.configureDockLeader(entity);
            else event.setCanceled(true);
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
        if (!enlisted(level, parent)) {
            event.setCanceled(true);
            return;
        }
        if (entity instanceof Mob mob && mark(parent).getString("Site").equals("wax")) {
            // The Queen keeps at most three hornets of her own.
            long count = level.getEntitiesOfClass(Mob.class, parent.getBoundingBox().inflate(32),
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
        if (!(event.getLevel() instanceof ServerLevel level) || !marked(e) || !(e instanceof Mob)) return;
        if (e.getTeam() != null && SBSDValues.LEADER_TEAM_NAME.equals(e.getTeam().getName())) {
            level.getScoreboard().removePlayerFromTeam(e.getScoreboardName());
        }
        // Unloading keeps the guard on its roster. Removal by a command or another mod does not.
        if (e.getRemovalReason() != null && e.getRemovalReason().shouldDestroy()) strike(level, e, null);
    }

    private static ServerPlayer player(Entity source) {
        if (source instanceof Projectile projectile) source = projectile.getOwner();
        if (source instanceof OwnableEntity tame) source = tame.getOwner();
        return source instanceof ServerPlayer p ? p : null;
    }

    /** A guard only fights real players, wherever they are. It ignores pets, passers-by and the other guards. */
    private static boolean allowed(ServerLevel level, Entity target) {
        return target instanceof ServerPlayer p && p.serverLevel() == level && !(p instanceof FakePlayer)
                && p.isAlive() && !p.isSpectator();
    }

    private static void contribute(Entity guard, ServerPlayer player) {
        if (guard.level() instanceof ServerLevel level && allowed(level, player) && enlisted(level, guard)) {
            MegaEvents.enroll(player, MegaRun.of(level, mark(guard).getLong("Id")));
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
                && !allowed(level, event.getNewTarget())) event.setNewTarget(null);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void attack(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel level)) return;
        Entity attacker = event.getSource().getEntity();
        Entity direct = event.getSource().getDirectEntity();
        Entity guard = marked(attacker) ? attacker : marked(direct) ? direct : null;
        if (guard != null && !allowed(level, victim)) {
            event.setCanceled(true);
        } else if (marked(victim)) {
            if (attacker != null && !allowed(level, player(attacker))) event.setCanceled(true);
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
        strike(level, mob, allowed(level, winner) ? winner : null);
        // Honey slimes split in remove() if their health is zero, including DISCARDED.
        mob.setHealth(mob.getMaxHealth());
        mob.discard();
        level.sendParticles(ParticleTypes.POOF, mob.getX(), mob.getY() + .6, mob.getZ(), 12, .4, .35, .4, .03);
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
        MegaRoom room = home(level, e);
        BlockPos pos = BlockPos.containing(event.getTarget());
        // A blink must not carry a boss through the wall of its own arena.
        if (!level.isPositionEntityTicking(pos) || room != null && room.box().isInside(e.blockPosition())
                && !room.box().isInside(pos)) event.setCanceled(true);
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
        event.getAffectedEntities().removeIf(e -> !allowed(level, e));
    }
}
