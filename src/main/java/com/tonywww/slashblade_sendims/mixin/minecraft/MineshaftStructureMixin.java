package com.tonywww.slashblade_sendims.mixin.minecraft;

import com.tonywww.slashblade_sendims.worldgen.relics.RelicStructure;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.structures.MineshaftStructure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/** 深一的矿道由遗址生成器选址，避免原版矿道悬在硫酸海上。 */
@Mixin(MineshaftStructure.class)
public abstract class MineshaftStructureMixin {
    @Inject(method = "findGenerationPoint", at = @At("HEAD"), cancellable = true)
    private void sendims$skipDeepOneMineshaft(Structure.GenerationContext context,
            CallbackInfoReturnable<Optional<Structure.GenerationStub>> cir) {
        if (RelicStructure.isDeepOne(context)) {
            cir.setReturnValue(Optional.empty());
        }
    }
}
