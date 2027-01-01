package com.tonywww.slashblade_sendims.client.flywheel.easyvillagers;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

/**
 * Everything that decides how a stored villager looks, read from the villager item without building the entity.
 * {@code equipped} villagers show an item on their head or in their arms, which only the original renderer draws.
 */
record VillagerLook(VillagerData data, boolean baby, boolean upsideDown, boolean equipped) {
    @Nullable
    static VillagerLook read(ItemStack stack) {
        if (stack.isEmpty()) return null;
        var name = stack.hasCustomHoverName() ? stack.getHoverName().getString() : "";
        boolean upsideDown = name.equals("Dinnerbone") || name.equals("Grumm");
        var data = new VillagerData(VillagerType.PLAINS, VillagerProfession.NONE, 1);
        var tag = stack.getTagElement("villager");
        if (tag == null) return new VillagerLook(data, false, upsideDown, false);
        if (tag.contains("VillagerData", Tag.TAG_COMPOUND)) {
            data = VillagerData.CODEC.parse(NbtOps.INSTANCE, tag.get("VillagerData")).result().orElse(data);
        }
        boolean equipped = holds(tag, "HandItems", EquipmentSlot.MAINHAND) || holds(tag, "ArmorItems", EquipmentSlot.HEAD);
        return new VillagerLook(data, tag.getInt("Age") < 0, upsideDown, equipped);
    }

    private static boolean holds(CompoundTag tag, String list, EquipmentSlot slot) {
        return !tag.getList(list, Tag.TAG_COMPOUND).getCompound(slot.getIndex()).isEmpty();
    }

    /** Until the server answers, the client may already have given its own copy of the villager a new profession. */
    VillagerLook with(@Nullable Villager entity) {
        if (entity == null) return this;
        var live = entity.getVillagerData();
        boolean young = entity.isBaby();
        return live == data && young == baby ? this : new VillagerLook(live, young, upsideDown, equipped);
    }

    // VillagerData has no equals.
    boolean sameModel(@Nullable VillagerLook other) {
        return other != null && baby == other.baby && upsideDown == other.upsideDown && equipped == other.equipped
                && data.getType() == other.data.getType() && data.getProfession() == other.data.getProfession()
                && data.getLevel() == other.data.getLevel();
    }
}
