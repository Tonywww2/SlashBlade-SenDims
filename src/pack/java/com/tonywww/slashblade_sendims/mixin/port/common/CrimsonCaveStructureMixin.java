package com.tonywww.slashblade_sendims.mixin.port.common;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import com.tonywww.slashblade_sendims.compat.port.CavePaint;

@Pseudo
@Mixin(targets = {"org.confluence.mod.common.worldgen.structure.CrimsonCaveStructure"}, remap = false, priority = 1000)
public abstract class CrimsonCaveStructureMixin {
    @Redirect(method = "lambda$findGenerationPoint$0", at = @At(value = "INVOKE", ordinal = 1,
            target = "Lorg/confluence/lib/util/LibStructureUtils;ball(IILnet/minecraft/core/BlockPos;Lit/unimi/dsi/fastutil/objects/Object2IntMap;FLnet/minecraft/world/level/levelgen/WorldgenRandom;II)V"))
    private static void sdbf$room1(int radius, int thickness, BlockPos center, Object2IntMap<BlockPos> map, float chance, WorldgenRandom random, int shell, int inside) {
        CavePaint.sdbf$room(radius, thickness, center, map, chance, random, shell, inside);
    }
}
