package com.tonywww.slashblade_sendims.mixin.minecraft;

import com.tonywww.slashblade_sendims.worldgen.relics.RelicStructure;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Predicate;

@Mixin(Structure.class)
abstract class StructureHeightMixin {
    // Check the finished layout before the start is indexed. Rejection here lets the
    // vanilla weighted set try another member, including Tetra's regular ruin.
    @Inject(method = "generate", at = @At("RETURN"), cancellable = true, require = 1)
    private void sendims$checkLayout(RegistryAccess registries, ChunkGenerator generator, BiomeSource source,
            RandomState noise, StructureTemplateManager templates, long seed, ChunkPos chunk, int references,
            LevelHeightAccessor level, Predicate<Holder<Biome>> biomes, CallbackInfoReturnable<StructureStart> cir) {
        StructureStart start = cir.getReturnValue();
        if (!start.isValid()) return;
        ResourceLocation id = registries.registryOrThrow(Registries.STRUCTURE).getKey(start.getStructure());
        if (id == null) return;

        int clearance;
        switch (id.getNamespace()) {
            case "confluence" -> {
                switch (id.getPath()) {
                    case "spider_nest", "marble_cave", "granite_cave", "queen_bee_hive" -> clearance = 5;
                    default -> { return; }
                }
            }
            case "tetra" -> {
                if (!id.getPath().equals("extractor_ruin")) return;
                clearance = 1;
            }
            case "minecraft" -> {
                if (!id.getPath().startsWith("ruined_portal") || !RelicStructure.isDeepOne(generator)) return;
                clearance = 1;
            }
            default -> { return; }
        }

        // StructureStart's outer box includes the terrain adaptation margin.
        // Only actual pieces determine whether blocks would be clipped.
        int min = level.getMinBuildHeight() + clearance;
        int max = level.getMaxBuildHeight() - 1;
        for (var piece : start.getPieces()) {
            var bounds = piece.getBoundingBox();
            if (bounds.minY() < min || bounds.maxY() >= max) {
                cir.setReturnValue(StructureStart.INVALID_START);
                return;
            }
        }
    }
}
