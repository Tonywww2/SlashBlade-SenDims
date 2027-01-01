package com.tonywww.slashblade_sendims.client.flywheel.ae2;

import appeng.blockentity.crafting.MolecularAssemblerBlockEntity;
import appeng.client.render.crafting.MolecularAssemblerRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.material.Materials;
import dev.engine_room.flywheel.lib.util.RendererReloadCache;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.model.data.ModelData;

final class AeAssemblerVisual extends AeVisuals<MolecularAssemblerBlockEntity> {
    private static final RendererReloadCache<ResourceLocation, Model> LIGHTS =
            new RendererReloadCache<>(AeAssemblerVisual::bake);
    private volatile Model lights;

    AeAssemblerVisual(VisualizationContext context, MolecularAssemblerBlockEntity be, float tick) {
        super(context, be, tick, 1);
    }

    private static Model bake(ResourceLocation id) {
        var mc = Minecraft.getInstance();
        var model = mc.getModelManager().getModel(id);
        var mesh = new AeMesh();
        // Keep the atlas UVs (animated) and forge_data light. Instance light supplies the BER minimum.
        mc.getBlockRenderer().getModelRenderer().renderModel(new PoseStack().last(), mesh, null, model,
                1, 1, 1, 0, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
        return mesh.finish(Materials.TRIPWIRE_UNSHADED_BLOCK);
    }

    @Override protected void prepare(Object renderer) {
        if (lights == null) lights = LIGHTS.get(MolecularAssemblerRenderer.LIGHTS_MODEL);
    }

    @Override protected boolean draw() {
        var model = lights;
        if (model == null || !blockEntity.isPowered()) return false;
        if (!shown(0) || relight) {
            relight = false;
            show(0, model).setIdentityTransform().translate(visualPos.getX(), visualPos.getY(), visualPos.getZ())
                    .light(computePackedLight()).setChanged();
        }
        return true;
    }
}
