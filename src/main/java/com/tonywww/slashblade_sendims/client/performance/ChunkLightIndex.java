package com.tonywww.slashblade_sendims.client.performance;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.function.BiConsumer;
import java.util.function.Predicate;

/** Forge 1.20.1 findBlockLightSources specialized for OpalLight on client chunk load. */
public final class ChunkLightIndex {
    private ChunkLightIndex() {}

    public static void visit(LevelChunk chunk, BiConsumer<BlockPos, BlockState> visitor) {
        var air = Blocks.AIR.defaultBlockState();
        if (air.getLightEmission(chunk, BlockPos.ZERO) != 0) {
            chunk.findBlockLightSources(visitor);
            return;
        }
        // As in Forge, reject a palette only after checking emission at ZERO. Do not
        // assume isAir(), hasOnlyAir() or a zero static light value rules out modded LEDs.
        Predicate<BlockState> candidate = s -> s != air && s.getLightEmission(chunk, BlockPos.ZERO) != 0;
        var cursor = new BlockPos.MutableBlockPos();
        var sections = chunk.getSections();
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
        for (int i = 0; i < sections.length; i++) {
            var section = sections[i];
            if (!section.maybeHas(candidate)) continue;
            int y0 = chunk.getSectionYFromSectionIndex(i) << 4;
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        var state = section.getBlockState(x, y, z);
                        if (state == air) continue;
                        cursor.set(x0 + x, y0 + y, z0 + z);
                        if (state.getLightEmission(chunk, cursor.immutable()) != 0) {
                            visitor.accept(cursor, state);
                        }
                    }
                }
            }
        }
    }
}
