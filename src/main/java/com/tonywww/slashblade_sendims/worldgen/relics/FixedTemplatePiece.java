package com.tonywww.slashblade_sendims.worldgen.relics;

import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/** Pre-positioned templates with DATA markers only. Jigsaw pieces use their own placement. */
public abstract class FixedTemplatePiece extends TemplateStructurePiece {
    protected FixedTemplatePiece(StructurePieceType type, StructureTemplateManager manager,
                                 ResourceLocation id, StructurePlaceSettings settings, BlockPos origin) {
        super(type, 0, manager, id, id.toString(), settings, origin);
    }

    protected FixedTemplatePiece(StructurePieceType type, CompoundTag tag, StructureTemplateManager manager,
                                 Function<ResourceLocation, StructurePlaceSettings> settings) {
        super(type, tag, manager, settings);
    }

    @Override
    public final void postProcess(WorldGenLevel level, StructureManager manager, ChunkGenerator generator,
                                  RandomSource random, BoundingBox clip, ChunkPos chunk, BlockPos pivot) {
        // Parallel decoration can enter the same piece for several chunks. Never let one
        // invocation change another's clip or reset a bounding box extended for the piles.
        var local = placeSettings.copy().setBoundingBox(clip);
        if (!template.placeInWorld(level, templatePosition, pivot, local, random, 2)) return;
        for (var marker : template.filterBlocks(templatePosition, local, Blocks.STRUCTURE_BLOCK)) {
            var tag = marker.nbt();
            if (tag != null && "DATA".equals(tag.getString("mode")))
                handleDataMarker(tag.getString("metadata"), marker.pos(), level, random, clip);
        }
    }
}
