package com.tonywww.slashblade_sendims.mixin.utf;

import com.pandaismyname1.ultraterraforged.world.worldgen.GeneratorContext;
import com.pandaismyname1.ultraterraforged.world.worldgen.heightmap.Heightmap;
import com.pandaismyname1.ultraterraforged.world.worldgen.tile.Tile;
import com.tonywww.slashblade_sendims.worldgen.UtfMountainStreams;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.pandaismyname1.ultraterraforged.world.worldgen.tile.filter.WorldFilters", remap = false)
abstract class MountainStreamsMixin implements UtfMountainStreams.Source {
    @Unique private UtfMountainStreams sendims$streams;

    @Inject(method = "<init>", at = @At("RETURN"), require = 1)
    private void sendims$createStreams(GeneratorContext context, Heightmap heightmap, CallbackInfo ci) {
        sendims$streams = new UtfMountainStreams(context);
    }

    @Override
    public UtfMountainStreams sendims$planner() {
        return sendims$streams;
    }

    // Erosion has finished. UTF still needs to shape water rims, classify slopes and recalculate heights.
    @Inject(method = "applyRequiredFilters", at = @At("HEAD"), require = 1)
    private void sendims$cutStreams(Tile tile, int x, int z, CallbackInfo ci) {
        sendims$streams.carve(tile);
    }
}
