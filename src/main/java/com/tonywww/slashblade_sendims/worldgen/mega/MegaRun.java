package com.tonywww.slashblade_sendims.worldgen.mega;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Per-site state, partitioned by dimension. It survives party changes, chunk eviction and server restarts. */
public final class MegaRun {
    private final Data store;
    private final CompoundTag data;
    // Transient room geometry and missing-guard grace periods. Neither holds a
    // level, chunk, entity or player, and neither belongs in the world save.
    it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap<MegaCombat.Watch> checks;
    Airfield.Course course;

    private MegaRun(Data store, CompoundTag data) {
        this.store = store;
        this.data = data;
    }

    public static MegaRun of(ServerLevel level, long id) {
        var store = Data.get(level);
        return store.runs.computeIfAbsent(id, key -> new MegaRun(store,new CompoundTag()));
    }

    static MegaRun find(ServerLevel level, long id) {
        return Data.get(level).runs.get(id);
    }

    public static boolean isClear(ServerLevel level, long id) {
        var run = Data.get(level).runs.get(id);
        return run != null && run.cleared();
    }

    public boolean has(String key) { return data.getBoolean(key); }
    public boolean cleared() { return has("cleared"); }
    public boolean shortcut() { return cleared() || has("shortcut"); }
    public void flag(String key) {
        if (!has(key)) { data.putBoolean(key,true); dirty(); }
    }
    public int number(String key) { return data.getInt(key); }
    public void set(String key,int value) { data.putInt(key,value);dirty(); }
    public CompoundTag data() { return data; }
    public void dirty() { store.setDirty(); }

    private static final class Data extends SavedData {
        final Long2ObjectOpenHashMap<MegaRun> runs = new Long2ObjectOpenHashMap<>();

        static Data get(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(Data::read,Data::new,"sdbf_mega_runs");
        }

        private static Data read(CompoundTag root) {
            Data store = new Data();
            for (Tag element:root.getList("Instances",Tag.TAG_COMPOUND)) {
                CompoundTag row = (CompoundTag)element;
                store.runs.put(row.getLong("Id"),new MegaRun(store,row.getCompound("State")));
            }
            return store;
        }

        @Override public CompoundTag save(CompoundTag root) {
            ListTag rows = new ListTag();
            runs.long2ObjectEntrySet().forEach(entry -> {
                if (entry.getValue().data.isEmpty()) return;
                CompoundTag row = new CompoundTag();
                row.putLong("Id",entry.getLongKey());
                row.put("State",entry.getValue().data.copy());
                rows.add(row);
            });
            root.put("Instances",rows);
            return root;
        }
    }
}
