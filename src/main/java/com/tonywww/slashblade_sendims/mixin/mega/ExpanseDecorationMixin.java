package com.tonywww.slashblade_sendims.mixin.mega;

import com.tonywww.slashblade_sendims.worldgen.WorldTreeSeaChunkGenerator;
import com.tonywww.slashblade_sendims.worldgen.mega.ExpanseSites;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChunkGenerator.class)
public abstract class ExpanseDecorationMixin {
    @Inject(method = "applyBiomeDecoration", at = @At("TAIL"))
    private void sendims$buildDistrict(WorldGenLevel world, ChunkAccess chunk, StructureManager structures, CallbackInfo ci) {
        // WorldTreeSea appends its own ecology pass after super and calls us there instead.
        if (!((Object)this instanceof WorldTreeSeaChunkGenerator)) ExpanseSites.place(world, chunk);
    }

    @Inject(method = "tryGenerateStructure", at = @At("HEAD"), cancellable = true)
    private void sendims$reserveDistrict(StructureSet.StructureSelectionEntry entry, StructureManager manager,
            RegistryAccess registries, RandomState random, StructureTemplateManager templates, long seed,
            ChunkAccess chunk, ChunkPos at, SectionPos section, CallbackInfoReturnable<Boolean> result) {
        var accessor = ((MegaStructureManagerAccessor)(Object)manager).sdbf$airportLevel();
        if (accessor instanceof WorldGenLevel view && ExpanseSites.reserved(view.getLevel(), entry, at))
            result.setReturnValue(false);
    }
}
