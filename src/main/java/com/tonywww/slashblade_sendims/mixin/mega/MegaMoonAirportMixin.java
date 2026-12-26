package com.tonywww.slashblade_sendims.mixin.mega;

import com.tonywww.slashblade_sendims.worldgen.mega.airport.MoonAirport;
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

/**
 * Grade before any structure pieces run, after the surface, craters and carvers.
 * Vanilla processes individual starts within eight chunks only, so reserving the
 * field at candidate time is necessary even when its central hub has never loaded.
 */
@Mixin(ChunkGenerator.class)
public abstract class MegaMoonAirportMixin {
    @Inject(method="applyBiomeDecoration", at=@At("HEAD"))
    private void sdbf$airportTile(WorldGenLevel region,ChunkAccess chunk,StructureManager manager,CallbackInfo ci){
        MoonAirport.lay(region,chunk);
    }

    @Inject(method="tryGenerateStructure",at=@At("HEAD"),cancellable=true)
    private void sdbf$reserveFlightLine(StructureSet.StructureSelectionEntry entry,
            StructureManager manager,RegistryAccess registries,RandomState random,
            StructureTemplateManager templates,long seed,ChunkAccess chunk,ChunkPos at,
            SectionPos section,CallbackInfoReturnable<Boolean> result) {
        var accessor=((MegaStructureManagerAccessor)(Object)manager).sdbf$airportLevel();
        if(accessor instanceof WorldGenLevel view && MoonAirport.reject(view.getLevel(),entry,at))
            result.setReturnValue(false);
    }
}
