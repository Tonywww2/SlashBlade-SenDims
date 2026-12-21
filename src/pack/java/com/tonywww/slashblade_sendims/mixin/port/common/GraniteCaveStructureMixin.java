package com.tonywww.slashblade_sendims.mixin.port.common;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.core.BlockPos;
import com.tonywww.slashblade_sendims.compat.port.CavePaint;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;

@Pseudo
@Mixin(targets = {"org.confluence.mod.common.worldgen.structure.GraniteCaveStructure"}, remap = false, priority = 1000)
public abstract class GraniteCaveStructureMixin {
    @Redirect(method = "lambda$findGenerationPoint$0", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lorg/confluence/lib/util/LibStructureUtils;ellipsoid(FFFLnet/minecraft/core/BlockPos;IZLit/unimi/dsi/fastutil/objects/Object2IntMap;)V"))
    private static void sdbf$ellipsoid0(float a, float b, float c, BlockPos p, int v, boolean replace, Object2IntMap<BlockPos> map,
            @Local(index = 4) BlockPos origin, @Share("sdbf$paint") LocalRef<CavePaint> scratch) {
        if (scratch.get() == null) scratch.set(new CavePaint());
        CavePaint.sdbf$ellipsoid(a, b, c, p, v, replace, map, origin, scratch.get().begin(0));
    }

    @Redirect(method = "lambda$findGenerationPoint$0", at = @At(value = "INVOKE", ordinal = 1,
            target = "Lorg/confluence/lib/util/LibStructureUtils;ellipsoid(FFFLnet/minecraft/core/BlockPos;IZLit/unimi/dsi/fastutil/objects/Object2IntMap;)V"))
    private static void sdbf$ellipsoid1(float a, float b, float c, BlockPos p, int v, boolean replace, Object2IntMap<BlockPos> map,
            @Local(index = 4) BlockPos origin, @Share("sdbf$paint") LocalRef<CavePaint> scratch) {
        if (scratch.get() == null) scratch.set(new CavePaint());
        CavePaint.sdbf$ellipsoid(a, b, c, p, v, replace, map, origin, scratch.get().begin(1));
    }
}
