package com.tonywww.slashblade_sendims.worldgen.mega;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.common.util.FakePlayer;

import java.util.UUID;

/** The queue holds only unfinished units. A live UUID is a revocable claim on one unit. */
public final class MegaCombat {
    static final String MARK = "sdbf.mega_guard";
    private static final String ROOMS = "Combat";
    private static final int TIMEOUT = 40;
    private static final int LIMIT = 8;

    private MegaCombat() {}

    static boolean participant(ServerPlayer player, MegaRoom room) {
        return player != null && !(player instanceof FakePlayer) && !player.isSpectator() && player.isAlive()
                && room.box().isInside(player.blockPosition()) && (room.airside() || MegaProtection.admitted(player, room));
    }

    private static boolean relevant(MegaRoom room) {
        return room.airside() || room.role().equals("fight") || room.role().equals("core") || room.role().equals("arena");
    }

    private static boolean optional(MegaRoom room) {
        return room.role().equals("arena") && !room.finale();
    }

    public static void visit(ServerPlayer player, MegaRoom room, MegaRun run) {
        if (!relevant(room) || player.serverLevel().getDifficulty() == Difficulty.PEACEFUL) return;
        CompoundTag state = state(run, room.slot());
        long now = player.serverLevel().getGameTime();
        if (state.getBoolean("Done") || optional(room) && expired(state, now)) return;
        if (state.contains("Seen") && now == state.getLong("Seen")) return;
        if (!participant(player, room)) return;
        // A doorway or an observation balcony is not the arena floor.
        if (state.isEmpty() && room.role().equals("arena")
                && (player.getY() > room.center().getY() + 8 || !room.center().closerThan(player.blockPosition(), 19))) return;
        engage(player, room, run, state, now);
    }

    public static boolean activate(ServerPlayer player, MegaRoom room, MegaRun run) {
        if (!relevant(room) || !participant(player, room)) return false;
        CompoundTag state = state(run, room.slot());
        if (state.getBoolean("Done")) return false;
        ServerLevel level = player.serverLevel();
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            if (state.isEmpty()) attach(run, room, state);
            release(level, state);
            finish(level, room, run, state, player);
            return true;
        }
        engage(player, room, run, state, level.getGameTime());
        return true;
    }

    private static CompoundTag state(MegaRun run, int slot) {
        return run.data().getCompound(ROOMS).getCompound(Integer.toString(slot));
    }

    static boolean active(MegaRun run,int slot,long now) {
        var state=state(run,slot);
        return !state.getBoolean("Done") && !expired(state,now);
    }

    static boolean waxFinaleStarted(MegaRun run) {
        // In wax the arena replaces the core. Its saved plan survives a retreat or chunk unload.
        if (run.has("final")) return true;
        CompoundTag rooms = run.data().getCompound(ROOMS);
        for (String slot : rooms.getAllKeys()) {
            if (rooms.getCompound(slot).getBoolean("Major")) return true;
        }
        return false;
    }

    private static void attach(MegaRun run, MegaRoom room, CompoundTag state) {
        CompoundTag rooms = run.data().getCompound(ROOMS);
        rooms.put(Integer.toString(room.slot()), state);
        run.data().put(ROOMS, rooms);
        run.dirty();
    }

    private static void engage(ServerPlayer player, MegaRoom room, MegaRun run, CompoundTag state, long now) {
        ServerLevel level = player.serverLevel();
        if (state.contains("Seen") && state.getLong("Seen") == now) return;
        CompoundTag rooms = run.data().getCompound(ROOMS);
        int used = 0;
        for (String key : rooms.getAllKeys()) {
            CompoundTag other = rooms.getCompound(key);
            if (other.getBoolean("Done")) continue;
            if (expired(other, now)) {
                if (other.contains("Live")) {
                    release(level, other);
                    run.dirty();
                }
                continue;
            }
            if (other != state && other.getBoolean("Major") && !room.role().equals("fight") && !room.airside()) return;
            CompoundTag live = other.getCompound("Live");
            used += live.size();
            if (!live.isEmpty() && other.getBoolean("Brood")) used += 3;
        }
        if (state.isEmpty()) {
            boolean party = level.players().stream().anyMatch(p -> p != player && participant(p, room));
            state.put("Queue", MegaCombatWaves.plan(level, room, run, party));
            state.putBoolean("Major", !room.role().equals("fight") && !room.airside());
            if (run.has("isolate_crops")) state.putBoolean("Crops", true);
            attach(run, room, state);
        }
        state.putLong("Seen", now);
        run.dirty();
        if (state.getLong("Next") > now) return;
        ListTag queue = queue(state);
        if (queue.isEmpty()) return;
        CompoundTag wave = queue.getCompound(0);
        CompoundTag live = state.getCompound("Live");
        boolean queen = MegaCombatWaves.QUEEN.equals(wave.getString("0"));
        state.putBoolean("Brood", queen);
        state.put("Live", live);
        for (String unit : wave.getAllKeys()) {
            if (live.hasUUID(unit)) {
                Entity existing = level.getEntity(live.getUUID(unit));
                if (existing != null && !existing.isRemoved()) {
                    state.remove("Missing" + unit);
                    if (existing instanceof Mob mob && (!(mob.getTarget() instanceof ServerPlayer target)
                            || target.serverLevel() != level || !participant(target, room))) mob.setTarget(player);
                    continue;
                }
                // Entity chunk I/O can lag behind block chunks. Give the old UUID time to rejoin.
                String missing = "Missing" + unit;
                if (!state.contains(missing)) state.putLong(missing, now);
                if (now - state.getLong(missing) < 60) continue;
                live.remove(unit);
                state.remove(missing);
                used -= queen ? 4 : 1;
            }
            int weight = queen ? 4 : 1;
            if (used + weight > LIMIT) break;
            String type = wave.getString(unit);
            if (!MegaBoss.spawn(player, room, state, unit, type)) {
                state.putLong("Next", now + 30);
                break;
            }
            used += weight;
        }
    }

    private static boolean expired(CompoundTag state, long now) {
        long last = state.getLong("Seen");
        return !state.contains("Seen") || now < last || now - last > TIMEOUT;
    }

    private static ListTag queue(CompoundTag state) {
        return state.getList("Queue", Tag.TAG_COMPOUND);
    }

    /** Invalidate first, so an unloaded copy can never claim a replacement's kill. */
    private static void release(ServerLevel level, CompoundTag state) {
        CompoundTag live = state.getCompound("Live");
        state.remove("Live");
        for (String unit : live.getAllKeys()) {
            state.remove("Missing" + unit);
            if (live.hasUUID(unit)) {
                Entity old = level.getEntity(live.getUUID(unit));
                if (marked(old)) old.discard();
            }
        }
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
        tag.putUUID("Root", mob.getUUID());
        mob.addTag(MARK);
        mob.getPersistentData().put(MARK, tag);
    }

    static MegaRoom current(ServerLevel level, Entity entity) {
        CompoundTag tag = mark(entity);
        if (!tag.hasUUID("Root") || !tag.getString("Dimension").equals(level.dimension().location().toString())) return null;
        UUID root = tag.getUUID("Root");
        if (!tag.getBoolean("Child") && !root.equals(entity.getUUID())) return null;
        long id = tag.getLong("Id");
        int slot = tag.getInt("Slot");
        CompoundTag state = state(MegaRun.of(level, id), slot);
        CompoundTag live = state.getCompound("Live");
        String unit = tag.getString("Unit");
        if (expired(state, level.getGameTime()) || !live.hasUUID(unit) || !root.equals(live.getUUID(unit))) return null;
        if (tag.getBoolean("Sortie")) return Airfield.resolve(level,id,slot,tag.getLong("Center"));
        for (MegaRoom room : MegaIndex.near(level, BlockPos.of(tag.getLong("Center")))) {
            if (room.id() == id && room.slot() == slot) return room;
        }
        return null;
    }

    static void defeat(ServerLevel level, Mob mob, ServerPlayer winner) {
        MegaRoom room = current(level, mob);
        if (room == null || mark(mob).getBoolean("Child")) return;
        MegaRun run = MegaRun.of(level, room.id());
        CompoundTag state = state(run, room.slot());
        String unit = mark(mob).getString("Unit");
        state.getCompound("Live").remove(unit);
        state.remove("Missing" + unit);
        state.putLong("Next", level.getGameTime() + 20);
        run.dirty();
        // Non-combat removals, commands and unattended environmental deaths earn no credit.
        if (winner == null || winner.serverLevel() != level || !participant(winner, room)
                || !room.box().isInside(mob.blockPosition()) || level.getDifficulty() == Difficulty.PEACEFUL) return;
        MegaEvents.enroll(winner, run);
        ListTag waves = queue(state);
        CompoundTag wave = waves.getCompound(0);
        wave.remove(unit);
        if (!wave.isEmpty()) return;
        waves.remove(0);
        state.putInt("Wave", state.getInt("Wave") + 1);
        if (waves.isEmpty()) finish(level, room, run, state, winner);
        else {
            state.putLong("Next", level.getGameTime() + 45);
            if (room.airside()) FlightSignals.reinforce(level,room.center(),
                    waves.getCompound(0).contains("Leader"));
        }
    }

    private static void finish(ServerLevel level, MegaRoom room, MegaRun run, CompoundTag state, ServerPlayer winner) {
        state.remove("Queue");
        state.remove("Live");
        state.putBoolean("Done", true);
        run.dirty();
        BlockPos center = room.center();
        level.sendParticles(ParticleTypes.END_ROD, center.getX() + .5, center.getY() + 1.5,
                center.getZ() + .5, 20, .9, .4, .9, .04);
        if (room.airside()) Airfield.victory(level, room, run, winner);
        else MegaEvents.victory(level, room, run, winner);
    }
}
