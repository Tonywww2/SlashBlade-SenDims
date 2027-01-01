package com.tonywww.slashblade_sendims.mixin.flywheelchest;

import com.aetherteam.aether.blockentity.ChestMimicBlockEntity;
import com.aetherteam.aether.client.renderer.blockentity.ChestMimicRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.flywheel.chests.ChestVisuals;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.model.Material;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.ChestType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ChestMimicRenderer.class, remap = false)
abstract class ChestMimicRendererMixin implements ChestVisuals.MaterialSource {
    @Shadow
    private Material getMaterial(ChestMimicBlockEntity entity) {
        throw new AssertionError();
    }

    @Override
    public Material sdbf$chestMaterial(BlockEntity entity, ChestType type) {
        return getMaterial((ChestMimicBlockEntity) entity);
    }

    @Inject(method = "render(Lcom/aetherteam/aether/blockentity/ChestMimicBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At("HEAD"), cancellable = true)
    private void sdbf$renderMimic(ChestMimicBlockEntity entity, float tick, PoseStack pose, MultiBufferSource buffers,
                                  int light, int overlay, CallbackInfo ci) {
        if (ChestVisuals.replaces(entity, this)) ci.cancel();
    }
}
