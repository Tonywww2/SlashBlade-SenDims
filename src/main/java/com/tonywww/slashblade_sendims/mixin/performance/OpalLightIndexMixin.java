package com.tonywww.slashblade_sendims.mixin.performance;

import com.tonywww.slashblade_sendims.client.performance.ChunkLightIndex;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LightChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.function.BiConsumer;

@Pseudo
@Mixin(targets = "org.mesdag.opallight.light.engine.LightPropagator", remap = false)
abstract class OpalLightIndexMixin {
    // Leave all of OpalLight's chunk, emitter, cycling-source and unload bookkeeping intact.
    @Redirect(method = "indexChunk", at = @At(value = "INVOKE", remap = true,
            target = "Lnet/minecraft/world/level/chunk/LightChunk;findBlockLightSources(Ljava/util/function/BiConsumer;)V"))
    private void sdbf$scan(LightChunk chunk, BiConsumer<BlockPos, BlockState> visitor) {
        if (chunk.getClass() == LevelChunk.class && ((LevelChunk) chunk).getLevel().isClientSide) {
            ChunkLightIndex.visit((LevelChunk) chunk, visitor);
        } else {
            chunk.findBlockLightSources(visitor);
        }
    }
}
