package com.tonywww.slashblade_sendims.mixin.flywheelsnapshot;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.flywheel.SdbfVisuals;
import com.tonywww.slashblade_sendims.client.flywheel.snapshot.SnapshotVisuals;
import com.tonywww.slashblade_sendims.client.performance.StaticShadowCache;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** World-only dispatcher. renderItem, previews and manual BER calls do not participate. */
@Mixin(BlockEntityRenderDispatcher.class)
public abstract class SnapshotDispatchMixin {
    @WrapOperation(method = {"m_112284_", "setupAndRender"}, remap = false, require = 0, at = {
            @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/blockentity/BlockEntityRenderer;m_6922_(Lnet/minecraft/world/level/block/entity/BlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V"),
            @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/blockentity/BlockEntityRenderer;render(Lnet/minecraft/world/level/block/entity/BlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V")
    })
    private static void sdbf$draw(BlockEntityRenderer<?> renderer, BlockEntity be, float partial,
                                  PoseStack pose, MultiBufferSource source, int light, int overlay, Operation<Void> op) {
        if (StaticShadowCache.defer(renderer, be, pose)) return;
        if (SdbfVisuals.snapshotsEnabled()) {
            SnapshotVisuals.render(renderer, be, partial, pose, source, light, overlay, op);
        } else op.call(renderer, be, partial, pose, source, light, overlay);
    }
}
