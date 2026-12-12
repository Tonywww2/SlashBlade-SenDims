package com.tonywww.slashblade_sendims.mixin.minecraft;

import com.tonywww.slashblade_sendims.compat.confluence.DeepRealmDungeonWalls;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 深境一层地牢放置前先填包裹岩体，见 DeepRealmDungeonWalls。 */
@Mixin(StructureStart.class)
public abstract class StructureStartDungeonWallsMixin {
    @Inject(method = "placeInChunk", at = @At("HEAD"))
    private void sendims$fillDungeonWalls(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator,
                                          RandomSource random, BoundingBox chunkBox, ChunkPos chunkPos, CallbackInfo ci) {
        StructureStart self = (StructureStart) (Object) this;
        if (DeepRealmDungeonWalls.isDungeon(level.registryAccess(), self)) {
            DeepRealmDungeonWalls.fill(level, self, chunkBox);
        }
    }
}
