package com.tonywww.slashblade_sendims.mixin.minecraft;

import com.tonywww.slashblade_sendims.compat.confluence.DeepRealmDungeonWalls;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** 深境一层地牢的区块引用按向外扩过的外框建立，让包裹岩体（DeepRealmDungeonWalls）覆盖到的区块也会放置地牢。 */
@Mixin(ChunkGenerator.class)
public abstract class ChunkGeneratorDungeonReferencesMixin {
    @Redirect(method = "createReferences", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/structure/StructureStart;getBoundingBox()Lnet/minecraft/world/level/levelgen/structure/BoundingBox;"))
    private BoundingBox sendims$dungeonWallReferences(StructureStart start, WorldGenLevel level,
                                                      StructureManager structureManager, ChunkAccess chunk) {
        BoundingBox box = start.getBoundingBox();
        return DeepRealmDungeonWalls.isDungeon(level.registryAccess(), start) ? DeepRealmDungeonWalls.referenceBox(box) : box;
    }
}
