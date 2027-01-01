package com.tonywww.slashblade_sendims.mixin.flywheelchest;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.flywheel.chests.ChestVisuals;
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
        "appeng.client.render.tesr.SkyChestTESR",
        "twilightforest.client.renderer.tileentity.CasketTileEntityRenderer",
        "com.brandon3055.draconicevolution.client.render.tile.DraconiumChestTileRenderer"
}, remap = false)
abstract class SpecialChestRendererMixin {
    // Only the typed world render overloads. Draconium's renderChest is also called by its item renderer.
    @Inject(method = {
            "render(Lappeng/blockentity/storage/SkyChestBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            "render(Ltwilightforest/block/entity/KeepsakeCasketBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            "render(Lcom/brandon3055/draconicevolution/blocks/tileentity/chest/TileDraconiumChest;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V"
    }, at = @At("HEAD"), cancellable = true, require = 0)
    private void sdbf$renderSpecialChest(@Coerce BlockEntity entity, float tick, PoseStack pose,
                                         MultiBufferSource buffers, int light, int overlay, CallbackInfo ci) {
        if (ChestVisuals.replaces(entity, null)) ci.cancel();
    }
}
