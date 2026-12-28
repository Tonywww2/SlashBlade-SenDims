package com.tonywww.slashblade_sendims.worldgen.mega;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;

import java.util.Map;

/**
 * Only the room a player actually entered has a deployment budget. The unspent part of the
 * original roll survives logout, chunk eviction and party changes. No timer scans a level.
 */
final class MegaDeployment {
    private static final String RESERVE = "Reserve";

    private MegaDeployment() {}

    static void draw(ServerPlayer player, MegaRoom room, MegaRun run, CompoundTag point) {
        ServerLevel level = player.serverLevel();
        boolean party = level.players().stream().anyMatch(p -> p != player && !p.isCreative() && MegaCombat.participant(p, room));
        Map<String,String> roster = MegaCombatWaves.plan(level, room, run, party);
        ListTag waiting = new ListTag();
        for (var guard : roster.entrySet()) {
            var unit = new CompoundTag();
            unit.putString("Unit", guard.getKey());
            unit.putString("Mob", guard.getValue());
            waiting.add(unit);
        }
        int max = !MegaCombatWaves.battle(room, run) ? 7 :
                room.finale() || room.role().equals("arena") || room.role().equals("vault") ? 12 : 10;
        if (party) max += 2;
        // A small jet bridge and a stair landing need room to turn.
        if (room.airside() && room.box().getXSpan() <= 19 || room.role().equals("stair")) max = Math.min(max, 7);
        point.putByte("Cap", (byte)max);
        point.put(RESERVE, waiting);
    }

    static boolean pending(CompoundTag point) {
        return point.contains(RESERVE, Tag.TAG_LIST);
    }

    static void feed(ServerPlayer player, MegaRoom room, MegaRun run, CompoundTag point) {
        if (!pending(point)) return;
        ServerLevel level = player.serverLevel();
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            finish(point);
            run.dirty();
            return;
        }
        CompoundTag live = point.getCompound("Live");
        int free = point.getByte("Cap") - live.size();
        long now = level.getGameTime();
        if (free <= 0 || now < point.getLong("Next") || !level.isPositionEntityTicking(room.center())) return;

        // The first contact is immediate. Later ranks deploy at most once per 5 ticks for
        // the entire party. A pending captain cannot be dropped because the room is crowded.
        ListTag waiting = point.getList(RESERVE, Tag.TAG_COMPOUND);
        int count = Math.min(waiting.size(), Math.min(free, point.contains("Next") ? 3 : 5));
        int attempts = 0;
        while (!waiting.isEmpty() && attempts++ < count) {
            CompoundTag next = waiting.getCompound(0);
            String key = next.getString("Unit"), type = next.getString("Mob");
            boolean placed = MegaBoss.spawn(player,room,run,live,key,type);
            if (!placed && MegaCombatWaves.APOTH.equals(type))
                placed = MegaBoss.spawn(player,room,run,live,key,"confluence:undead_miner");
            else if (!placed && !key.equals("Boss") && !type.equals("minecraft:vindicator"))
                placed = MegaBoss.spawn(player,room,run,live,key,"minecraft:vindicator");
            waiting.remove(0);
            if (!placed) {
                // Keep the exact unit (including a large boss) in reserve, but let
                // smaller units use free space. Bound expensive retries per visit.
                waiting.add(next);
                if (attempts > 1 || waiting.size() == 1) break;
            }
        }
        if (waiting.isEmpty()) finish(point);
        else point.putLong("Next", now + (live.size() == point.getByte("Cap") - free ? 20 : 5));
        run.dirty();
    }

    private static void finish(CompoundTag point) {
        point.remove(RESERVE);
        point.remove("Next");
        point.remove("Cap");
    }
}
