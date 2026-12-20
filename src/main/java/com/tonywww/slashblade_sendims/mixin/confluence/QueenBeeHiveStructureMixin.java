package com.tonywww.slashblade_sendims.mixin.confluence;

import com.tonywww.slashblade_sendims.worldgen.relics.RelicStructure;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(targets = "org.confluence.mod.common.worldgen.structure.QueenBeeHiveStructure", remap = false)
public abstract class QueenBeeHiveStructureMixin {
    // Change the first BlockPos before Confluence builds the shell, pillars, honey and larva.
    // The original -40..30 roll becomes 184..254 in Deep One. Even the lower
    // pillars (twice the 15-block maximum radius) fit in the 151..300 cave layer.
    @ModifyVariable(method = "lambda$findGenerationPoint$0", at = @At(value = "STORE", ordinal = 0),
            ordinal = 0, require = 1, allow = 1)
    private static BlockPos sendims$positionDeepHive(BlockPos center, Structure.GenerationContext context,
                                                    ChunkPos chunk, StructurePiecesBuilder pieces) {
        return RelicStructure.isDeepOne(context) ? center.above(224) : center;
    }
}
