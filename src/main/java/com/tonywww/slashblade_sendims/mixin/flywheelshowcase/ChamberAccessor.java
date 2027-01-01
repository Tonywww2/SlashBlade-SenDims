package com.tonywww.slashblade_sendims.mixin.flywheelshowcase;

import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

@Pseudo
@Mixin(targets = "me.desht.pneumaticcraft.common.block.entity.PressureChamberValveBlockEntity", remap = false)
public interface ChamberAccessor {
    @Accessor("multiBlockX") int sdbf$x();
    @Accessor("multiBlockY") int sdbf$y();
    @Accessor("multiBlockZ") int sdbf$z();
    @Accessor("multiBlockSize") int sdbf$size();
    @Accessor("hasGlass") boolean sdbf$glass();
    @Accessor("renderedItems") List<ItemStack> sdbf$items();
}
