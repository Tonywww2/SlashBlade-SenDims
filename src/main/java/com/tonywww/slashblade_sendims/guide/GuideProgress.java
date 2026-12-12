package com.tonywww.slashblade_sendims.guide;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

/**
 * 玩家的教程进度，存在 PlayerPersisted 里（死亡、换维度都保留）：
 * sdbf_guides → { "&lt;教程 id&gt;": { s: 状态, step: 第几步 } }。
 */
public final class GuideProgress {
    private GuideProgress() {
    }

    private static final String KEY = "sdbf_guides";
    public static final int NONE = 0, RUNNING = GuideNetwork.RUNNING, DONE = GuideNetwork.DONE, SKIPPED = GuideNetwork.SKIPPED;

    private static CompoundTag root(Player player, boolean create) {
        CompoundTag data = player.getPersistentData();
        CompoundTag persisted = data.getCompound(Player.PERSISTED_NBT_TAG);
        if (!data.contains(Player.PERSISTED_NBT_TAG) && create) data.put(Player.PERSISTED_NBT_TAG, persisted);
        CompoundTag guides = persisted.getCompound(KEY);
        if (!persisted.contains(KEY) && create) persisted.put(KEY, guides);
        return guides;
    }

    public static int status(Player player, ResourceLocation id) {
        return root(player, false).getCompound(id.toString()).getInt("s");
    }

    public static int step(Player player, ResourceLocation id) {
        return root(player, false).getCompound(id.toString()).getInt("step");
    }

    public static void set(Player player, ResourceLocation id, int status, int step) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("s", status);
        tag.putInt("step", step);
        root(player, true).put(id.toString(), tag);
    }

    public static void clear(Player player, ResourceLocation id) {
        root(player, true).remove(id.toString());
    }

    public static void clearAll(Player player) {
        CompoundTag data = player.getPersistentData();
        if (data.contains(Player.PERSISTED_NBT_TAG)) data.getCompound(Player.PERSISTED_NBT_TAG).remove(KEY);
    }

    /** 正在进行的教程（同一时间只有一个）；没有返回 null。 */
    public static ResourceLocation running(Player player) {
        CompoundTag guides = root(player, false);
        for (String key : guides.getAllKeys()) {
            if (guides.getCompound(key).getInt("s") == RUNNING) return ResourceLocation.tryParse(key);
        }
        return null;
    }

    public static boolean finished(Player player, ResourceLocation id) {
        int s = status(player, id);
        return s == DONE || s == SKIPPED;
    }
}
