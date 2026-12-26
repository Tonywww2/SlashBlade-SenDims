package com.tonywww.slashblade_sendims.mixin.deepfeatures;

import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.level.levelgen.placement.EnvironmentScanPlacement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(EnvironmentScanPlacement.class)
public interface EnvironmentScanPlacementAccessor {
    @Accessor("directionOfSearch")
    Direction sdbf$scanDirection();

    @Accessor("targetCondition")
    BlockPredicate sdbf$scanTarget();

    @Accessor("allowedSearchCondition")
    BlockPredicate sdbf$scanAllowed();

    @Accessor("maxSteps")
    int sdbf$scanLimit();
}
