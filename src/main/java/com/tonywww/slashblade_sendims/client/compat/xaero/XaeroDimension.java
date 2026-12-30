package com.tonywww.slashblade_sendims.client.compat.xaero;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** 由 MapDimensionMixin 加到 Xaero 世界地图的维度对象上，别处不必再依赖 Xaero 的类就能读写档位。 */
public interface XaeroDimension {
    /** {@link XaeroCaveMode#OFF}、{@link XaeroCaveMode#LAYERED} 或 {@link XaeroCaveMode#BROWSE} */
    int sdbf$caveMode();

    void sdbf$setCaveMode(int mode);

    ResourceKey<Level> sdbf$id();

    /** true = 单人世界，地图直接从存档生成；false = 多人世界，地图是边走边写下来的。 */
    boolean sdbf$fromWorldSave();
}
