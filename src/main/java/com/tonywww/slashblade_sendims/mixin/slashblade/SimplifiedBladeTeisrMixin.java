package com.tonywww.slashblade_sendims.mixin.slashblade;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.SimplifiedBladeRendering;
import mods.flammpfeil.slashblade.client.renderer.SlashBladeTEISR;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = SlashBladeTEISR.class, remap = false)
public abstract class SimplifiedBladeTeisrMixin {
    @Inject(method = "renderBlade", at = @At("HEAD"), cancellable = true)
    private void sendims$replaceDirectBladeRender(ItemStack stack, ItemDisplayContext display, PoseStack pose,
                                                 MultiBufferSource buffers, int light, int overlay,
                                                 CallbackInfoReturnable<Boolean> ci) {
        if (!SimplifiedBladeRendering.enabled() || !SimplifiedBladeRendering.isBlade(stack)) return;
        SimplifiedBladeRendering.renderItem(stack, display, pose, buffers, light);
        ci.setReturnValue(true);
    }
}
