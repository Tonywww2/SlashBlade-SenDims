package com.tonywww.slashblade_sendims.client.flywheel.ae2;

import appeng.api.orientation.BlockOrientation;
import appeng.blockentity.misc.CrankBlockEntity;
import appeng.client.render.tesr.CrankRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.material.Materials;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

final class AeCrankVisual extends AeVisuals<CrankBlockEntity> {
    private record Parts(BlockState state, Model base, Model handle) {}
    private volatile Parts prepared;
    private Parts bound;
    private float angle;

    AeCrankVisual(VisualizationContext context, CrankBlockEntity be, float tick) {
        super(context, be, tick, 2);
    }

    @Override protected void prepare(Object renderer) {
        var state = blockEntity.getBlockState();
        if (!relight && prepared != null && prepared.state == state) return;
        relight = false;
        prepared = new Parts(state, bake(state, CrankRenderer.BASE_MODEL), bake(state, CrankRenderer.HANDLE_MODEL));
    }

    // AE2 calls tesselateWithAO before the pose affects vertex positions. Keep that world-dependent
    // shading in local space so rotating the handle needs only a new instance transform.
    private Model bake(BlockState state, ResourceLocation id) {
        var mc = Minecraft.getInstance();
        var model = mc.getModelManager().getModel(id);
        var mesh = new AeMesh();
        mc.getBlockRenderer().getModelRenderer().tesselateWithAO(level, model, state, pos, new PoseStack(),
                mesh, false, RandomSource.create(), state.getSeed(pos), OverlayTexture.NO_OVERLAY);
        return mesh.finish(Materials.CUTOUT_UNSHADED_BLOCK);
    }

    @Override protected boolean draw() {
        var parts = prepared;
        if (relight || parts == null || parts.state != blockEntity.getBlockState()
                || parts.base == null || parts.handle == null) return false;
        float rotation = blockEntity.getVisibleRotation();
        boolean reset = bound != parts || !shown(0);
        if (!reset && rotation == angle) return true;
        var facing = BlockOrientation.get(blockEntity).getQuaternion();
        float x = visualPos.getX() + .5F, y = visualPos.getY() + .5F, z = visualPos.getZ() + .5F;
        if (reset) {
            show(0, parts.base).setIdentityTransform().translate(x, y, z).rotate(facing)
                    .translate(-.5F, -.5F, -.5F).setChanged();
            bound = parts;
        }
        show(1, parts.handle).setIdentityTransform().translate(x, y, z).rotate(facing)
                .rotateZ(-.017453292F * rotation).translate(-.5F, -.5F, -.5F).setChanged();
        angle = rotation;
        return true;
    }
}
