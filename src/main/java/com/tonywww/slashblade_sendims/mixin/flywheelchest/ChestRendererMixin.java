package com.tonywww.slashblade_sendims.mixin.flywheelchest;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.flywheel.chests.ChestVisuals;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.ChestRenderer;
import net.minecraft.client.resources.model.Material;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.properties.ChestType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChestRenderer.class)
abstract class ChestRendererMixin implements ChestVisuals.MaterialSource {
    // Forge extension. Virtual dispatch here preserves the mod's double, trapped, holiday and locked textures.
    @Shadow(remap = false)
    protected abstract Material getMaterial(BlockEntity entity, ChestType type);

    @Override
    public Material sdbf$chestMaterial(BlockEntity entity, ChestType type) {
        return getMaterial(entity, type);
    }

    @Inject(method = "render(Lnet/minecraft/world/level/block/entity/BlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At("HEAD"), cancellable = true)
    private void sdbf$renderChest(BlockEntity entity, float tick, PoseStack pose, MultiBufferSource buffers,
                                  int light, int overlay, CallbackInfo ci) {
        var type = entity.getType();
        if (type == BlockEntityType.CHEST || type == BlockEntityType.TRAPPED_CHEST || type == BlockEntityType.ENDER_CHEST) return;
        if (ChestVisuals.replaces(entity, this)) ci.cancel();
    }
}
