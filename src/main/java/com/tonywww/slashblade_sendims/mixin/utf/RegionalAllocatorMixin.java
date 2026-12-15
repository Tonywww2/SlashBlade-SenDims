package com.tonywww.slashblade_sendims.mixin.utf;

import com.tonywww.slashblade_sendims.performance.RegionalIndex;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Pseudo
@Mixin(targets = "org.confluence.mod.common.worldgen.biome.injector.BiomeRegionAllocator", remap = false)
abstract class RegionalAllocatorMixin implements RegionalIndex {
    @Shadow public abstract int index(int x, int z);

    // Scope by allocator and worker. Only primitive values survive between sections.
    @Unique private final ThreadLocal<Columns> sendims$columns = ThreadLocal.withInitial(Columns::new);

    @Override
    public int sendims$column(int x, int z) {
        Columns columns = sendims$columns.get();
        int i = (x & 3) | ((z & 3) << 2);
        long key = ((long) x << 32) | (z & 0xffffffffL);
        if ((columns.valid & (1 << i)) == 0 || columns.keys[i] != key) {
            columns.values[i] = index(x, z);
            columns.keys[i] = key;
            columns.valid |= 1 << i;
        }
        return columns.values[i];
    }
}
