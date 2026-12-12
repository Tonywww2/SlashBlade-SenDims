package com.tonywww.slashblade_sendims.mixin.slashblade;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.bladevfx.BladeTrailClient;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 刀轨迹：标出拔刀剑渲染层正在画哪个实体（1.9.67 起渲染方法在 LayerSlashBlade）。 */
@Pseudo
@Mixin(targets = "mods.flammpfeil.slashblade.client.renderer.layers.LayerSlashBlade", remap = false)
public abstract class BladeVfxLayerMixin {
    private static final String RENDER = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V";

    @Inject(method = RENDER, at = @At("HEAD"), require = 0)
    private void sendims$bladeVfxBegin(PoseStack pose, MultiBufferSource buffers, int light, LivingEntity entity,
            float limbSwing, float limbSwingAmount, float partialTick, float age, float headYaw, float headPitch,
            CallbackInfo ci) {
        BladeTrailClient.beginLayer(entity);
    }

    @Inject(method = RENDER, at = @At("RETURN"), require = 0)
    private void sendims$bladeVfxEnd(PoseStack pose, MultiBufferSource buffers, int light, LivingEntity entity,
            float limbSwing, float limbSwingAmount, float partialTick, float age, float headYaw, float headPitch,
            CallbackInfo ci) {
        BladeTrailClient.endLayer();
    }
}
