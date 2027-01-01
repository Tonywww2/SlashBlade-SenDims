package com.tonywww.slashblade_sendims.client.flywheel.sign;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.flywheel.QuadRecorder;
import com.tonywww.slashblade_sendims.mixin.flywheelsign.SignRendererInvoker;
import dev.engine_room.flywheel.api.material.CardinalLightingMode;
import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.lib.material.CutoutShaders;
import dev.engine_room.flywheel.lib.material.SimpleMaterial;
import dev.engine_room.flywheel.lib.util.RendererReloadCache;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.HangingSignRenderer;
import net.minecraft.client.renderer.blockentity.SignRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.WoodType;
import org.joml.Matrix4fc;

/** Only finished geometry and the placement matrix cross from the render thread to Flywheel. */
record SignBody(BlockState state, Model mesh, Matrix4fc transform, int viewDistance) {
    // The renderer reuses a single mutable model per wood. Its identity alone cannot distinguish
    // a post from a wall sign or the three hanging configurations.
    private record Key(SignRendererInvoker renderer, WoodType wood, net.minecraft.client.model.Model source, int parts) {}

    private static final RendererReloadCache<Key, Model> MESHES = new RendererReloadCache<>(SignBody::bake);

    static int visibleParts(net.minecraft.client.model.Model source) {
        if (source instanceof SignRenderer.SignModel sign) return sign.stick.visible ? 1 : 0;
        var hanging = (HangingSignRenderer.HangingSignModel) source;
        return (hanging.plank.visible ? 1 : 0) | (hanging.normalChains.visible ? 2 : 0) | (hanging.vChains.visible ? 4 : 0);
    }

    static SignBody prepare(SignRenderer renderer, WoodType wood, net.minecraft.client.model.Model model,
                            int parts, BlockState state, BlockPos visualPos) {
        if (!(state.getBlock() instanceof SignBlock block) || !(renderer instanceof SignRendererInvoker access)) return null;
        var mesh = MESHES.get(new Key(access, wood, model, parts));
        if (mesh == null) return null;

        var pose = new PoseStack();
        pose.translate(visualPos.getX(), visualPos.getY(), visualPos.getZ());
        access.sdbf$translateSign(pose, -block.getYRotationDegrees(state), state);
        return new SignBody(state, mesh, pose.last().pose(), renderer.getViewDistance());
    }

    private static Model bake(Key key) {
        var material = key.renderer().sdbf$signMaterial(key.wood());
        if (material == null) return null;
        var atlas = material.atlasLocation();
        if (material.renderType(key.source()::renderType) != RenderType.entityCutoutNoCull(atlas)) return null;

        // Use the renderer's scale, sprite wrapper, atlas UVs and already evaluated part visibility.
        // This invokes renderSign directly. The mixin only guards its caller, renderSignWithText.
        var out = new QuadRecorder();
        key.renderer().sdbf$renderSign(new PoseStack(), type -> out, 0, OverlayTexture.NO_OVERLAY, key.wood(), key.source());
        return out.model(SimpleMaterial.builder().texture(atlas).mipmap(false).backfaceCulling(false)
                .cutout(CutoutShaders.ONE_TENTH).cardinalLightingMode(CardinalLightingMode.ENTITY).build());
    }
}
