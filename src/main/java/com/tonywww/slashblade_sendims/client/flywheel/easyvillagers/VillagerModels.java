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
import net.minecraft.client.model.VillagerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.metadata.animation.VillagerMetaDataSection;
import net.minecraft.client.resources.metadata.animation.VillagerMetaDataSection.Hat;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * The layers of VillagerRenderer and VillagerProfessionLayer for a villager that stands still. All villagers
 * share two meshes and one model per texture, so a hall of traders needs one draw per texture it shows.
 */
final class VillagerModels {
    private static final ResourceLocation SKIN = new ResourceLocation("textures/entity/villager/villager.png");
    private static final String[] BADGES = {"stone", "iron", "gold", "emerald", "diamond"};

    private static final RendererReloadCache<Boolean, Mesh> MESHES = new RendererReloadCache<>(VillagerModels::bake);
    private static final RendererReloadCache<Layer, Model> LAYERS = new RendererReloadCache<>(VillagerModels::model);
    private static final RendererReloadCache<ResourceLocation, Hat> HATS = new RendererReloadCache<>(VillagerModels::hat);

    private VillagerModels() {}

    private record Layer(ResourceLocation texture, boolean head) {}

    /** From the skin outwards. The layers share their surface, so they must be drawn in this order. */
    static List<Model> layers(VillagerLook look) {
        var profession = look.data().getProfession();
        var typeTexture = texture("type", BuiltInRegistries.VILLAGER_TYPE.getKey(look.data().getType()));
        var professionTexture = texture("profession", BuiltInRegistries.VILLAGER_PROFESSION.getKey(profession));
        var professionHat = HATS.get(professionTexture);
        boolean typeHead = professionHat == Hat.NONE || professionHat == Hat.PARTIAL && HATS.get(typeTexture) != Hat.FULL;

        var layers = new ArrayList<Model>(4);
        layers.add(LAYERS.get(new Layer(SKIN, true)));
        layers.add(LAYERS.get(new Layer(typeTexture, typeHead)));
        if (profession == VillagerProfession.NONE || look.baby()) return layers;
        layers.add(LAYERS.get(new Layer(professionTexture, true)));
        if (profession == VillagerProfession.NITWIT) return layers;
        var badge = BADGES[Mth.clamp(look.data().getLevel(), 1, BADGES.length) - 1];
        layers.add(LAYERS.get(new Layer(texture("profession_level", new ResourceLocation(badge)), true)));
        return layers;
    }

    private static ResourceLocation texture(String kind, ResourceLocation id) {
        return id.withPath(path -> "textures/entity/villager/" + kind + "/" + path + ".png");
    }

    private static Model model(Layer layer) {
        // RenderType.entityCutoutNoCull
        var material = SimpleMaterial.builder().texture(layer.texture).mipmap(false)
                .cutout(CutoutShaders.ONE_TENTH).backfaceCulling(false).build();
        return new SingleMeshModel(MESHES.get(layer.head), material);
    }

    private static Hat hat(ResourceLocation texture) {
        return Minecraft.getInstance().getResourceManager().getResource(texture).flatMap(resource -> {
            try {
                return resource.metadata().getSection(VillagerMetaDataSection.SERIALIZER);
            } catch (IOException e) {
                return java.util.Optional.empty();
            }
        }).map(VillagerMetaDataSection::getHat).orElse(Hat.NONE);
    }

    // The transforms LivingEntityRenderer and VillagerRenderer apply to an adult with zero rotation.
    private static Mesh bake(boolean head) {
        var root = Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.VILLAGER);
        new VillagerModel<Villager>(root).hatVisible(head);
        var pose = new PoseStack();
        pose.mulPose(Axis.YP.rotationDegrees(180));
        pose.scale(-1, -1, 1);
        pose.scale(0.9375F, 0.9375F, 0.9375F);
        pose.translate(0, -1.501F, 0);
        var out = new QuadRecorder();
        root.render(pose, out, 0, OverlayTexture.NO_OVERLAY);
        return out.build();
    }
}
