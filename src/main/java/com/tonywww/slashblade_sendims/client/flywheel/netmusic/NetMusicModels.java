package com.tonywww.slashblade_sendims.client.flywheel.netmusic;

import com.github.tartaricacid.netmusic.client.model.ModelBigMegaphone;
import com.github.tartaricacid.netmusic.client.model.ModelMusicPlayer;
import com.github.tartaricacid.netmusic.client.renderer.BigMegaphoneRenderer;
import com.github.tartaricacid.netmusic.client.renderer.MusicPlayerRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import com.tonywww.slashblade_sendims.client.flywheel.QuadRecorder;
import dev.engine_room.flywheel.api.material.Material;
import dev.engine_room.flywheel.api.material.Transparency;
import dev.engine_room.flywheel.api.model.Mesh;
import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.lib.material.CutoutShaders;
import dev.engine_room.flywheel.lib.material.SimpleMaterial;
import dev.engine_room.flywheel.lib.model.SingleMeshModel;
import dev.engine_room.flywheel.lib.util.RendererReloadCache;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** Only the render thread bakes parts. None of NetMusic's mutable renderer or item models are borrowed. */
record NetMusicModels(Model body, Model broadcasting, Model disc, float pivotX, float pivotY, float pivotZ) {
    private static final RendererReloadCache<ModelLayerLocation, NetMusicModels> CACHE =
            new RendererReloadCache<>(NetMusicModels::bake);
    private static final NetMusicModels UNSUPPORTED = new NetMusicModels(null, null, null, 0, 0, 0);

    static NetMusicModels get(boolean player) {
        return CACHE.get(player ? ModelMusicPlayer.LAYER : ModelBigMegaphone.LAYER);
    }

    private static NetMusicModels bake(ModelLayerLocation layer) {
        try {
            var parts = Minecraft.getInstance().getEntityModels().bakeLayer(layer);
            var body = mesh(parts.getChild("root"));
            if (layer.equals(ModelBigMegaphone.LAYER)) {
                // Both broadcast states use exactly the same geometry.
                return new NetMusicModels(new SingleMeshModel(body, material(BigMegaphoneRenderer.TEXTURE_OFF)),
                        new SingleMeshModel(body, material(BigMegaphoneRenderer.TEXTURE_ON)), null, 0, 0, 0);
            }

            // In 1.5.2 disc is a sibling of root. Its offset must precede the animated Y rotation.
            var disc = parts.getChild("disc");
            float x = disc.x / 16, y = disc.y / 16, z = disc.z / 16;
            disc.setPos(0, 0, 0);
            disc.yRot = 0;
            var material = material(MusicPlayerRenderer.TEXTURE);
            return new NetMusicModels(new SingleMeshModel(body, material), null,
                    new SingleMeshModel(mesh(disc), material), x, y, z);
        } catch (RuntimeException failure) {
            // Cache the failure too. A renderer reload gives the layer another chance.
            LogUtils.getLogger().warn("Using the original NetMusic renderer for {}", layer, failure);
            return UNSUPPORTED;
        }
    }

    private static Mesh mesh(ModelPart part) {
        var recorder = new QuadRecorder();
        part.render(new PoseStack(), recorder, 0, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        var mesh = recorder.build();
        if (mesh.vertexCount() == 0) throw new IllegalStateException("Empty NetMusic model part");
        return mesh;
    }

    private static Material material(ResourceLocation texture) {
        return SimpleMaterial.builder().texture(texture).mipmap(false).backfaceCulling(false)
                .cutout(CutoutShaders.ONE_TENTH).transparency(Transparency.TRANSLUCENT).build();
    }
}
