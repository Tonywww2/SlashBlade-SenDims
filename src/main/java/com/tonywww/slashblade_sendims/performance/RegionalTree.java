package com.tonywww.slashblade_sendims.performance;

import net.minecraft.world.level.biome.Climate;

public interface RegionalTree<T> {
    T sendims$findRegion(Climate.TargetPoint point, Climate.DistanceMetric<T> metric);
}
