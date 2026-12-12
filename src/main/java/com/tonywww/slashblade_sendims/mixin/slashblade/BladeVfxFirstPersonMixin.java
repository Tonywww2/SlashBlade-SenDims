package com.tonywww.slashblade_sendims.mixin.slashblade;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.bladevfx.BladeTrailClient;
import mods.flammpfeil.slashblade.client.renderer.model.BladeFirstPersonRender;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 刀轨迹：第一人称刀身在手部空间记点，画完刀身紧接着画第一人称轨迹。 */
@Mixin(value = BladeFirstPersonRender.class, remap = false)
public abstract class BladeVfxFirstPersonMixin {
    private static final String RENDER = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V";

    @Inject(method = RENDER, at = @At("HEAD"), require = 0)
    private void sendims$bladeVfxBegin(PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo ci) {
        BladeTrailClient.beginFirstPerson();
    }

    @Inject(method = RENDER, at = @At("RETURN"), require = 0)
    private void sendims$bladeVfxEnd(PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo ci) {
        BladeTrailClient.endFirstPerson(pose, buffers);
    }
}
