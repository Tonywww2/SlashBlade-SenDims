package com.tonywww.slashblade_sendims.mixin.minecraft;

import com.tonywww.slashblade_sendims.worldgen.relics.RelicStructure;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.HashSet;
import java.util.Set;

/** Select the pools once, before the placement and /locate indices are built.
 * Some deep biomes (notably lush caves) also occur in the overworld. */
@Mixin(ChunkGenerator.class)
abstract class DeepRealmStructureSetsMixin {
    @Unique private static final ResourceKey<StructureSet> sendims$sites = ResourceKey.create(
            Registries.STRUCTURE_SET, ResourceLocation.fromNamespaceAndPath("sdbf", "deep_realm_1/sites"));

    @ModifyVariable(method = "createState", at = @At("HEAD"), argsOnly = true, require = 1)
    private HolderLookup<StructureSet> sendims$selectDeepSites(HolderLookup<StructureSet> sets) {
        var pool = sets.get(sendims$sites);
        if (pool.isEmpty()) return sets;
        StructureSet sites = pool.get().value();
        if (!RelicStructure.isDeepOne((ChunkGenerator)(Object)this)) {
            return sets.filterElements(set -> set != sites);
        }

        // Keep other dimensions' own registrations, but never roll a member twice in deep one.
        // The progression dungeon keeps its concentric rings. The shared set reserves their space.
        Set<ResourceLocation> replaced = new HashSet<>();
        for (var entry : sites.structures()) replaced.add(entry.structure().unwrapKey().orElseThrow().location());
        replaced.add(ResourceLocation.parse("minecraft:jungle_pyramid"));
        // This overworld jigsaw starts at absolute Y=-10, below Deep One.
        replaced.add(ResourceLocation.parse("darkerdepths:catacombs"));
        replaced.add(ResourceLocation.parse("cavernous:overgrown_temple"));
        replaced.add(ResourceLocation.parse("confluence:jungle_shrine"));
        return sets.filterElements(set -> set == sites || set.structures().stream().noneMatch(entry ->
                entry.structure().unwrapKey().map(key -> replaced.contains(key.location())).orElse(false)));
    }
}
