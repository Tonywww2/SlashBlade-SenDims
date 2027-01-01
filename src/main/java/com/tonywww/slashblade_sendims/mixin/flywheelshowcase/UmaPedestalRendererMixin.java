package com.tonywww.slashblade_sendims.mixin.flywheelshowcase;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.flywheel.SdbfVisuals;
import com.tonywww.slashblade_sendims.client.flywheel.showcase.ShowcaseVisuals;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = {
        "net.tracen.umapyoi.client.renderer.blockentity.UmaPedestalBlockRender",
        "net.tracen.umapyoi.client.renderer.blockentity.SupportAlbumPedestalBlockRender",
        "net.tracen.umapyoi.client.renderer.blockentity.SilverUmaPedestalBlockRender",
        "net.tracen.umapyoi.client.renderer.blockentity.SilverSupportAlbumPedestalBlockRender"
}, remap = false)
abstract class UmaPedestalRendererMixin {
    @Inject(method = "renderAnimation",
            at = @At("HEAD"), cancellable = true, require = 1)
    private void sdbf$renderUmaPedestal(@Coerce BlockEntity owner, float partialTick, PoseStack pose,
                                      MultiBufferSource buffers, int light, int overlay, CallbackInfo ci) {
        if (owner.getLevel() != null && SdbfVisuals.draws(owner)
                && ShowcaseVisuals.replaces(owner, overlay, null)) ci.cancel();
    }
}
