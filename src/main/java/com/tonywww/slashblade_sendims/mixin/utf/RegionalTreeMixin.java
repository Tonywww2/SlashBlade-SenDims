package com.tonywww.slashblade_sendims.mixin.utf;

import com.tonywww.slashblade_sendims.performance.RegionalTree;
import net.minecraft.world.level.biome.Climate;
import org.embeddedt.modernfix.duck.IFlatClimateTree;
import org.embeddedt.modernfix.world.gen.FlatClimateTree;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Climate.RTree.class)
abstract class RegionalTreeMixin<T> implements RegionalTree<T> {
    @Shadow @Final private Climate.RTree.Node<T> root;
    @Shadow @Final private ThreadLocal<Climate.RTree.Leaf<T>> lastResult;
    @Unique private volatile boolean sendims$indexed;
    @Unique private FlatClimateTree<T> sendims$index;

    @Unique
    private synchronized void sendims$buildIndex() {
        if (sendims$indexed) return;
        // ModernFix's GA configuration ships the search engine but does not build its
        // index. Only index trees actually used by TerraBlender, once per tree.
        sendims$index = FlatClimateTree.build(root, n -> n.parameterSpace, s -> s.children, (leaf, i) -> {});
        sendims$indexed = true;
    }

    @Override
    @SuppressWarnings("unchecked")
    public T sendims$findRegion(Climate.TargetPoint point, Climate.DistanceMetric<T> metric) {
        if ((Object) this instanceof IFlatClimateTree<?> ready && ready.mfix$hasFlatTree()) {
            return (T) ready.mfix$findValueFlat(point);
        }
        if (!sendims$indexed) sendims$buildIndex();
        if (sendims$index == null) return ((Climate.RTree<T>) (Object) this).search(point, metric);
        Climate.RTree.Leaf<T> previous = lastResult.get();
        // -1 makes ModernFix look up the previous leaf by identity. Retain the
        // original per-thread tie breaker, including after a deferred lookup.
        Climate.RTree.Leaf<T> found = sendims$index.search(point, previous, -1);
        if (found != previous) lastResult.set(found);
        return found.value;
    }
}
