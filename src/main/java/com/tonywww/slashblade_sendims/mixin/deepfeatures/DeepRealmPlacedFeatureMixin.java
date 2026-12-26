package com.tonywww.slashblade_sendims.mixin.deepfeatures;

import com.tonywww.slashblade_sendims.worldgen.DeepRealmPillarBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.placement.CountPlacement;
import net.minecraft.world.level.levelgen.placement.EnvironmentScanPlacement;
import net.minecraft.world.level.levelgen.placement.HeightRangePlacement;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementFilter;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.RandomOffsetPlacement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/** Avoid a stream per candidate per modifier in the dense Deep I decoration passes. */
@Mixin(PlacedFeature.class)
public abstract class DeepRealmPlacedFeatureMixin {
    @Inject(method = "placeWithContext", at = @At("HEAD"), cancellable = true)
    private void sdbf$placeDeepFeatures(PlacementContext context, RandomSource random, BlockPos origin,
                                       CallbackInfoReturnable<Boolean> result) {
        if (!(context.getLevel() instanceof WorldGenRegion region)
                || !DeepRealmPillarBlocks.DEEP_REALM_1.equals(region.getLevel().dimension())) return;
        var self = (PlacedFeature) (Object) this;
        var steps = self.placement();
        // Validate before sampling anything. Only count can fan out, at most twice in
        // deep_realm_1 (e.g. 10 × 237 for bladed grass). PlacementFilter.getPositions is final.
        int counts = 0;
        for (int i = 0; i < steps.size(); i++) {
            PlacementModifier step = steps.get(i);
            Class<?> type = step.getClass();
            if (type == CountPlacement.class) {
                if (++counts > 2) return;
            } else if (!(step instanceof PlacementFilter) && type != InSquarePlacement.class
                    && type != HeightRangePlacement.class && type != EnvironmentScanPlacement.class
                    && type != RandomOffsetPlacement.class) return;
        }
        result.setReturnValue(sdbf$placeFrom(steps, 0, self.feature().value(), context, random, origin));
    }

    @Unique
    private static boolean sdbf$placeFrom(List<PlacementModifier> steps, int start, ConfiguredFeature<?, ?> feature,
                                          PlacementContext context, RandomSource random, BlockPos pos) {
        for (int i = start; i < steps.size(); i++) {
            PlacementModifier step = steps.get(i);
            if (step instanceof CountPlacement) {
                int count = ((CountPlacementInvoker) step).sdbf$placementCount(random, pos);
                boolean placed = false;
                // Match sequential flatMap: finish each subtree before the next draw.
                // The feature may change both the world and the shared random source.
                for (int n = 0; n < count; n++) {
                    placed |= sdbf$placeFrom(steps, i + 1, feature, context, random, pos);
                }
                return placed;
            } else if (step instanceof PlacementFilter) {
                if (!((PlacementFilterInvoker) step).sdbf$testPlacement(context, random, pos)) return false;
            } else if (step instanceof InSquarePlacement) {
                int x = random.nextInt(16) + pos.getX();
                int z = random.nextInt(16) + pos.getZ();
                // HeightProvider sees only the RNG and context. Avoid an intermediate
                // position when the next step unconditionally replaces Y.
                int y = pos.getY();
                if (i + 1 < steps.size() && steps.get(i + 1) instanceof HeightRangePlacementAccessor range) {
                    y = range.sdbf$placementHeight().sample(random, context);
                    i++;
                }
                pos = new BlockPos(x, y, z);
            } else if (step instanceof HeightRangePlacement) {
                pos = pos.atY(((HeightRangePlacementAccessor) step).sdbf$placementHeight().sample(random, context));
            } else if (step instanceof EnvironmentScanPlacement) {
                pos = sdbf$scan((EnvironmentScanPlacementAccessor) step, context.getLevel(), pos);
                if (pos == null) return false;
            } else {
                var offset = (RandomOffsetPlacementAccessor) step;
                int x = pos.getX() + offset.sdbf$horizontalSpread().sample(random);
                int y = pos.getY() + offset.sdbf$verticalSpread().sample(random);
                int z = pos.getZ() + offset.sdbf$horizontalSpread().sample(random);
                pos = new BlockPos(x, y, z);
            }
        }
        return feature.place(context.getLevel(), context.generator(), random, pos);
    }

    @Unique
    private static boolean sdbf$testAtCursor(BlockPredicate predicate, WorldGenLevel level, BlockPos cursor) {
        // MutableBlockPos.offset(ZERO) copies to an immutable position. The vanilla
        // state predicate only passes that position to a synchronous block lookup.
        if (predicate instanceof StateTestingPredicateAccessor state && state.sdbf$offset() == Vec3i.ZERO) {
            return state.sdbf$testState(level.getBlockState(cursor));
        }
        return predicate.test(level, cursor);
    }

    @Unique
    private static BlockPos sdbf$scan(EnvironmentScanPlacementAccessor scan, WorldGenLevel level, BlockPos pos) {
        var cursor = pos.mutable();
        var allowed = scan.sdbf$scanAllowed();
        if (!sdbf$testAtCursor(allowed, level, cursor)) return null;
        var target = scan.sdbf$scanTarget();
        for (int i = 0; i < scan.sdbf$scanLimit(); i++) {
            if (sdbf$testAtCursor(target, level, cursor)) return cursor;
            cursor.move(scan.sdbf$scanDirection());
            if (level.isOutsideBuildHeight(cursor.getY())) return null;
            if (!sdbf$testAtCursor(allowed, level, cursor)) break;
        }
        // Vanilla tests the terminal cell even when the allowed predicate stopped the scan.
        return sdbf$testAtCursor(target, level, cursor) ? cursor : null;
    }
}
