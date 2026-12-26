package com.tonywww.slashblade_sendims.worldgen.mega;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import java.util.*;

/**
 * Server-thread spatial index. Never follows a structure reference to the owning chunk.
 * The first clipped placement of a room publishes only that room, even if the start has
 * not reached FULL yet. A visited area remains protected after its owning chunk unloads.
 */
public final class MegaIndex extends SavedData {
    private final Long2ObjectOpenHashMap<List<MegaRoom>> byChunk = new Long2ObjectOpenHashMap<>();
    private final Long2ObjectOpenHashMap<Map<Integer,MegaRoom>> byInstance = new Long2ObjectOpenHashMap<>();

    private static MegaIndex get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(MegaIndex::read,MegaIndex::new,"sdbf_mega_index");
    }

    static void publish(ServerLevel level,MegaRoom room) {
        if ("scenery".equals(room.role())) return;
        if (level.getServer().isSameThread()) get(level).include(room);
        else level.getServer().execute(() -> get(level).include(room));
    }

    private void include(MegaRoom room) {
        var rooms = byInstance.computeIfAbsent(room.id(), k -> new HashMap<>());
        var old = rooms.putIfAbsent(room.slot(),room);
        if (old!=null) return;
        var b=room.box();
        for(int x=b.minX()>>4;x<=b.maxX()>>4;x++) {
            for(int z=b.minZ()>>4;z<=b.maxZ()>>4;z++) {
                byChunk.computeIfAbsent(ChunkPos.asLong(x,z), k -> new ArrayList<>()).add(room);
            }
        }
        setDirty();
    }

    public static List<MegaRoom> near(ServerLevel level,BlockPos pos) {
        return get(level).byChunk.getOrDefault(ChunkPos.asLong(pos.getX()>>4,pos.getZ()>>4),List.of());
    }

    public static MegaRoom at(ServerLevel level,BlockPos pos) {
        for (MegaRoom room:near(level,pos)) if (room.box().isInside(pos)) return room;
        return null;
    }

    public static List<MegaRoom> around(ServerLevel level,BlockPos pos) {
        var all=get(level).byChunk;
        if (all.isEmpty()) return List.of();
        ArrayList<MegaRoom> out=null;
        int x=pos.getX()>>4,z=pos.getZ()>>4;
        for(int i=x-1;i<=x+1;i++)for(int j=z-1;j<=z+1;j++){
            var group=all.get(ChunkPos.asLong(i,j));
            if (group==null) continue;
            if (out==null) out=new ArrayList<>(group.size());
            for (var r:group) if (!out.contains(r)) out.add(r);
        }
        return out==null?List.of():out;
    }

    static Collection<MegaRoom> in(ServerLevel level,long id) {
        var rooms=get(level).byInstance.get(id);
        return rooms==null?List.of():rooms.values();
    }

    private static MegaIndex read(CompoundTag tag) {
        MegaIndex index=new MegaIndex();
        for(Tag item:tag.getList("Rooms",Tag.TAG_COMPOUND)) index.include(MegaRoom.decode((CompoundTag)item));
        index.setDirty(false);
        return index;
    }

    @Override public CompoundTag save(CompoundTag tag) {
        ListTag records=new ListTag();
        for(var rooms:byInstance.values()) for(var room:rooms.values()) records.add(room.encode());
        tag.put("Rooms",records);
        return tag;
    }
}
