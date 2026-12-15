package com.tonywww.slashblade_sendims.mixin.utf;

import com.tonywww.slashblade_sendims.performance.RegionalIndex;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "org.confluence.mod.common.worldgen.biome.injector.BiomeRegionTable", remap = false)
abstract class RegionalTableMixin {
    @Redirect(method = "resolve", at = @At(value = "INVOKE",
            target = "Lorg/confluence/mod/common/worldgen/biome/injector/BiomeRegionAllocator;index(II)I"), require = 1)
    private int sendims$reuseColumn(@Coerce Object allocator, int x, int z) {
        return ((RegionalIndex) allocator).sendims$column(x, z);
    }
}
