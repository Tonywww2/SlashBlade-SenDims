package com.tonywww.slashblade_sendims.client.flywheel.easyvillagers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tonywww.slashblade_sendims.client.flywheel.QuadRecorder;
import dev.engine_room.flywheel.api.model.Mesh;
import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.lib.material.CutoutShaders;
import dev.engine_room.flywheel.lib.material.SimpleMaterial;
import dev.engine_room.flywheel.lib.model.SingleMeshModel;
import dev.engine_room.flywheel.lib.util.RendererReloadCache;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ZombieVillagerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.metadata.animation.VillagerMetaDataSection;
import net.minecraft.client.resources.metadata.animation.VillagerMetaDataSection.Hat;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.ZombieVillager;

import java.io.IOException;
import java.util.List;

/** ConverterRenderer copies the stored villager data and age to a separate zombie villager. */
final class SceneZombieVillager {
    private record Shape(boolean baby, boolean head) {}
    private record Layer(ResourceLocation texture, Shape shape) {}
    private static final RendererReloadCache<Shape, Mesh> MESHES = new RendererReloadCache<>(SceneZombieVillager::bake);
    private static final RendererReloadCache<Layer, Model> MODELS = new RendererReloadCache<>(layer ->
            new SingleMeshModel(MESHES.get(layer.shape), SimpleMaterial.builder().texture(layer.texture)
                    .mipmap(false).backfaceCulling(false).cutout(CutoutShaders.ONE_TENTH).build()));
    private static final RendererReloadCache<ResourceLocation, Hat> HATS = new RendererReloadCache<>(SceneZombieVillager::hat);

    private SceneZombieVillager() {}

    static List<Model> layers(VillagerLook look) {
        // Reuse the trader's layer order, mod namespaces, profession and badge selection.
        var layers = VillagerModels.layers(look);
        var type = texture(layers.get(1));
        var profession = layers.size() > 2 ? HATS.get(texture(layers.get(2))) : Hat.NONE;
        boolean head = profession == Hat.NONE || profession == Hat.PARTIAL && HATS.get(type) != Hat.FULL;
        for (int i = 0; i < layers.size(); i++) {
            var texture = i == 0 ? ResourceLocation.fromNamespaceAndPath("minecraft",
                    "textures/entity/zombie_villager/zombie_villager.png") : texture(layers.get(i));
            layers.set(i, MODELS.get(new Layer(texture, new Shape(look.baby(), i != 1 || head))));
        }
        return layers;
    }

    private static ResourceLocation texture(Model layer) {
        return layer.meshes().get(0).material().texture()
                .withPath(path -> path.replace("entity/villager/", "entity/zombie_villager/"));
    }

    private static Hat hat(ResourceLocation texture) {
        var resource = Minecraft.getInstance().getResourceManager().getResource(texture);
        if (resource.isEmpty()) return Hat.NONE;
        try {
            return resource.get().metadata().getSection(VillagerMetaDataSection.SERIALIZER)
                    .map(VillagerMetaDataSection::getHat).orElse(Hat.NONE);
        } catch (IOException ignored) {
            return Hat.NONE;
        }
    }

    private static Mesh bake(Shape shape) {
        var client = Minecraft.getInstance();
        var entity = new ZombieVillager(EntityType.ZOMBIE_VILLAGER, client.level);
        entity.setBaby(shape.baby);
        var model = new ZombieVillagerModel<ZombieVillager>(client.getEntityModels().bakeLayer(ModelLayers.ZOMBIE_VILLAGER));
        model.young = shape.baby;
        model.prepareMobModel(entity, 0, 0, 1);
        model.setupAnim(entity, 0, 0, 1, 0, 0);
        model.hatVisible(shape.head);
        var pose = new PoseStack();
        pose.mulPose(Axis.YP.rotationDegrees(180));
        pose.scale(-1, -1, 1);
        pose.translate(0, -1.501F, 0);
        var out = new QuadRecorder();
        model.renderToBuffer(pose, out, 0, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        return out.build();
    }
}
