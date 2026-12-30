package com.tonywww.slashblade_sendims.trial;

import com.tonywww.slashblade_sendims.api.achievement.AchievementObservations;
import com.tonywww.slashblade_sendims.network.AstralTrialPacket;
import dev.shadowsoffire.gateways.entity.GatewayEntity;
import dev.shadowsoffire.gateways.event.GateEvent;
import dev.shadowsoffire.gateways.gate.GatewayRegistry;
import dev.shadowsoffire.gateways.gate.Wave;
import dev.shadowsoffire.gateways.gate.WaveEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.MULTIPLY_BASE;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.MULTIPLY_TOTAL;

/**
 * Only the five optional Fourth Layer gateways enter this handler. All mutable data lives
 * in the owning gateway's ForgeData, including the two memories and current wave clock.
 * No dimension-wide entity scans, persistent player references, or global combat timers.
 */
public final class AstralTrials {
    private static final String KEY = "sendims:astral_trial";
    private static final String ROLE = "sendims:trial_role";
    private static final String SAND = "arid", FIRE = "infernal", MOON = "woodland", SEA = "oceanic", FINAL = "convergence";
    private static final String BOSS = "Boss", MATE = "Mate", GUARD = "Guard";
    private static final ResourceLocation FOURTH = loc("deeprealm_4th:fourth_layer");
    private static final int CHARGE = 120, STUN = 100, WARNING = 60;
    private static final int PAIR_LIMIT = 300, PERFECT_PAIR = 160;
    private static final float BREAK_HEALTH_FRACTION = 0.20F, SURVIVOR_HEAL_FRACTION = 0.80F;
    private static final int MOON_BONUS = 35, MOON_PENALTY = 50;
    private static final String MOON_RIGHT = "+" + MOON_BONUS + "%", MOON_WRONG = "−" + MOON_PENALTY + "%";
    private static final double RADIUS = 48, RADIUS_SQR = RADIUS * RADIUS;
    private static final UUID HEALTH = UUID.fromString("f1d4c69e-9d84-4b7d-b8c3-51971ddc8240");
    private static final UUID SPEED = UUID.fromString("f1d4c69e-9d84-4b7d-b8c3-51971ddc8241");
    private static final UUID ATTACK = UUID.fromString("f1d4c69e-9d84-4b7d-b8c3-51971ddc8242");
    private static final UUID HASTE = UUID.fromString("f1d4c69e-9d84-4b7d-b8c3-51971ddc8243");
    private static final UUID POWER = UUID.fromString("f1d4c69e-9d84-4b7d-b8c3-51971ddc8244");

    private AstralTrials() {}

    private static ResourceLocation loc(String name) { return ResourceLocation.parse(name); }
    private static MutableComponent msg(String key, Object... args) {
        return Component.translatable("trial.slashblade_sendims." + key, args);
    }
    private static CompoundTag state(GatewayEntity gate) {
        return gate.getPersistentData().contains(KEY) ? gate.getPersistentData().getCompound(KEY) : null;
    }
    private static CompoundTag child(CompoundTag parent, String key) {
        if (!parent.contains(key)) parent.put(key, new CompoundTag());
        return parent.getCompound(key);
    }
    private static ServerLevel level(GatewayEntity gate) { return (ServerLevel) gate.level(); }
    private static boolean isFinal(CompoundTag root) { return FINAL.equals(root.getString("Branch")); }
    private static boolean valid(ServerPlayer player, GatewayEntity gate) {
        return !(player instanceof FakePlayer) && !player.isSpectator() && player.isAlive()
                && player.level() == gate.level() && player.distanceToSqr(gate) <= RADIUS_SQR;
    }
    private static void announce(GatewayEntity gate, MutableComponent line) {
        for (ServerPlayer p : level(gate).players()) {
            if (valid(p, gate)) p.displayClientMessage(line, false);
        }
    }
    private static void sound(GatewayEntity gate, net.minecraft.sounds.SoundEvent sound, float pitch) {
        level(gate).playSound(null, gate.blockPosition(), sound, SoundSource.HOSTILE, 1.5F, pitch);
    }

    @SubscribeEvent
    public static void opened(GateEvent.Opened event) {
        GatewayEntity gate = event.getEntity();
        if (!(gate.level() instanceof ServerLevel) || !gate.level().dimension().location().equals(FOURTH)) return;
        ResourceLocation id = GatewayRegistry.INSTANCE.getKey(gate.getGateway());
        if (id == null || !"gateways".equals(id.getNamespace())) return;
        String branch = switch (id.getPath()) {
            case "sdbf_dr4_arid_trial" -> SAND;
            case "sdbf_dr4_infernal_trial" -> FIRE;
            case "sdbf_dr4_woodland_trial" -> MOON;
            case "sdbf_dr4_oceanic_trial" -> SEA;
            case "sdbf_dr4_convergence_trial" -> FINAL;
            default -> null;
        };
        if (branch == null) return;
        child(gate.getPersistentData(), KEY).putString("Branch", branch);
        announce(gate, msg("intro." + branch).withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    /** Adding support to a copy means Gateways tracks it for leashing, saves and failure cleanup. */
    public static Wave withSupport(GatewayEntity gate, Wave original) {
        CompoundTag root = state(gate);
        if (root == null || !isFinal(root) || gate.getWave() != 2) return original;
        List<WaveEntity> enemies = new ArrayList<>(original.entities());
        if (SAND.equals(root.getString("First"))) enemies.add(helper(EntityType.HUSK, 3));
        if (SEA.equals(root.getString("Second"))) {
            EntityType<?> mate = ForgeRegistries.ENTITY_TYPES.getValue(loc("confluence:pirate_corsair"));
            if (mate != null) enemies.add(helper(mate, 1));
        }
        return new Wave(enemies, original.modifiers(), original.rewards(), original.maxWaveTime(), original.setupTime());
    }
    private static WaveEntity helper(EntityType<?> type, int count) {
        return new WaveEntity.StandardWaveEntity(type, Optional.empty(), Optional.empty(), List.of(), true, count);
    }

    private static CompoundTag prepare(GatewayEntity gate, CompoundTag root) {
        int index = gate.getWave();
        if (root.contains("Wave") && root.getCompound("Wave").getInt("Index") == index) return root.getCompound("Wave");
        CompoundTag wave = new CompoundTag();
        root.put("Wave", wave);
        wave.putInt("Index", index);
        String branch = root.getString("Branch");
        boolean last = index == (isFinal(root) ? 2 : 3);
        wave.putBoolean("Last", last);
        if (last && isFinal(root)) {
            wave.putBoolean("King", true);
            wave.putBoolean(SAND, SAND.equals(root.getString("First")));
            wave.putBoolean(FIRE, FIRE.equals(root.getString("First")));
            wave.putBoolean(MOON, MOON.equals(root.getString("Second")));
            wave.putBoolean(SEA, SEA.equals(root.getString("Second")));
        } else if (last || (index == 2 && MOON.equals(branch))) {
            wave.putBoolean(branch, true);
        }
        if (wave.getBoolean(MOON)) wave.putInt("Shift", 300);
        if (wave.getBoolean(FIRE)) wave.putInt("Ignite", 360);
        return wave;
    }

    @SubscribeEvent
    public static void spawned(GateEvent.WaveEntitySpawned event) {
        GatewayEntity gate = event.getEntity();
        CompoundTag root = state(gate);
        if (root == null || gate.isRemoved()) return;
        CompoundTag wave = prepare(gate, root);
        LivingEntity mob = event.getWaveEntity();
        String type = EntityType.getKey(mob.getType()).toString();
        String role;
        if (!wave.getBoolean("Last")) {
            if (isFinal(root)) {
                role = switch (type) {
                    case "confluence:mummy" -> SAND;
                    case "confluence:lava_slime" -> FIRE;
                    case "confluence:werewolf" -> MOON;
                    case "confluence:zombie_merman" -> SEA;
                    default -> "Unknown";
                };
            } else if (wave.getBoolean(MOON)) role = "Hunt";
            else return;
        } else if (wave.getBoolean(SAND) && mob.getType() == EntityType.HUSK) {
            role = GUARD;
            mob.setCustomName(msg("guardian").withStyle(ChatFormatting.GOLD));
            // In the final trial the shared x4 wave bonus is for the king. Guards stay at x2.
            if (isFinal(root)) healthRatio(mob, 0.5);
            wave.putInt("Guards", wave.getInt("Guards") + 1);
        } else if (wave.getBoolean(SEA) && ("confluence:zombie_merman".equals(type) || "confluence:pirate_corsair".equals(type))) {
            role = MATE;
            if (isFinal(root)) {
                mob.setCustomName(msg("mate").withStyle(ChatFormatting.AQUA));
                healthRatio(mob, 0.75);
            } else {
                healthRatio(mob, 3.0 / 2.25);
                modifier(mob, Attributes.ATTACK_DAMAGE, ATTACK, 0.05, MULTIPLY_BASE);
                modifier(mob, Attributes.MOVEMENT_SPEED, SPEED, 1.20 / 1.10 - 1, MULTIPLY_TOTAL);
            }
        } else if (wave.getBoolean(MOON) && "twilightforest:hostile_wolf".equals(type)) {
            role = "Hunt";
        } else {
            role = BOSS;
            if (isFinal(root)) mob.setCustomName(msg("king").withStyle(ChatFormatting.LIGHT_PURPLE));
            else if (wave.getBoolean(SAND)) healthRatio(mob, 1.5);
        }
        if (BOSS.equals(role) || MATE.equals(role)) wave.putUUID(role, mob.getUUID());
        mob.getPersistentData().putString(ROLE, role);
        child(wave, "Alive").putUUID(mob.getStringUUID(), mob.getUUID());
    }

    private static void healthRatio(LivingEntity mob, double ratio) {
        modifier(mob, Attributes.MAX_HEALTH, HEALTH, ratio - 1, MULTIPLY_TOTAL);
        mob.setHealth(mob.getMaxHealth());
    }
    private static void modifier(LivingEntity mob, Attribute attribute, UUID key, double amount, AttributeModifier.Operation op) {
        var value = mob.getAttribute(attribute);
        if (value == null) return;
        value.removeModifier(key);
        if (amount != 0) value.addPermanentModifier(new AttributeModifier(key, "Four Realms", amount, op));
    }
    private static LivingEntity living(GatewayEntity gate, CompoundTag wave, String role) {
        if (!wave.hasUUID(role)) return null;
        Entity e = level(gate).getEntity(wave.getUUID(role));
        return e instanceof LivingEntity mob && mob.isAlive() ? mob : null;
    }

    @SubscribeEvent
    public static void started(GateEvent.WaveStarted event) {
        GatewayEntity gate = event.getEntity();
        CompoundTag root = state(gate);
        if (root == null || gate.isRemoved()) return;
        CompoundTag wave = prepare(gate, root);
        if (isFinal(root)) {
            if (gate.getWave() < 2) {
                announce(gate, msg("pair" + gate.getWave()).withStyle(ChatFormatting.GOLD));
            } else {
                announce(gate, msg("inherit", msg(root.getString("First")), msg(root.getString("Second")))
                        .withStyle(ChatFormatting.LIGHT_PURPLE));
            }
        }
        if (wave.getBoolean(MOON) || wave.getBoolean(FIRE)) sync(gate, wave);
    }

    private static ServerPlayer attacker(Entity source) {
        for (int i = 0; i < 4 && source != null; ++i) {
            if (source instanceof ServerPlayer player) return player;
            if (source instanceof Projectile projectile) source = projectile.getOwner();
            else if (source instanceof OwnableEntity owned) source = owned.getOwner();
            else return null;
        }
        return null;
    }

    private static boolean onMoon(ServerPlayer p, GatewayEntity gate, CompoundTag wave) {
        double x = p.getX() - gate.getX(), z = p.getZ() - gate.getZ(), d2 = x * x + z * z;
        return d2 <= 225 && ((d2 > 36) == wave.getBoolean("Outer"));
    }

    // Hit events, direct health changes and the action bar share one target, including inherited charges.
    private static float breakTarget(LivingEntity boss) {
        return boss.getMaxHealth() * BREAK_HEALTH_FRACTION;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void damage(LivingDamageEvent event) {
        LivingEntity mob = event.getEntity();
        if (event.getAmount() <= 0 || mob.level().isClientSide || !FOURTH.equals(mob.level().dimension().location())
                || !mob.getPersistentData().contains(ROLE)) return;
        GatewayEntity gate = GatewayEntity.getOwner(mob);
        if (gate == null || !gate.isWaveActive()) return;
        CompoundTag root = state(gate);
        if (root == null) return;
        CompoundTag wave = root.getCompound("Wave");
        if (!wave.getCompound("Alive").contains(mob.getStringUUID())) return;
        int now = gate.getTicksActive();
        ServerPlayer player = attacker(event.getSource().getEntity());
        float amount = event.getAmount();
        if (player != null && wave.getBoolean(MOON)) {
            amount *= onMoon(player, gate, wave) ? 1 + MOON_BONUS / 100F : 1 - MOON_PENALTY / 100F;
        }
        if (BOSS.equals(mob.getPersistentData().getString(ROLE))) {
            if (wave.getBoolean(SAND)) amount *= 1 - 0.25F * Math.min(3, wave.getInt("Guards"));
            if (wave.getInt("StunEnd") > now) amount *= 1.5F;
            if (wave.contains("ChargeEnd")) {
                // LivingDamageEvent is after mitigation and absorption. Only count damage actually applicable.
                wave.putFloat("Break", wave.getFloat("Break") + Math.min(amount, mob.getHealth()));
                if (wave.getFloat("Break") >= breakTarget(mob) && amount < mob.getHealth()) {
                    interrupt(gate, wave, mob, now);
                }
            }
        }
        event.setAmount(amount);
        if (amount > 0 && wave.getBoolean("Last") && player != null && valid(player, gate)) {
            CompoundTag fighters = child(wave, "Fighters");
            if (!fighters.contains(player.getStringUUID())) {
                CompoundTag record = child(fighters, player.getStringUUID());
                record.putUUID("Id", player.getUUID());
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void killed(LivingDeathEvent event) {
        LivingEntity mob = event.getEntity();
        if (mob.level().isClientSide || !FOURTH.equals(mob.level().dimension().location())
                || !mob.getPersistentData().contains(ROLE)) return;
        GatewayEntity gate = GatewayEntity.getOwner(mob);
        if (gate == null || !gate.isWaveActive()) return;
        CompoundTag root = state(gate);
        if (root == null) return;
        CompoundTag wave = root.getCompound("Wave");
        CompoundTag alive = wave.getCompound("Alive");
        if (!alive.contains(mob.getStringUUID())) return;
        alive.remove(mob.getStringUUID());
        String role = mob.getPersistentData().getString(ROLE);
        int now = gate.getTicksActive();
        if (!wave.getBoolean("Last")) {
            if (isFinal(root)) {
                // Death events are ordered even for two kills in the same tick.
                wave.putString("Memory", role);
                wave.putInt("Kills", wave.getInt("Kills") + 1);
            }
            return;
        }
        if (GUARD.equals(role)) {
            wave.putInt("Guards", Math.max(0, wave.getInt("Guards") - 1));
            refresh(gate, wave);
        }
        if (BOSS.equals(role)) {
            wave.putBoolean("Defeated", true);
            wave.putBoolean("Regicide", wave.getInt("Guards") > 0);
            wave.remove("ChargeEnd");
            if (wave.getBoolean(MOON)) finishMoon(gate, wave);
        }
        if (wave.getBoolean(SEA) && (BOSS.equals(role) || MATE.equals(role))) {
            if (!wave.contains("DrownedAt")) {
                wave.putInt("DrownedAt", now);
                wave.putString("Survivor", BOSS.equals(role) ? MATE : BOSS);
                announce(gate, msg("pair_timer").withStyle(ChatFormatting.AQUA));
            } else {
                wave.putBoolean("Together", now - wave.getInt("DrownedAt") <= PERFECT_PAIR);
                wave.remove("Survivor");
            }
        }
        sync(gate, wave);
    }

    private static void refresh(GatewayEntity gate, CompoundTag wave) {
        LivingEntity boss = living(gate, wave, BOSS);
        if (boss == null) return;
        int dead = wave.getBoolean(SAND) ? 3 - wave.getInt("Guards") : 0;
        int heat = wave.getInt("Heat");
        boolean last = wave.getBoolean("Rage") && BOSS.equals(wave.getString("Survivor"));
        double atk = dead * 0.20 + heat * 0.2 + (last ? 0.5 : 0)
                + (wave.getBoolean("Frenzy") ? 0.15 : 0) + (wave.getBoolean("Collapse") ? 0.30 : 0);
        double speed = dead * 0.10 + heat * 0.1 + (last ? 0.2 : 0)
                + (wave.getBoolean("Frenzy") ? 0.2 : 0) + (wave.getBoolean("Collapse") ? 0.20 : 0);
        modifier(boss, Attributes.ATTACK_DAMAGE, POWER, atk, MULTIPLY_BASE);
        modifier(boss, Attributes.MOVEMENT_SPEED, HASTE, speed, MULTIPLY_TOTAL);
    }

    private static boolean wonMoon(CompoundTag record, int shifts) {
        int required = Math.min(3, Math.max(1, shifts));
        return record.getInt("Best") >= required;
    }

    private static void checkMoon(GatewayEntity gate, CompoundTag wave) {
        CompoundTag fighters = wave.getCompound("Fighters");
        for (String key : fighters.getAllKeys()) {
            CompoundTag record = fighters.getCompound(key);
            ServerPlayer player = level(gate).getServer().getPlayerList().getPlayer(record.getUUID("Id"));
            boolean correct = player != null && valid(player, gate) && onMoon(player, gate, wave);
            int streak = correct ? record.getInt("Streak") + 1 : 0;
            record.putInt("Streak", streak);
            record.putInt("Best", Math.max(streak, record.getInt("Best")));
        }
    }

    private static void finishMoon(GatewayEntity gate, CompoundTag wave) {
        if (wave.getInt("Shifts") == 0) checkMoon(gate, wave);
        CompoundTag fighters = wave.getCompound("Fighters");
        for (String key : fighters.getAllKeys()) {
            if (wonMoon(fighters.getCompound(key), wave.getInt("Shifts"))) {
                wave.putBoolean("MoonWon", true);
                break;
            }
        }
    }

    private static int interval(CompoundTag wave, int normal) {
        return wave.getBoolean("Collapse") ? normal * 4 / 5 : normal;
    }

    /** A phase transition never consumes an already announced three-second warning. */
    private static void shorten(CompoundTag wave, String timer, int now, int numerator, int denominator, int min) {
        if (!wave.contains(timer)) return;
        int left = wave.getInt(timer) - now;
        if (left > min) wave.putInt(timer, now + Math.max(min, left * numerator / denominator));
    }

    private static void moon(GatewayEntity gate, CompoundTag wave, int now) {
        int remaining = wave.getInt("Shift") - now;
        if (remaining == WARNING) {
            sound(gate, SoundEvents.AMETHYST_BLOCK_CHIME, 1.7F);
            sync(gate, wave);
        }
        if (remaining > 0) return;
        wave.putBoolean("Outer", !wave.getBoolean("Outer"));
        wave.putInt("Shift", now + interval(wave, wave.getBoolean("Frenzy") ? 200 : 300));
        if (wave.getBoolean("Last") && !wave.getBoolean("Defeated")) {
            wave.putInt("Shifts", wave.getInt("Shifts") + 1);
            checkMoon(gate, wave);
        }
        sound(gate, SoundEvents.AMETHYST_BLOCK_CHIME, 0.8F);
        sync(gate, wave);
    }

    private static void interrupt(GatewayEntity gate, CompoundTag wave, LivingEntity boss, int now) {
        wave.remove("ChargeEnd");
        wave.putInt("Heat", Math.max(0, wave.getInt("Heat") - 1));
        wave.putInt("StunEnd", now + STUN);
        if (boss instanceof Mob mob && !mob.isNoAi()) {
            wave.putBoolean("RestoreAI", true);
            mob.setNoAi(true);
            mob.getNavigation().stop();
            mob.setDeltaMovement(0, Math.min(0, mob.getDeltaMovement().y), 0);
        }
        refresh(gate, wave);
        sound(gate, SoundEvents.FIRE_EXTINGUISH, 1.25F);
        announce(gate, msg("interrupted").withStyle(ChatFormatting.GREEN));
        sync(gate, wave);
    }

    private static void restoreAI(CompoundTag wave, LivingEntity boss) {
        if (wave.getBoolean("RestoreAI") && boss instanceof Mob mob) mob.setNoAi(false);
        wave.remove("RestoreAI");
        wave.remove("StunEnd");
    }

    private static void fire(GatewayEntity gate, CompoundTag wave, LivingEntity boss, int now) {
        if (wave.contains("StunEnd")) {
            if (now < wave.getInt("StunEnd")) return;
            restoreAI(wave, boss);
            wave.putInt("Ignite", now + interval(wave, 360));
            sync(gate, wave);
        } else if (wave.contains("ChargeEnd")) {
            // Some modded attacks write health directly. Never add that delta a second time.
            float lost = Math.max(wave.getFloat("Break"), wave.getFloat("Initial") - boss.getHealth());
            wave.putFloat("Break", lost);
            if (lost >= breakTarget(boss)) {
                interrupt(gate, wave, boss, now);
            } else if (now >= wave.getInt("ChargeEnd")) {
                wave.remove("ChargeEnd");
                wave.putBoolean("Overloaded", true);
                wave.putInt("Heat", Math.min(3, wave.getInt("Heat") + 1));
                wave.putInt("Ignite", now + interval(wave, 360));
                wave.putInt("Pulse", now);
                wave.putDouble("X", boss.getX());
                // Keep the front on the arena floor even when the lava slime is mid-jump.
                wave.putDouble("Y", gate.getY());
                wave.putDouble("Z", boss.getZ());
                wave.remove("Burnt");
                refresh(gate, wave);
                announce(gate, msg("overload", wave.getInt("Heat")).withStyle(ChatFormatting.RED));
                sound(gate, SoundEvents.BLAZE_SHOOT, 0.7F);
                sync(gate, wave);
            }
        } else if (now >= wave.getInt("Ignite")) {
            wave.remove("Ignite");
            wave.putInt("ChargeEnd", now + CHARGE);
            wave.putFloat("Initial", boss.getHealth());
            wave.putFloat("Break", 0);
            sound(gate, SoundEvents.FIRECHARGE_USE, 0.75F);
            announce(gate, msg("charging").withStyle(ChatFormatting.GOLD));
            sync(gate, wave);
        }
        if (!wave.contains("Pulse")) return;
        int age = now - wave.getInt("Pulse");
        if (age > AstralTrialPacket.PULSE_TICKS) {
            wave.remove("Pulse");
            wave.remove("Burnt");
            return;
        }
        double r = AstralTrialPacket.pulseRadius(age);
        CompoundTag burnt = child(wave, "Burnt");
        for (ServerPlayer p : level(gate).players()) {
            if (!valid(p, gate) || p.isCreative() || burnt.contains(p.getStringUUID())) continue;
            double x = p.getX() - wave.getDouble("X"), z = p.getZ() - wave.getDouble("Z");
            // A front can cover a stationary player for four ticks. Allow a normal jump
            // to clear it for longer than one tick around the top of the arc.
            if (Math.abs(Math.sqrt(x*x + z*z) - r) > 0.85 || Math.abs(p.getY() - wave.getDouble("Y")) > 0.70) continue;
            burnt.putBoolean(p.getStringUUID(), true);
            // A low, jumpable, once-per-pulse front. No explosion, fire blocks or invulnerability bypass.
            var attack = boss.getAttribute(Attributes.ATTACK_DAMAGE);
            p.hurt(boss.damageSources().mobAttack(boss), (float) Math.max(1, (attack == null ? 10 : attack.getValue()) * 0.6));
        }
    }

    private static void tide(GatewayEntity gate, CompoundTag wave, int now) {
        if (!wave.contains("Survivor") || wave.getBoolean("Rage")) return;
        if (now - wave.getInt("DrownedAt") <= interval(wave, PAIR_LIMIT)) return;
        LivingEntity survivor = living(gate, wave, wave.getString("Survivor"));
        if (survivor == null) return;
        wave.putBoolean("Rage", true);
        survivor.heal(survivor.getMaxHealth() * SURVIVOR_HEAL_FRACTION);
        if (BOSS.equals(wave.getString("Survivor"))) refresh(gate, wave);
        else {
            modifier(survivor, Attributes.ATTACK_DAMAGE, POWER, 0.5, MULTIPLY_BASE);
            modifier(survivor, Attributes.MOVEMENT_SPEED, HASTE, 0.2, MULTIPLY_TOTAL);
        }
        level(gate).sendParticles(ParticleTypes.SPLASH, survivor.getX(), survivor.getY() + 1, survivor.getZ(), 28, 0.65, 0.7, 0.65, 0.15);
        announce(gate, msg("rage").withStyle(ChatFormatting.DARK_AQUA));
    }

    // Gateways drops unresolved UUIDs on the first tick after load. Give adjacent chunks
    // time to attach again. An unloaded or discarded boss must not count as a real kill.
    private static boolean reconcile(GatewayEntity gate, CompoundTag wave, Set<LivingEntity> tracked) {
        CompoundTag alive = wave.getCompound("Alive");
        if (alive.isEmpty() || wave.getBoolean("Attached")) return true;
        for (String key : alive.getAllKeys()) {
            Entity entity = level(gate).getEntity(alive.getUUID(key));
            if (entity instanceof LivingEntity mob && gate.equals(GatewayEntity.getOwner(mob))) {
                tracked.add(mob);
            } else {
                int missing = wave.getInt("Missing") + 1;
                wave.putInt("Missing", missing);
                if (missing >= 100) gate.onFailure(tracked, GatewayEntity.FailureReason.ENTITY_DISCARDED);
                return false;
            }
        }
        wave.remove("Missing");
        wave.putBoolean("Attached", true);
        return true;
    }

    public static boolean tick(GatewayEntity gate, Set<LivingEntity> tracked) {
        CompoundTag root = state(gate);
        if (root == null) return true;
        CompoundTag wave = root.getCompound("Wave");
        if (root.getBoolean("Incomplete") || (wave.getBoolean("Last") && (!wave.hasUUID(BOSS)
                || (wave.getBoolean(SEA) && !wave.hasUUID(MATE))
                || (wave.getBoolean("King") && (!root.contains("First") || !root.contains("Second")))))) {
            gate.onFailure(tracked, GatewayEntity.FailureReason.ENTITY_DISCARDED);
            return false;
        }
        if (!reconcile(gate, wave, tracked)) return false;
        int now = gate.getTicksActive();
        if (!wave.getBoolean("Last") && !wave.getBoolean(MOON)) return true;
        LivingEntity boss = living(gate, wave, BOSS);
        if (boss != null) {
            if (wave.getBoolean("King") && !wave.getBoolean("Collapse") && boss.getHealth() <= boss.getMaxHealth() * 0.25F) {
                wave.putBoolean("Collapse", true);
                shorten(wave, "Ignite", now, 4, 5, 1);
                shorten(wave, "Shift", now, 4, 5, WARNING);
                refresh(gate, wave);
                level(gate).sendParticles(ParticleTypes.REVERSE_PORTAL, boss.getX(), boss.getY() + 1, boss.getZ(), 48, 1.2, 1.5, 1.2, 0.08);
                announce(gate, msg("collapse").withStyle(ChatFormatting.LIGHT_PURPLE));
                sound(gate, SoundEvents.RESPAWN_ANCHOR_CHARGE, 0.75F);
                sync(gate, wave);
            } else if (!wave.getBoolean("King") && wave.getBoolean(MOON) && !wave.getBoolean("Frenzy")
                    && boss.getHealth() <= boss.getMaxHealth() * 0.5F) {
                wave.putBoolean("Frenzy", true);
                shorten(wave, "Shift", now, 2, 3, WARNING);
                refresh(gate, wave);
                announce(gate, msg("frenzy").withStyle(ChatFormatting.GREEN));
            }
            if (wave.getBoolean(FIRE)) fire(gate, wave, boss, now);
        }
        if (wave.getBoolean(MOON)) moon(gate, wave, now);
        if (wave.getBoolean(SEA)) tide(gate, wave, now);
        if (now % 20 == 0) {
            if (wave.getBoolean(MOON) || wave.contains("ChargeEnd") || wave.contains("Pulse")) sync(gate, wave);
            status(gate, wave, boss, now);
        }
        return true;
    }

    private static int seconds(int ticks) { return Math.max(0, (ticks + 19) / 20); }

    private static void status(GatewayEntity gate, CompoundTag wave, LivingEntity boss, int now) {
        MutableComponent line = Component.empty();
        if (boss != null && wave.getBoolean(SAND)) {
            int guards = wave.getInt("Guards");
            line.append(msg("shield", guards, guards * 25).withStyle(ChatFormatting.GOLD));
        }
        if (boss != null && wave.getBoolean(FIRE)) {
            if (wave.contains("ChargeEnd")) {
                int percent = Math.min(100, (int) (100.0 * wave.getFloat("Break") / breakTarget(boss)));
                line.append(msg("break", percent, seconds(wave.getInt("ChargeEnd") - now)).withStyle(ChatFormatting.RED));
            } else if (wave.contains("StunEnd")) {
                line.append(msg("stun", seconds(wave.getInt("StunEnd") - now)).withStyle(ChatFormatting.GREEN));
            } else {
                line.append(msg("heat", wave.getInt("Heat"), seconds(wave.getInt("Ignite") - now)).withStyle(ChatFormatting.GOLD));
            }
        }
        if (wave.contains("Survivor") && !wave.getBoolean("Rage")) {
            int age = now - wave.getInt("DrownedAt");
            if (!line.getSiblings().isEmpty()) line.append("  ");
            line.append(msg("tide", seconds(PERFECT_PAIR - age), seconds(interval(wave, PAIR_LIMIT) - age)).withStyle(ChatFormatting.AQUA));
        }
        for (ServerPlayer p : level(gate).players()) {
            if (!valid(p, gate)) continue;
            MutableComponent view = line.copy();
            if (wave.getBoolean(MOON)) {
                boolean out = wave.getBoolean("Outer"), right = onMoon(p, gate, wave);
                int left = wave.getInt("Shift") - now;
                if (!view.getSiblings().isEmpty()) view.append("  ");
                view.append(msg("moon", msg(out ? "outer" : "inner"), right ? MOON_RIGHT : MOON_WRONG, seconds(left))
                        .withStyle(right ? ChatFormatting.GREEN : ChatFormatting.RED));
                if (left <= WARNING) view.append(" ").append(msg("next", msg(out ? "inner" : "outer")).withStyle(ChatFormatting.YELLOW));
            }
            if (!view.getSiblings().isEmpty()) p.displayClientMessage(view, true);
        }
    }

    private static void sync(GatewayEntity gate, CompoundTag wave) {
        int now = gate.getTicksActive();
        int flags = 0;
        if (wave.getBoolean(MOON)) {
            flags |= AstralTrialPacket.MOON;
            if (wave.getBoolean("Outer")) flags |= AstralTrialPacket.OUTER;
            if (wave.getInt("Shift") - now <= WARNING) flags |= AstralTrialPacket.WARNING;
        }
        if (wave.getBoolean("Collapse")) flags |= AstralTrialPacket.COLLAPSE;
        Vec3 epicenter = gate.position();
        int age = 0;
        if (wave.contains("Pulse") && !wave.getBoolean("Defeated")) {
            flags |= AstralTrialPacket.PULSE;
            epicenter = new Vec3(wave.getDouble("X"), wave.getDouble("Y"), wave.getDouble("Z"));
            age = now - wave.getInt("Pulse");
        } else if (wave.contains("ChargeEnd")) {
            LivingEntity boss = living(gate, wave, BOSS);
            if (boss != null) {
                flags |= AstralTrialPacket.CHARGE;
                epicenter = boss.position();
                age = CHARGE - (wave.getInt("ChargeEnd") - now);
            }
        }
        AstralTrialPacket.send(gate, flags, epicenter, age);
    }

    @SubscribeEvent
    public static void reattached(net.minecraftforge.event.entity.EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() && event.getEntity() instanceof GatewayEntity gate) {
            CompoundTag root = state(gate);
            if (root != null) root.getCompound("Wave").remove("Attached");
        }
    }

    @SubscribeEvent
    public static void ended(GateEvent.WaveEnd event) {
        GatewayEntity gate = event.getEntity();
        CompoundTag root = state(gate);
        if (root == null) return;
        CompoundTag wave = root.getCompound("Wave");
        AstralTrialPacket.send(gate, 0, gate.position(), 0);
        if (!wave.getCompound("Alive").isEmpty()) root.putBoolean("Incomplete", true);
        if (isFinal(root) && !wave.getBoolean("Last")) {
            String memory = wave.getString("Memory");
            if (wave.getInt("Kills") != 2 || !(gate.getWave() == 0
                    ? SAND.equals(memory) || FIRE.equals(memory)
                    : MOON.equals(memory) || SEA.equals(memory))) {
                root.putBoolean("Incomplete", true);
                return;
            }
            root.putString(gate.getWave() == 0 ? "First" : "Second", memory);
            announce(gate, msg("memory", msg(memory)).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    @SubscribeEvent
    public static void failed(GateEvent.Failed event) {
        GatewayEntity gate = event.getEntity();
        CompoundTag root = state(gate);
        if (root == null) return;
        CompoundTag wave = root.getCompound("Wave");
        restoreAI(wave, living(gate, wave, BOSS));
        AstralTrialPacket.send(gate, 0, gate.position(), 0);
        root.putBoolean("Incomplete", true);
    }

    @SubscribeEvent
    public static void completed(GateEvent.Completed event) {
        GatewayEntity gate = event.getEntity();
        CompoundTag root = state(gate);
        if (root == null || root.getBoolean("Incomplete") || root.getBoolean("Paid")) return;
        root.putBoolean("Paid", true);
        CompoundTag wave = root.getCompound("Wave");
        CompoundTag fighters = wave.getCompound("Fighters");
        boolean perfect = wave.getBoolean("Last") && wave.getBoolean("Defeated") && !fighters.isEmpty()
                && (!wave.getBoolean(SAND) || wave.getBoolean("Regicide"))
                && (!wave.getBoolean(FIRE) || !wave.getBoolean("Overloaded"))
                && (!wave.getBoolean(MOON) || wave.getBoolean("MoonWon"))
                && (!wave.getBoolean(SEA) || wave.getBoolean("Together"));
        ServerLevel level = level(gate);
        if (isFinal(root) && wave.getBoolean("Last") && wave.getBoolean("Defeated")) {
            for (String key : fighters.getAllKeys()) {
                CompoundTag record = fighters.getCompound(key);
                boolean earned = perfect && (!wave.getBoolean(MOON) || wonMoon(record, wave.getInt("Shifts")));
                AchievementObservations.convergenceCleared(level, record.getUUID("Id"), earned);
            }
        }
        if (!perfect) {
            announce(gate, msg("cleared").withStyle(ChatFormatting.GRAY));
            return;
        }
        String branch = root.getString("Branch");
        var table = level.getServer().getLootData().getLootTable(loc("kubejs:rewards/dr4_" + branch + "_bonus"));
        var params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, gate.position())
                .create(LootContextParamSets.CHEST);
        table.getRandomItems(params, gate::spawnCompletionItem);
        announce(gate, msg("bonus." + branch).withStyle(ChatFormatting.GOLD));
        sound(gate, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.1F);
    }
}
