package com.tonywww.slashblade_sendims.mixin.performance;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tonywww.slashblade_sendims.client.performance.ClientPerformanceOptions;
import com.tonywww.slashblade_sendims.client.performance.ObjGroupBatch;
import mods.flammpfeil.slashblade.client.renderer.model.obj.GroupObject;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = GroupObject.class, remap = false)
public abstract class SlashBladeGroupMixin {
    @Unique private ObjGroupBatch sdbf$batch;

    // Accelerated Rendering can consume the whole group at HEAD. Only handle the remaining CPU loop.
    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/VertexConsumer;Lcom/mojang/blaze3d/vertex/PoseStack;II)V",
            at = @At(value = "INVOKE", target = "Ljava/util/List;iterator()Ljava/util/Iterator;"),
            cancellable = true)
    private void sdbf$drawBatch(VertexConsumer consumer, PoseStack pose, int light, int color, CallbackInfo ci) {
        if (!ClientPerformanceOptions.slashbladeObj || !ClientPerformanceOptions.slashbladeBatches) return;
        GroupObject group = (GroupObject) (Object) this;
        if (!ObjGroupBatch.eligible(group, consumer)) return;
        if (sdbf$batch == null) sdbf$batch = new ObjGroupBatch();
        if (sdbf$batch.draw(group.faces, consumer, pose, light, color)) ci.cancel();
    }
}
