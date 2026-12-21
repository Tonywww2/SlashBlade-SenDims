package com.tonywww.slashblade_sendims.mixin.port.common;

import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.List;
import org.joml.Vector3f;
import net.minecraft.core.BlockPos;
import com.tonywww.slashblade_sendims.compat.port.CavePaint;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;

@Pseudo
@Mixin(targets = {"org.confluence.mod.common.worldgen.structure.ShimmerLakeStructure"}, remap = false, priority = 1000)
public abstract class ShimmerLakeStructureMixin {
    @Redirect(method = "lambda$findGenerationPoint$0", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lorg/confluence/lib/util/LibStructureUtils;lineSet(Ljava/util/List;FFIZLit/unimi/dsi/fastutil/objects/Object2IntMap;)V"))
    private static void sdbf$lake0(List<Vector3f> points, float a, float b, int v, boolean replace, Object2IntMap<BlockPos> map,
            @Local(index = 4) BlockPos origin, @Share("sdbf$paint") LocalRef<CavePaint> scratch) {
        if (scratch.get() == null) scratch.set(new CavePaint());
        CavePaint.sdbf$lake(points, a, b, v, replace, map, origin, scratch.get().begin(0));
    }

    @Redirect(method = "lambda$findGenerationPoint$0", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lorg/confluence/lib/util/LibStructureUtils;lineSet(Ljava/util/List;FFIIZLit/unimi/dsi/fastutil/objects/Object2IntMap;I)V"))
    private static void sdbf$lakeSplit1(List<Vector3f> points, float a, float b, int high, int low, boolean replace, Object2IntMap<BlockPos> map, int cut,
            @Local(index = 4) BlockPos origin, @Share("sdbf$paint") LocalRef<CavePaint> scratch) {
        if (scratch.get() == null) scratch.set(new CavePaint());
        CavePaint.sdbf$lakeSplit(points, a, b, high, low, replace, map, cut, origin, scratch.get().begin(1));
    }

    @Redirect(method = "lambda$findGenerationPoint$0", at = @At(value = "INVOKE", ordinal = 1,
            target = "Lorg/confluence/lib/util/LibStructureUtils;lineSet(Ljava/util/List;FFIIZLit/unimi/dsi/fastutil/objects/Object2IntMap;I)V"))
    private static void sdbf$lakeSplit2(List<Vector3f> points, float a, float b, int high, int low, boolean replace, Object2IntMap<BlockPos> map, int cut,
            @Local(index = 4) BlockPos origin, @Share("sdbf$paint") LocalRef<CavePaint> scratch) {
        if (scratch.get() == null) scratch.set(new CavePaint());
        CavePaint.sdbf$lakeSplit(points, a, b, high, low, replace, map, cut, origin, scratch.get().begin(2));
    }
}
