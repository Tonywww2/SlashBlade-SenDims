package com.tonywww.slashblade_sendims.mixin.mega;

import com.tonywww.slashblade_sendims.worldgen.mega.ExpanseSites;
import com.tonywww.slashblade_sendims.worldgen.mega.MegaStructure;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureCheckResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A locate query walks the small structures' shared grid. Reject impossible plots
 * before vanilla asks the region IO worker for data. Accepted starts still use
 * vanilla's saved references and skipKnownStructures semantics. */
@Mixin(StructureManager.class)
public abstract class ExpanseLocateMixin {
    @Inject(method="checkStructurePresence", at=@At("HEAD"), cancellable=true)
    private void sendims$districtPlot(ChunkPos pos, Structure target, boolean skipKnown,
                                      CallbackInfoReturnable<StructureCheckResult> result) {
        if (!(target instanceof MegaStructure mega) || mega.site().equals("port")) return;
        var access = ((MegaStructureManagerAccessor)(Object)this).sdbf$airportLevel();
        if (access instanceof WorldGenLevel world && ExpanseSites.excluded(world.getLevel(), mega, pos))
            result.setReturnValue(StructureCheckResult.START_NOT_PRESENT);
    }
}
