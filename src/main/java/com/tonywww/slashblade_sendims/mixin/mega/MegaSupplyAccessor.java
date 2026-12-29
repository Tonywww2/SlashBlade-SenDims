package com.tonywww.slashblade_sendims.mixin.mega;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Inspect the unopened supply marker without unpacking the barrel or blocking other interactions. */
@Mixin(RandomizableContainerBlockEntity.class)
public interface MegaSupplyAccessor {
    @Accessor("lootTable")
    ResourceLocation sendims$lootTable();
}
