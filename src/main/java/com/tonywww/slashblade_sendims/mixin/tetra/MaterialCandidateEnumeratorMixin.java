package com.tonywww.slashblade_sendims.mixin.tetra;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.tonywww.slashblade_sendims.utils.IMaterialData;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import se.mickelus.tetra.module.data.MaterialData;
import se.mickelus.tetra.module.schematic.MaterialOutcomeDefinition;
import se.mickelus.tetra.module.schematic.OutcomeMaterial;

// Tetra Insight builds its preview directly, bypassing MaterialOutcomeDefinition.combine.
@Pseudo
@Mixin(targets = "io.github.createdelight.tetrainsight.integration.tetra.MaterialCandidateEnumerator", remap = false)
public abstract class MaterialCandidateEnumeratorMixin {
    @ModifyExpressionValue(method = "createCandidate", require = 0,
            at = @At(value = "INVOKE", target = "Lse/mickelus/tetra/module/schematic/OutcomeMaterial;offsetCount(FI)Lse/mickelus/tetra/module/schematic/OutcomeMaterial;"))
    private static OutcomeMaterial sendims$previewCost(OutcomeMaterial material, MaterialOutcomeDefinition definition,
                                                       ResourceLocation id, MaterialData data) {
        return IMaterialData.applyCountFactor(data, material);
    }
}
