package com.tonywww.slashblade_sendims.mixin.shadow;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.performance.DistantShadow;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Coerce;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.tracen.umapyoi.client.renderer.blockentity.ThreeGoddessBlockRender", remap = false)
public abstract class GoddessShadowMixin {
    @Inject(method = "renderModel", at = @At("HEAD"), cancellable = true, require = 0)
    private void sdbf$statue(@Coerce BlockEntity tile, Direction facing, PoseStack pose,
                             MultiBufferSource buffers, int light, int overlay, CallbackInfo ci) {
        if (!DistantShadow.use(tile)) return;
        DistantShadow.statue(facing, pose, buffers, light);
        ci.cancel();
    }
}
