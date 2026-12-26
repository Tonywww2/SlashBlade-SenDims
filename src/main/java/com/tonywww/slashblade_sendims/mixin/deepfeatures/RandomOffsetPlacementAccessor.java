package com.tonywww.slashblade_sendims.mixin.deepfeatures;

import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.levelgen.placement.RandomOffsetPlacement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RandomOffsetPlacement.class)
public interface RandomOffsetPlacementAccessor {
    @Accessor("xzSpread")
    IntProvider sdbf$horizontalSpread();

    @Accessor("ySpread")
    IntProvider sdbf$verticalSpread();
}
