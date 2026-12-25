package com.tonywww.slashblade_sendims.mixin.deeprealm4th;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tonywww.slashblade_sendims.compat.deeprealm4th.FissurePlacement;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;

@Pseudo
@Mixin(targets = {"com.tonywww.deeprealm4th.worldgen.surface.StructureDecoration"}, remap = false)
public abstract class StructureDecorationMixin {
    @WrapOperation(method = "decorateStage", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/structure/StructureStart;m_226850_(Lnet/minecraft/world/level/WorldGenLevel;Lnet/minecraft/world/level/StructureManager;Lnet/minecraft/world/level/chunk/ChunkGenerator;Lnet/minecraft/util/RandomSource;Lnet/minecraft/world/level/levelgen/structure/BoundingBox;Lnet/minecraft/world/level/ChunkPos;)V"))
    private void sdbf$markFissure(StructureStart start, WorldGenLevel level, StructureManager manager, ChunkGenerator generator,
            RandomSource random, BoundingBox box, ChunkPos pos, Operation<Void> original) {
        if (!FissurePlacement.ID.equals(level.m_9598_().m_175515_(Registries.f_256944_).m_7981_(start.m_226861_()))) {
            original.call(start, level, manager, generator, random, box, pos);
            return;
        }
        FissurePlacement.begin();
        try {
            original.call(start, level, manager, generator, random, box, pos);
        } finally {
            FissurePlacement.end();
        }
    }
}
