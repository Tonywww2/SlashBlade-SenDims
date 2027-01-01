package com.tonywww.slashblade_sendims.mixin.flywheelsign;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.SignRenderer;
import net.minecraft.client.resources.model.Material;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.WoodType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(SignRenderer.class)
public interface SignRendererInvoker {
    @Invoker("translateSign")
    void sdbf$translateSign(PoseStack pose, float rotation, BlockState state);

    @Invoker("getSignMaterial")
    Material sdbf$signMaterial(WoodType wood);

    @Invoker("renderSign")
    void sdbf$renderSign(PoseStack pose, MultiBufferSource buffers, int light, int overlay, WoodType wood, Model model);
}
