package com.tonywww.slashblade_sendims.mixin.titan;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(targets = "com.tonywww.titan_moon.worldgen.structure.TitanStructure", remap = false)
abstract class TitanStructureMixin {
    @Unique private static final ResourceLocation sendims$derrick =
            ResourceLocation.fromNamespaceAndPath("titan_moon", "derrick");

    // Keep the full eight-block footing allowance above the lowest layer.
    // Move the origin before the stub and its piece both capture it.
    @ModifyVariable(method = {"m_214086_", "findGenerationPoint"}, at = @At("STORE"),
            ordinal = 0, require = 1, allow = 1)
    private BlockPos sendims$raiseLowDerrick(BlockPos pos, Structure.GenerationContext context) {
        int minimum = context.heightAccessor().getMinBuildHeight() + 9;
        if (pos.getY() >= minimum) return pos;
        var structures = context.registryAccess().registryOrThrow(Registries.STRUCTURE);
        return sendims$derrick.equals(structures.getKey((Structure)(Object)this))
                ? pos.above(minimum - pos.getY()) : pos;
    }
}
