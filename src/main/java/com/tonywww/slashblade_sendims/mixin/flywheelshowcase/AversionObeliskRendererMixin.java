package com.tonywww.slashblade_sendims.mixin.flywheelshowcase;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.flywheel.SdbfVisuals;
import com.tonywww.slashblade_sendims.client.flywheel.showcase.ShowcaseVisuals;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.enderio.machines.client.rendering.blockentity.ObeliskBER", remap = false)
abstract class AversionObeliskRendererMixin {
    @Shadow @Final private Item obeliskRenderItem;

    @Inject(method = "render(Lcom/enderio/machines/common/blockentity/base/ObeliskBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At("HEAD"), cancellable = true, require = 1)
    private void sdbf$renderAversionObelisk(@Coerce BlockEntity owner, float partialTick, PoseStack pose,
                                      MultiBufferSource buffers, int light, int overlay, CallbackInfo ci) {
        if (owner.getLevel() != null && SdbfVisuals.draws(owner)
                && ShowcaseVisuals.replaces(owner, overlay, obeliskRenderItem)) ci.cancel();
    }
}
