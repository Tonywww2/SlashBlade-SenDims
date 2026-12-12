package com.tonywww.slashblade_sendims.mixin.minecraft;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.SimplifiedBladeRendering;
import mods.flammpfeil.slashblade.item.BladeStandItem;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemRenderer.class)
public abstract class SimplifiedBladeItemRendererMixin {
    @Inject(method = "getModel", at = @At("HEAD"), cancellable = true)
    private void sendims$skipBladeModelOverrides(ItemStack stack, Level level, LivingEntity entity, int seed,
                                                  CallbackInfoReturnable<BakedModel> ci) {
        BakedModel model = SimplifiedBladeRendering.replacementModel(stack);
        if (model != null) ci.setReturnValue(model);
    }

    // Some callers supply a baked model directly instead of resolving it through getModel.
    @ModifyVariable(method = "render", at = @At("HEAD"), argsOnly = true)
    private BakedModel sendims$replaceSuppliedModel(BakedModel original, ItemStack stack) {
        BakedModel replacement = SimplifiedBladeRendering.replacementModel(stack);
        return replacement == null ? original : replacement;
    }

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void sendims$hideModelOrDrawName(ItemStack stack, ItemDisplayContext display, boolean leftHand, PoseStack pose,
                                            MultiBufferSource buffers, int light, int overlay, BakedModel model, CallbackInfo ci) {
        if (!SimplifiedBladeRendering.enabled()) return;
        if (stack.getItem() instanceof BladeStandItem) {
            ci.cancel();
            return;
        }
        if (SimplifiedBladeRendering.isBlade(stack)) {
            SimplifiedBladeRendering.drawWorldName(stack, display, pose, buffers);
            if (SimplifiedBladeRendering.namesOnly()) ci.cancel();
        }
    }
}
