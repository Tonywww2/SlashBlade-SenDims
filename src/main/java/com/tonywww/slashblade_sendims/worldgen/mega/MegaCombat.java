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

import java.util.UUID;

/**
 * A combat point is a single-use spawner. The first valid contact places every guard at once and spends it for good.
 * The guards may then leave the room, and they stay when the players do. Only their UUIDs are kept here,
 * to settle the objective once the last of them is gone.
 */
public final class MegaCombat {
    static final String MARK = "sdbf.mega_guard";
    private static final String ROOMS = "Combat";

    private MegaCombat() {}

    static boolean participant(ServerPlayer player, MegaRoom room) {
        return player != null && !(player instanceof FakePlayer) && !player.isSpectator() && player.isAlive()
                && room.box().isInside(player.blockPosition()) && (room.airside() || MegaProtection.admitted(player, room));
    }

    private static boolean relevant(MegaRoom room) {
        return room.airside() || room.battle() || room.role().equals("fight") || room.role().equals("core") || room.role().equals("arena");
    }

    private static CompoundTag state(MegaRun run, int slot) {
        return run.data().getCompound(ROOMS).getCompound(Integer.toString(slot));
    }

    static boolean spent(MegaRun run, int slot) {
        CompoundTag state = state(run, slot);
        // Older saves queued unfinished waves and withdrew their guards. Those points are armed again.
        return !state.isEmpty() && !state.contains("Queue");
    }

    static boolean fighting(MegaRun run, int slot) {
        return spent(run, slot) && !state(run, slot).getCompound("Live").isEmpty();
    }

    static boolean done(MegaRun run, int slot) {
        return state(run, slot).getBoolean("Done");
    }

    public static void visit(ServerPlayer player, MegaRoom room, MegaRun run) {
        if (!relevant(room) || !participant(player, room)) return;
        if (spent(run, room.slot())) {
            settle(player.serverLevel(), room, run, player);
            return;
        }
        if (player.serverLevel().getDifficulty() == Difficulty.PEACEFUL
                || room.battle() && !ExpanseCombat.ready(player, room, run)) return;
        // A doorway or an observation balcony is not the arena floor.
        if (room.role().equals("arena")
                && (player.getY() > room.center().getY() + 8 || !room.center().closerThan(player.blockPosition(), 19))) return;
        spend(player, room, run);
    }

    public static boolean activate(ServerPlayer player, MegaRoom room, MegaRun run) {
        if (!relevant(room) || !participant(player, room) || done(run, room.slot())) return false;
        if (room.battle() && !spent(run, room.slot()) && !ExpanseCombat.ready(player, room, run)) return false;
        if (spent(run, room.slot())) muster(player, room, run);
        else if (player.serverLevel().getDifficulty() == Difficulty.PEACEFUL) {
            attach(run, room, new CompoundTag());
            settle(player.serverLevel(), room, run, player);
        } else spend(player, room, run);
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

    private static void attach(MegaRun run, MegaRoom room, CompoundTag live) {
        CompoundTag state = new CompoundTag(), rooms = run.data().getCompound(ROOMS);
        state.put("Live", live);
        state.putBoolean("Major", !room.role().equals("fight") && !room.airside() && !room.battle());
        rooms.put(Integer.toString(room.slot()), state);
        run.data().put(ROOMS, rooms);
        run.dirty();
    }

    private static void spend(ServerPlayer player, MegaRoom room, MegaRun run) {
        ServerLevel level = player.serverLevel();
        boolean party = level.players().stream().anyMatch(p -> p != player && participant(p, room));
        var squad = MegaCombatWaves.plan(level, room, run, party);
        CompoundTag live = new CompoundTag();
        // The join hook only admits guards that are already on the roster.
        attach(run, room, live);
        for (var guard : squad.entrySet()) {
            if (MegaBoss.spawn(player, room, run, live, guard.getKey(), guard.getValue()) || !live.isEmpty()) continue;
            // An empty optional boss registry must not permanently seal a district.
            if (room.battle() && MegaCombatWaves.APOTH.equals(guard.getValue()) &&
                    MegaBoss.spawn(player,room,run,live,"Leader","confluence:undead_miner")) continue;
            // The boss or Leader comes first. Without footing for it the point stays armed.
            run.data().getCompound(ROOMS).remove(Integer.toString(room.slot()));
            return;
        }
    }

    /** Light up the survivors. One that no longer exists around here is written off, so a lost guard cannot block a run. */
    private static void muster(ServerPlayer player, MegaRoom room, MegaRun run) {
        ServerLevel level = player.serverLevel();
        CompoundTag live = state(run, room.slot()).getCompound("Live");
        if (live.getAllKeys().removeIf(unit -> level.getEntity(live.getUUID(unit)) == null)) run.dirty();
        for (String unit : live.getAllKeys()) {
            if (level.getEntity(live.getUUID(unit)) instanceof Mob mob)
                mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200));
        }
        settle(level, room, run, player);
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
        MegaEvents.enroll(winner, run);
        MegaRoom room = home(level, guard);
        if (room != null) settle(level, room, run, winner);
    }

    /** Closes a spent point once nobody is left on its roster. Runs for a player only, never from a removal callback. */
    private static void settle(ServerLevel level, MegaRoom room, MegaRun run, ServerPlayer winner) {
        CompoundTag state = state(run, room.slot());
        if (state.getBoolean("Done") || !state.getCompound("Live").isEmpty()) return;
        if (room.battle() && ExpanseCombat.rally(level, room, run)) return;
        state.remove("Live");
        state.putBoolean("Done", true);
        run.dirty();
        BlockPos center = room.center();
        level.sendParticles(ParticleTypes.END_ROD, center.getX() + .5, center.getY() + 1.5,
                center.getZ() + .5, 20, .9, .4, .9, .04);
        if (room.battle()) ExpanseCombat.victory(level, room, run);
        else if (room.airside()) Airfield.victory(level, room, run, winner);
        else MegaEvents.victory(level, room, run, winner);
    }
}
