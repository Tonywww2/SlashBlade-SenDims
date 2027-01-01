package com.tonywww.slashblade_sendims.client.flywheel.vanilla;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.flywheel.QuadRecorder;
import com.tonywww.slashblade_sendims.client.flywheel.vanilla.VanillaVisuals.Kind;
import com.tonywww.slashblade_sendims.mixin.flywheelvanilla.TapestryTextureInvoker;
import dev.engine_room.flywheel.api.material.CardinalLightingMode;
import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.lib.material.CutoutShaders;
import dev.engine_room.flywheel.lib.material.SimpleMaterial;
import dev.engine_room.flywheel.lib.util.RendererReloadCache;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.BookModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.blockentity.ConduitRenderer;
import net.minecraft.client.renderer.blockentity.EnchantTableRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

record VanillaParts(Kind kind, BlockState state, Model[] models) {
    private record Key(Kind kind, boolean wall, ResourceLocation texture) {}
    private static final RendererReloadCache<Key, Model[]> CACHE = new RendererReloadCache<>(VanillaParts::bake);

    // Called from the actual renderer, never from Flywheel's parallel frame plan.
    static VanillaParts prepare(Kind kind, BlockState state) {
        ResourceLocation texture = null;
        boolean wall = false;
        if (kind == Kind.TAPESTRY || kind == Kind.BANNER) {
            wall = state.hasProperty(BlockStateProperties.HORIZONTAL_FACING);
            if (!wall && !state.hasProperty(BlockStateProperties.ROTATION_16)) return null;
            if (kind == Kind.TAPESTRY) {
                if (!(state.getBlock() instanceof TapestryTextureInvoker block)) return null;
                texture = block.sdbf$tapestryTexture();
                if (texture == null) return null;
            }
        } else if (kind == Kind.LECTERN && (!state.hasProperty(LecternBlock.HAS_BOOK)
                || !state.getValue(LecternBlock.HAS_BOOK) || !state.hasProperty(LecternBlock.FACING))) {
            return null;
        }
        return new VanillaParts(kind, state, CACHE.get(new Key(kind, wall, texture)));
    }

    private static Model[] bake(Key key) {
        var layers = Minecraft.getInstance().getEntityModels();
        if (key.kind == Kind.CONDUIT) {
            var wind = layers.bakeLayer(ModelLayers.CONDUIT_WIND);
            var eye = layers.bakeLayer(ModelLayers.CONDUIT_EYE);
            return new Model[]{
                    part(layers.bakeLayer(ModelLayers.CONDUIT_SHELL), ConduitRenderer.SHELL_TEXTURE, false),
                    part(layers.bakeLayer(ModelLayers.CONDUIT_CAGE), ConduitRenderer.ACTIVE_SHELL_TEXTURE, true),
                    part(wind, ConduitRenderer.WIND_TEXTURE, true),
                    part(wind, ConduitRenderer.VERTICAL_WIND_TEXTURE, true),
                    part(eye, ConduitRenderer.CLOSED_EYE_TEXTURE, true),
                    part(eye, ConduitRenderer.OPEN_EYE_TEXTURE, true)
            };
        }
        if (key.kind == Kind.BANNER || key.kind == Kind.TAPESTRY) {
            var layer = key.kind == Kind.BANNER ? ModelLayers.BANNER : new ModelLayerLocation(
                    ResourceLocation.fromNamespaceAndPath("biomemakeover", "banner"), "main");
            var root = layers.bakeLayer(layer);
            var frame = new QuadRecorder();
            var base = ModelBakery.BANNER_BASE;
            var sprite = base.sprite().wrap(frame);
            var pose = new PoseStack();
            if (!key.wall) root.getChild("pole").render(pose, sprite, 0, OverlayTexture.NO_OVERLAY);
            root.getChild("bar").render(pose, sprite, 0, OverlayTexture.NO_OVERLAY);
            var support = frame.model(material(base.atlasLocation(), false));
            if (key.kind == Kind.BANNER) return new Model[]{support};
            var cloth = new QuadRecorder();
            root.getChild("flag").render(pose, cloth, 0, OverlayTexture.NO_OVERLAY);
            return new Model[]{support, cloth.model(material(key.texture, false))};
        }

        var root = layers.bakeLayer(ModelLayers.BOOK);
        var texture = EnchantTableRenderer.BOOK_LOCATION;
        if (key.kind == Kind.LECTERN) {
            new BookModel(root).setupAnim(0, 0.1F, 0.9F, 1.2F);
            return new Model[]{part(root, texture, false)};
        }
        // A private layer copy. Move lid pivots into the per-instance transform before rotating them.
        String[] names = {"seam", "left_lid", "right_lid", "left_pages", "right_pages", "flip_page1", "flip_page2"};
        Model[] book = new Model[names.length];
        for (int i = 0; i < names.length; i++) {
            var child = root.getChild(names[i]);
            if (i == 1 || i == 2) child.setPos(0, 0, 0);
            book[i] = part(child, texture, false);
        }
        return book;
    }

    private static Model part(ModelPart part, Material texture, boolean cutout) {
        var out = new QuadRecorder();
        part.render(new PoseStack(), texture.sprite().wrap(out), 0, OverlayTexture.NO_OVERLAY);
        return out.model(material(texture.atlasLocation(), cutout));
    }

    private static SimpleMaterial material(ResourceLocation texture, boolean cutout) {
        var builder = SimpleMaterial.builder().texture(texture).mipmap(false)
                .cardinalLightingMode(CardinalLightingMode.ENTITY);
        if (cutout) builder.cutout(CutoutShaders.ONE_TENTH).backfaceCulling(false);
        return builder.build();
    }
}
