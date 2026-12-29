package com.tonywww.slashblade_sendims.mixin.minecraft;

import com.tonywww.slashblade_sendims.compat.confluence.DeepRealmDungeon;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.HashSet;
import java.util.Set;

/** Filter before each generator builds both its placement and /locate indices.
 * Deep Four overrides createState without calling super and shares overworld biomes. */
@Mixin(ChunkMap.class)
abstract class DeepRealmStructureSetsMixin {
    @Shadow @Final ServerLevel level;

    @Unique private static final ResourceKey<StructureSet> sendims$sites = ResourceKey.create(
            Registries.STRUCTURE_SET, ResourceLocation.fromNamespaceAndPath("sdbf", "deep_realm_1/sites"));

    @ModifyArg(method = "<init>", index = 0, require = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/chunk/ChunkGenerator;createState(Lnet/minecraft/core/HolderLookup;"
                    + "Lnet/minecraft/world/level/levelgen/RandomState;J)Lnet/minecraft/world/level/chunk/ChunkGeneratorStructureState;"))
    private HolderLookup<StructureSet> sendims$selectDeepSites(HolderLookup<StructureSet> sets) {
        var dimension = level.dimension();
        boolean deepOne = dimension == DeepRealmDungeon.DIMENSION;
        // Keep these structures in both overworlds and the mixed terrain of Deep Four.
        boolean allowOverworldDungeons = dimension == Level.OVERWORLD
                || dimension.location().equals(ResourceLocation.parse("minecraft:the_overworld"))
                || dimension.location().equals(ResourceLocation.parse("deeprealm_4th:fourth_layer"));
        StructureSet sites = sets.get(sendims$sites).map(Holder::value).orElse(null);
        Set<ResourceLocation> excluded = new HashSet<>();
        if (!allowOverworldDungeons) {
            excluded.add(ResourceLocation.parse("minecraft:stronghold"));
            excluded.add(ResourceLocation.parse("confluence:dungeon"));
            excluded.add(ResourceLocation.parse("confluence:dungeon_altar"));
        }
        if (!deepOne) {
            excluded.add(DeepRealmDungeon.STRUCTURE.location());
        } else if (sites != null) {
            // Keep the progression dungeon's own rings and avoid rolling a sites member twice.
            for (var entry : sites.structures()) excluded.add(entry.structure().unwrapKey().orElseThrow().location());
            excluded.add(ResourceLocation.parse("minecraft:jungle_pyramid"));
            // This overworld jigsaw starts at absolute Y=-10, below Deep One.
            excluded.add(ResourceLocation.parse("darkerdepths:catacombs"));
            excluded.add(ResourceLocation.parse("cavernous:overgrown_temple"));
            excluded.add(ResourceLocation.parse("confluence:jungle_shrine"));
        }
        return sets.filterElements(set -> set == sites ? deepOne : set.structures().stream().noneMatch(entry ->
                entry.structure().unwrapKey().map(key -> excluded.contains(key.location())).orElse(false)));
    }
}
