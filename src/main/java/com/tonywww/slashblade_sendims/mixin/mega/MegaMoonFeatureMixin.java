package com.tonywww.slashblade_sendims.mixin.mega;

import com.tonywww.slashblade_sendims.worldgen.mega.airport.MoonAirport;
import net.minecraft.core.BlockPos;
import net.minecraft.data.worldgen.features.CaveFeatures;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The lunar meteor replaces even finished pavement. Dripstone searches the newly
 * built rail tubes as if they were caves. Filter their sources before placement:
 * either may write into the next tile and undo a final pass in the current one.
 */
@Mixin(PlacedFeature.class)
public abstract class MegaMoonFeatureMixin {
    @Unique private static final ResourceLocation SDBF_LUNAR_METEOR =
            ResourceLocation.fromNamespaceAndPath("sdbf", "moon/meteorite");

    @Inject(method="placeWithBiomeCheck", at=@At("HEAD"), cancellable=true)
    private void sdbf$keepAirfieldClear(WorldGenLevel world, ChunkGenerator generator,
            RandomSource random, BlockPos origin, CallbackInfoReturnable<Boolean> result) {
        if (!(world instanceof MoonAirport.WorkArea area) || !area.sdbf$isAirport()) return;
        var feature = ((PlacedFeature)(Object)this).feature();
        if (feature.is(SDBF_LUNAR_METEOR) || feature.is(CaveFeatures.DRIPSTONE_CLUSTER)
                || feature.is(CaveFeatures.LARGE_DRIPSTONE) || feature.is(CaveFeatures.POINTED_DRIPSTONE)) {
            result.setReturnValue(false);
        }
    }
}
