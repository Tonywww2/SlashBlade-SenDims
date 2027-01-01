package com.tonywww.slashblade_sendims.client.flywheel.cataclysm;

import com.github.L_Ender.cataclysm.client.model.block.Mechanical_Anvil_Model;
import com.github.L_Ender.lionfishapi.client.model.tools.AdvancedModelBox;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.flywheel.QuadRecorder;
import dev.engine_room.flywheel.api.material.Material;
import dev.engine_room.flywheel.api.material.Transparency;
import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.lib.material.CutoutShaders;
import dev.engine_room.flywheel.lib.material.SimpleMaterial;
import dev.engine_room.flywheel.lib.model.SimpleModel;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;

import java.util.List;

/** Cataclysm 3.31 uses the same geometry for entityCutoutNoCull and entityTranslucentCull. */
final class AnvilParts {
    private static final Material BODY = material("").backfaceCulling(false).build();
    private static final Material LAYER = material("_layer").backfaceCulling(true)
            .transparency(Transparency.TRANSLUCENT).build();
    static final AnvilParts INSTANCE = new AnvilParts();

    final Model frame;
    final List<Gear> gears;

    record Gear(Model model, Matrix4fc pivot, float initial, float speed) {}

    private AnvilParts() {
        // A private model is used only while baking. Never change the renderer's shared pose.
        var parts = new Mechanical_Anvil_Model().getAllParts().iterator();
        var root = parts.next();
        var base = parts.next();
        var main = parts.next();
        var left = parts.next();
        var right = parts.next();
        main.showModel = left.showModel = right.showModel = false;
        frame = bake(root);

        var parent = new PoseStack();
        root.translateAndRotate(parent);
        base.translateAndRotate(parent);
        gears = List.of(gear(parent, main, -0.1F), gear(parent, left, 0.2F), gear(parent, right, 0.2F));
    }

    private static Gear gear(PoseStack parent, AdvancedModelBox part, float speed) {
        var pivot = new Matrix4f(parent.last().pose()).translate(
                part.rotationPointX / 16F, part.rotationPointY / 16F, part.rotationPointZ / 16F);
        float initial = part.rotateAngleZ;
        part.showModel = true;
        part.setRotationPoint(0, 0, 0);
        part.rotateAngleZ = 0;
        return new Gear(bake(part), pivot, initial, speed);
    }

    private static Model bake(AdvancedModelBox part) {
        var out = new QuadRecorder();
        part.render(new PoseStack(), out, 0, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        var mesh = out.build();
        return new SimpleModel(List.of(new Model.ConfiguredMesh(BODY, mesh), new Model.ConfiguredMesh(LAYER, mesh)));
    }

    private static SimpleMaterial.Builder material(String suffix) {
        return SimpleMaterial.builder().texture(ResourceLocation.fromNamespaceAndPath("cataclysm",
                "textures/block/mechanical_fusion_anvil" + suffix + ".png")).mipmap(false).cutout(CutoutShaders.ONE_TENTH);
    }
}
