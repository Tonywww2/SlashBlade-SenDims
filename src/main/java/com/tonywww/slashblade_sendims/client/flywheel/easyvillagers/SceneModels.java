package com.tonywww.slashblade_sendims.client.flywheel.easyvillagers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tonywww.slashblade_sendims.client.flywheel.QuadRecorder;
import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.lib.material.CutoutShaders;
import dev.engine_room.flywheel.lib.material.SimpleMaterial;
import dev.engine_room.flywheel.lib.util.RendererReloadCache;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.IronGolemModel;
import net.minecraft.client.model.ZombieModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.DyeColor;

/** The preview mobs are never ticked by Easy Villagers. Bake their partialTick=1 pose once per reload. */
enum SceneModels {
    BED, ZOMBIE, GOLEM;

    private static final RendererReloadCache<SceneModels, Model> CACHE = new RendererReloadCache<>(SceneModels::bake);

    Model model() {
        return CACHE.get(this);
    }

    private Model bake() {
        var client = Minecraft.getInstance();
        var layers = client.getEntityModels();
        return switch (this) {
            case BED -> bed();
            case ZOMBIE -> mob(new Zombie(client.level), new ZombieModel<>(layers.bakeLayer(ModelLayers.ZOMBIE)),
                    "textures/entity/zombie/zombie.png");
            case GOLEM -> mob(new IronGolem(EntityType.IRON_GOLEM, client.level),
                    new IronGolemModel<>(layers.bakeLayer(ModelLayers.IRON_GOLEM)), "textures/entity/iron_golem/iron_golem.png");
        };
    }

    private static <T extends LivingEntity> Model mob(T mob, EntityModel<T> model, String texture) {
        model.young = false;
        model.prepareMobModel(mob, 0, 0, 1);
        model.setupAnim(mob, 0, 0, 1, 0, 0);
        var pose = new PoseStack();
        pose.mulPose(Axis.YP.rotationDegrees(180));
        pose.scale(-1, -1, 1);
        pose.translate(0, -1.501F, 0);
        var out = new QuadRecorder();
        model.renderToBuffer(pose, out, 0, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        return out.model(material(ResourceLocation.fromNamespaceAndPath("minecraft", texture)));
    }

    private static Model bed() {
        var red = Sheets.BED_TEXTURES[DyeColor.RED.getId()];
        var out = new QuadRecorder();
        var consumer = red.sprite().wrap(out);
        for (int i = 0; i < 2; i++) {
            var piece = Minecraft.getInstance().getEntityModels().bakeLayer(i == 0 ? ModelLayers.BED_HEAD : ModelLayers.BED_FOOT);
            var pose = new PoseStack();
            pose.translate(0, .5625F, -i);
            pose.mulPose(Axis.XP.rotationDegrees(90));
            pose.translate(.5F, .5F, .5F);
            pose.mulPose(Axis.ZP.rotationDegrees(180));
            pose.translate(-.5F, -.5F, -.5F);
            piece.render(pose, consumer, 0, OverlayTexture.NO_OVERLAY);
        }
        return out.model(material(red.atlasLocation()));
    }

    private static SimpleMaterial material(ResourceLocation texture) {
        return SimpleMaterial.builder().texture(texture).mipmap(false).backfaceCulling(false)
                .cutout(CutoutShaders.ONE_TENTH).build();
    }
}
