package com.tonywww.slashblade_sendims.mixin.deepfeatures;

import com.mojang.serialization.Codec;
import com.tonywww.slashblade_sendims.worldgen.DeepRealmPillarBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.GeodeFeature;
import net.minecraft.world.level.levelgen.feature.configurations.GeodeConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.SimpleStateProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The five deep_realm_1/depths placements use a geode as a tag-filtered 16³ fill. */
@Mixin(GeodeFeature.class)
public abstract class DeepRealmGeodeMixin extends Feature<GeodeConfiguration> {
    protected DeepRealmGeodeMixin(Codec<GeodeConfiguration> codec) {
        super(codec);
    }

    // Run after Cataclysm's cancellable NoGeodeInStructuresMixin at HEAD, before
    // vanilla samples the point count. If the call site changes, leave vanilla in charge.
    @Inject(method = "place", at = @At(value = "INVOKE", ordinal = 0, remap = false,
            target = "Lcom/google/common/collect/Lists;newLinkedList()Ljava/util/LinkedList;"),
            cancellable = true, require = 0)
    private void sdbf$fillDepths(FeaturePlaceContext<GeodeConfiguration> context,
                                 CallbackInfoReturnable<Boolean> result) {
        var config = context.config();
        if (config.noiseMultiplier != 0 || config.minGenOffset != 0 || config.maxGenOffset != 15
                || !(context.level() instanceof WorldGenRegion region)
                || !DeepRealmPillarBlocks.DEEP_REALM_1.equals(region.getLevel().dimension())) return;

        var blocks = config.geodeBlockSettings;
        var tag = blocks.cannotReplace.location();
        if (!tag.getNamespace().equals("sdbf") || !tag.getPath().equals("deep_realm_1/all_but_lava")
                || !(config.distributionPoints instanceof ConstantInt points) || points.getValue() != 5
                || !(config.outerWallDistance instanceof ConstantInt wall) || wall.getValue() != 1
                || !(config.pointOffset instanceof ConstantInt offset) || offset.getValue() != 0
                || config.invalidBlocksThreshold < 5 || config.geodeCrackSettings.generateCrackChance != 0
                || config.geodeLayerSettings.filling != 25 || config.geodeLayerSettings.outerLayer != 25
                || blocks.fillingProvider.getClass() != SimpleStateProvider.class) return;

        // All points coincide at (1,1,1). Even at (15,15,15), 5/sqrt(588) > 1/sqrt(25)
        // and > 1/sqrt(25+5). Every cell takes the filling branch, including the centre.
        var random = context.random();
        BlockPos origin = context.origin();
        var filling = blocks.fillingProvider.getState(random, origin);
        if (!filling.is(Blocks.AIR)) return;

        // ConstantInt and SimpleStateProvider consume no draws. NormalNoise has its own
        // seed. Vanilla still samples crack size and the crack roll even at probability 0.
        random.nextDouble();
        random.nextFloat();
        var replaceable = Feature.isReplaceable(blocks.cannotReplace);
        var cursor = new BlockPos.MutableBlockPos();
        // BlockPos.betweenClosed order. Keep the live tag test and normal worldgen writes.
        for (int z = 0; z < 16; z++) {
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) {
                    safeSetBlock(region, cursor.setWithOffset(origin, x, y, z), filling, replaceable);
                }
            }
        }
        result.setReturnValue(true);
    }
}
