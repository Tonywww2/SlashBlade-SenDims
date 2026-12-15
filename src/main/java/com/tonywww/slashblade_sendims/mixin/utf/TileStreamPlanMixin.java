package com.tonywww.slashblade_sendims.mixin.utf;

import com.tonywww.slashblade_sendims.worldgen.UtfMountainStreams;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;

import java.util.concurrent.CompletableFuture;

@Pseudo
@Mixin(targets = "com.pandaismyname1.ultraterraforged.world.worldgen.tile.Tile", remap = false)
abstract class TileStreamPlanMixin implements UtfMountainStreams.Pending {
    @Unique private CompletableFuture<UtfMountainStreams.Bed> sendims$streamPlan;

    @Override
    public CompletableFuture<UtfMountainStreams.Bed> sendims$plan() {
        return sendims$streamPlan;
    }

    @Override
    public void sendims$plan(CompletableFuture<UtfMountainStreams.Bed> plan) {
        sendims$streamPlan = plan;
    }
}
