package com.tonywww.slashblade_sendims.mixin.confluence.seed;

import com.tonywww.slashblade_sendims.seed.BeeGroves;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChunkGenerator.class)
public abstract class BeeDecorationMixin {
    @Inject(method = "applyBiomeDecoration", at = @At("TAIL"))
    private void sendims$beeGroves(WorldGenLevel region, ChunkAccess chunk, StructureManager structures, CallbackInfo ci) {
        BeeGroves.decorate(region, chunk, structures);
    }
}
