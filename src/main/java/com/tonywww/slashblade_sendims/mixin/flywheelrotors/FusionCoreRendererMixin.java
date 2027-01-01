package com.tonywww.slashblade_sendims.mixin.flywheelrotors;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tonywww.slashblade_sendims.client.flywheel.rotors.RotorVisuals;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "igentuman.nc.client.block.fusion.FusionCoreRenderer", remap = false)
abstract class FusionCoreRendererMixin {
    // 1.2.42 computes the angle in local 12. The second, FIXED item pass stays with NuclearCraft.
    @WrapWithCondition(method = {"m_6922_", "render"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/block/ModelBlockRenderer;renderModel(Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lcom/mojang/blaze3d/vertex/VertexConsumer;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/client/resources/model/BakedModel;FFFIILnet/minecraftforge/client/model/data/ModelData;Lnet/minecraft/client/renderer/RenderType;)V"),
            remap = false, require = 1, allow = 1)
    private boolean sdbf$core(ModelBlockRenderer renderer, PoseStack.Pose pose, VertexConsumer out, BlockState state,
                              BakedModel model, float r, float g, float b, int light, int overlay, ModelData data,
                              RenderType layer, BlockEntity entity, @Local(index = 12) float angle) {
        return !RotorVisuals.replaces(entity, RotorVisuals.Kind.FUSION, light, overlay, angle);
    }
}
