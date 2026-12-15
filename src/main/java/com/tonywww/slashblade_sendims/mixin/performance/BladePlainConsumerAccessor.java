package com.tonywww.slashblade_sendims.mixin.performance;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tonywww.slashblade_sendims.client.performance.ObjGroupBatch;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "com.tonywww.slashblade_sendims.client.compat.ShaderPackBladeRendering$PlainVertexConsumer", remap = false)
public interface BladePlainConsumerAccessor extends ObjGroupBatch.Wrapped {
    @Override @Accessor("delegate") VertexConsumer sdbf$delegate();
}
