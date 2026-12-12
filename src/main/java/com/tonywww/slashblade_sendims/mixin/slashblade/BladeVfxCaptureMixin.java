package com.tonywww.slashblade_sendims.mixin.slashblade;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.bladevfx.BladeTrailClient;
import mods.flammpfeil.slashblade.client.renderer.model.obj.WavefrontObject;
import mods.flammpfeil.slashblade.client.renderer.util.BladeRenderState;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 刀轨迹：画刀身部件时取当前变换，记下刀根与刀尖。 */
@Mixin(value = BladeRenderState.class, remap = false)
public abstract class BladeVfxCaptureMixin {
    @Inject(method = "renderOverrided(Lnet/minecraft/world/item/ItemStack;Lmods/flammpfeil/slashblade/client/renderer/model/obj/WavefrontObject;Ljava/lang/String;Lnet/minecraft/resources/ResourceLocation;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("HEAD"), require = 0)
    private static void sendims$bladeVfxCapture(ItemStack stack, WavefrontObject model, String target,
            ResourceLocation texture, PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo ci) {
        BladeTrailClient.capture(stack, model, target, pose);
    }
}
