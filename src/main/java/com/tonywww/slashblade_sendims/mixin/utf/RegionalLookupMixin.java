package com.tonywww.slashblade_sendims.mixin.utf;

import com.tonywww.slashblade_sendims.performance.RegionalTree;
import net.minecraft.world.level.biome.Climate;
import org.spongepowered.asm.mixin.Dynamic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = Climate.ParameterList.class, priority = 1200)
abstract class RegionalLookupMixin<T> {
    // Keep UTF's selection of the tree and TerraBlender's deferred-biome fallback.
    // Only these two calls use the standard Node::distance metric.
    @Dynamic("Added by TerraBlender's MixinParameterList")
    @Redirect(method = "findValuePositional", remap = false, require = 2, allow = 2,
            at = @At(value = "INVOKE", remap = true,
                    target = "Lnet/minecraft/world/level/biome/Climate$RTree;search(Lnet/minecraft/world/level/biome/Climate$TargetPoint;Lnet/minecraft/world/level/biome/Climate$DistanceMetric;)Ljava/lang/Object;"))
    @SuppressWarnings("unchecked")
    private T sendims$lookup(Climate.RTree<T> tree, Climate.TargetPoint point, Climate.DistanceMetric<T> metric) {
        return ((RegionalTree<T>) (Object) tree).sendims$findRegion(point, metric);
    }
}
