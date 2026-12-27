package com.tonywww.slashblade_sendims.mixin.sketchrender;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

import java.util.stream.Stream;

/** SketchRender 0.1.0a 每帧用并行流写实体包围盒，数据很少，等线程池反而更慢，偶尔要等几十毫秒。改为就地写。 */
@Pseudo
@Mixin(targets = "rogo.sketch.feature.culling.EntityCullingMask", remap = false)
public abstract class EntityCullingMaskMixin {
    @ModifyExpressionValue(method = "updateEntityData",
            at = @At(value = "INVOKE", target = "Lrogo/sketch/util/IndexPool;parallelStream()Ljava/util/stream/Stream;"))
    private Stream<?> sendims$writeInPlace(Stream<?> entries) {
        return entries.sequential();
    }
}
