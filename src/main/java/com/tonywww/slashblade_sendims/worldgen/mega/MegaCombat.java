package com.tonywww.slashblade_sendims.worldgen.mega;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.common.util.FakePlayer;

import java.util.HashMap;
import java.util.UUID;

/** Shared per-room progress. Only a rostered root entity can pay or advance a fight. */
public final class MegaCombat {
    static final String MARK = "sdbf.mega_guard";
    private static final String ROOMS = "Combat";

    private MegaCombat() {}

    static boolean participant(ServerPlayer player, MegaRoom room) {
        return player != null && !(player instanceof FakePlayer) && !player.isSpectator() && player.isAlive()
                && room.box().isInside(player.blockPosition()) && (room.airside() || MegaProtection.admitted(player, room));
    }

    private static boolean relevant(MegaRoom room) {
        if (room.airside() || room.battle()) return true;
        return switch (room.role()) {
            case "hub", "hall", "cache", "entry", "gate", "side", "stair", "switch", "alternate",
                    "sample", "fight", "core", "arena" -> true;
            default -> false; // scenery, public approaches, doors and transit spans
        };
    }

    private static CompoundTag state(MegaRun run, int slot) {
        return run.data().getCompound(ROOMS).getCompound(Integer.toString(slot));
    }

    static boolean spent(MegaRun run, int slot) {
        return !state(run, slot).isEmpty();
    }

    static boolean fighting(MegaRun run, int slot) {
        return spent(run, slot) && !state(run, slot).getCompound("Live").isEmpty();
    }

    static boolean done(MegaRun run, int slot) {
        return state(run, slot).getBoolean("Done");
    }

    public static void visit(ServerPlayer player, MegaRoom room, MegaRun run) {
        if (!relevant(room) || done(run, room.slot()) || !participant(player, room)) return;
        if (spent(run, room.slot())) {
            advance(player, room, run);
            return;
        }
        if (player.serverLevel().getDifficulty() == Difficulty.PEACEFUL || !ready(player, room, run)) return;
        spend(player, room, run);
    }

    private static boolean ready(ServerPlayer player, MegaRoom room, MegaRun run) {
        if (room.airside()) return true; // Airfield also checks floor, deck, objective and sight line.
        int y = player.blockPosition().getY() - room.center().getY();
        if (y < 0 || y > (room.role().equals("stair") ? 24 : room.district() ? 13 : 10)) return false;
        ServerLevel level = player.serverLevel();
        if (!level.isPositionEntityTicking(room.center())) return false;
        if (room.district() && !ExpanseTerrain.inside(level, room, player.blockPosition(), false)) return false;
        return !room.battle() || ExpanseCombat.ready(level, room, run);
    }

    public static boolean activate(ServerPlayer player, MegaRoom room, MegaRun run) {
        if (!relevant(room) || !participant(player, room) || done(run, room.slot())) return false;
        if (spent(run, room.slot())) {
            muster(player, room, run);
            return true;
        }
        if (!ready(player, room, run)) return false;
        spend(player, room, run);
        return true;
    }

    static boolean waxFinaleStarted(MegaRun run) {
        // In wax the arena replaces the core. A spent point keeps its record.
        if (run.has("final")) return true;
        CompoundTag rooms = run.data().getCompound(ROOMS);
        for (String slot : rooms.getAllKeys()) {
            if (rooms.getCompound(slot).getBoolean("Major")) return true;
        }
        return false;
    }

    private static void spend(ServerPlayer player, MegaRoom room, MegaRun run) {
        CompoundTag point = new CompoundTag(), rooms = run.data().getCompound(ROOMS);
        point.put("Live", new CompoundTag());
        if (room.role().equals("core") || room.role().equals("arena")) point.putBoolean("Major", true);
        if (player.serverLevel().getDifficulty() != Difficulty.PEACEFUL)
            MegaDeployment.draw(player, room, run, point);
        // Joining entities are checked against the roster during addFreshEntity.
        rooms.put(Integer.toString(room.slot()), point);
        run.data().put(ROOMS, rooms);
        run.dirty();
        advance(player, room, run);
    }

    private static void advance(ServerPlayer player, MegaRoom room, MegaRun run) {
        CompoundTag point = state(run, room.slot());
        CompoundTag live = point.getCompound("Live");
        if (!live.isEmpty()) reconcile(player.serverLevel(), room, run, live);
        MegaDeployment.feed(player, room, run, point);
        if (!MegaDeployment.pending(point) && point.getCompound("Live").isEmpty())
            settle(player.serverLevel(), room, run, player);
    }

    static final class Watch {
        long next;
        HashMap<String,Long> missing;
    }

    // An entity may be temporarily absent while its chunk is being promoted. Only
    // recover after five continuous seconds with a player here and every assigned
    // chunk entity-ticking. No tickets, entity scans or credit for a vanished guard.
    private static void reconcile(ServerLevel level, MegaRoom room, MegaRun run, CompoundTag live) {
        if (run.checks == null) run.checks = new it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap<>();
        Watch watch = run.checks.get(room.slot());
        long now = level.getGameTime();
        if (watch == null) {
            watch = new Watch();
            run.checks.put(room.slot(), watch);
        }
        if (now < watch.next) return;
        if (now > watch.next + 8) watch.missing = null;
        watch.next = now + 20;
        var b = room.box();
        for (int cx = b.minX() >> 4; cx <= (b.maxX() >> 4); cx++) {
            for (int cz = b.minZ() >> 4; cz <= (b.maxZ() >> 4); cz++) {
                if (!level.isPositionEntityTicking(new BlockPos(cx << 4, b.minY(), cz << 4))) {
                    watch.missing = null;
                    return;
                }
            }
        }
        var entries = live.getAllKeys().iterator();
        while (entries.hasNext()) {
            String unit = entries.next();
            if (level.getEntity(live.getUUID(unit)) != null) {
                if (watch.missing != null) watch.missing.remove(unit);
                continue;
            }
            if (watch.missing == null) watch.missing = new HashMap<>();
            Long since = watch.missing.putIfAbsent(unit, now);
            if (since != null && now - since >= 100) {
                entries.remove();
                watch.missing.remove(unit);
                run.dirty();
            }
        }
    }

    /** The floor panel highlights the survivors, without bypassing the same grace period. */
    private static void muster(ServerPlayer player, MegaRoom room, MegaRun run) {
        ServerLevel level = player.serverLevel();
        CompoundTag live = state(run, room.slot()).getCompound("Live");
        for (String unit : live.getAllKeys()) {
            if (level.getEntity(live.getUUID(unit)) instanceof Mob mob)
                mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200));
        }
        advance(player, room, run);
    }

    public static boolean marked(Entity entity) {
        return entity != null && entity.getTags().contains(MARK) && entity.getPersistentData().contains(MARK, Tag.TAG_COMPOUND);
    }

    static CompoundTag mark(Entity entity) {
        return entity.getPersistentData().getCompound(MARK);
    }

    static void bind(Mob mob, MegaRoom room, String unit) {
        CompoundTag tag = new CompoundTag();
        tag.putLong("Id", room.id());
        tag.putInt("Slot", room.slot());
        tag.putLong("Center", room.center().asLong());
        tag.putString("Dimension", mob.level().dimension().location().toString());
        tag.putString("Unit", unit);
        tag.putString("Site", room.site());
        if (room.airside()) tag.putBoolean("Sortie", true);
        if (room.finale()) tag.putBoolean("Finale", true);
        tag.putUUID("Root", mob.getUUID());
        mob.addTag(MARK);
        mob.getPersistentData().put(MARK, tag);
    }

    /** The live roster this guard, or the guard behind this shot, is still on. */
    private static CompoundTag roster(ServerLevel level, Entity entity) {
        CompoundTag tag = mark(entity);
        if (!tag.hasUUID("Root") || !tag.getString("Dimension").equals(level.dimension().location().toString())) return null;
        UUID root = tag.getUUID("Root");
        if (!tag.getBoolean("Child") && !root.equals(entity.getUUID())) return null;
        MegaRun run = MegaRun.find(level, tag.getLong("Id"));
        int slot = tag.getInt("Slot");
        if (run == null || !spent(run, slot)) return null;
        CompoundTag live = state(run, slot).getCompound("Live");
        String unit = tag.getString("Unit");
        return live.hasUUID(unit) && root.equals(live.getUUID(unit)) ? live : null;
    }

    static boolean enlisted(ServerLevel level, Entity entity) {
        return roster(level, entity) != null;
    }

    static MegaRoom home(ServerLevel level, Entity entity) {
        CompoundTag tag = mark(entity);
        long id = tag.getLong("Id"), center = tag.getLong("Center");
        int slot = tag.getInt("Slot");
        if (tag.getBoolean("Sortie")) return Airfield.resolve(level,id,slot,center);
        for (MegaRoom room : MegaIndex.near(level, BlockPos.of(center))) {
            if (room.id() == id && room.slot() == slot) return room;
        }
        return null;
    }

    /** Any kind of loss counts. The credit is separate, for the player who was fighting. */
    static void strike(ServerLevel level, Entity guard, ServerPlayer winner) {
        CompoundTag tag = mark(guard), live = tag.getBoolean("Child") ? null : roster(level, guard);
        if (live == null) return;
        live.remove(tag.getString("Unit"));
        MegaRun run = MegaRun.of(level, tag.getLong("Id"));
        run.dirty();
        if (winner == null) return;
        int tier = MegaCombatWaves.tier(tag.getString("Unit"));
        if (tier != 0) MegaGuardLoot.award(level, guard, winner, tier);
        MegaEvents.enroll(winner, run);
        MegaRoom room = home(level, guard);
        if (room != null) settle(level, room, run, winner);
    }

    /** Closes a spent point once nobody is left on its roster. Runs for a player only, never from a removal callback. */
    private static void settle(ServerLevel level, MegaRoom room, MegaRun run, ServerPlayer winner) {
        CompoundTag state = state(run, room.slot());
        if (state.getBoolean("Done") || MegaDeployment.pending(state) || !state.getCompound("Live").isEmpty()) return;
        if (run.checks != null) {
            run.checks.remove(room.slot());
            if (run.checks.isEmpty()) run.checks = null;
        }
        if (room.battle() && ExpanseCombat.rally(level, room, run)) return;
        state.remove("Live");
        state.putBoolean("Done", true);
        run.dirty();
        if (!MegaCombatWaves.battle(room, run)) return;
        BlockPos center = room.center();
        level.sendParticles(ParticleTypes.END_ROD, center.getX() + .5, center.getY() + 1.5,
                center.getZ() + .5, 20, .9, .4, .9, .04);
        if (room.battle()) ExpanseCombat.victory(level, room, run);
        else if (room.airside()) Airfield.victory(level, room, run, winner);
        else MegaEvents.victory(level, room, run, winner);
    }
}
