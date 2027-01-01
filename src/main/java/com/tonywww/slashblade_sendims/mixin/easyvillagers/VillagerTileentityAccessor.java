package com.tonywww.slashblade_sendims.mixin.easyvillagers;

import de.maxhenkel.easyvillagers.blocks.tileentity.VillagerTileentity;
import de.maxhenkel.easyvillagers.entity.EasyVillagerEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The public getters create the entity or write it back into the item. Render workers must do neither. */
@Mixin(value = VillagerTileentity.class, remap = false)
public interface VillagerTileentityAccessor {
    @Accessor("villager") ItemStack sdbf$villager();
    @Accessor("villagerEntity") EasyVillagerEntity sdbf$villagerEntity();
}
