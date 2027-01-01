package com.tonywww.slashblade_sendims.client.flywheel.ae2;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.flywheel.QuadRecorder;
import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.lib.material.Materials;
import dev.engine_room.flywheel.lib.util.RendererReloadCache;
import net.minecraft.client.resources.model.Material;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

/** The lower ram is the upper ram turned 180 degrees about Z, including the reversed U coordinates. */
final class InscriberPlate {
    private static final Material INSIDE = new Material(InventoryMenu.BLOCK_ATLAS,
            ResourceLocation.fromNamespaceAndPath("ae2", "block/inscriber_inside"));
    private static final RendererReloadCache<Material, Model> MODELS = new RendererReloadCache<>(InscriberPlate::build);

    private InscriberPlate() {}

    static Model model() {
        return MODELS.get(INSIDE);
    }

    private static Model build(Material material) {
        var sprite = material.sprite();
        var out = new QuadRecorder();
        var pose = new PoseStack().last();
        float r = 6 / 16F;
        // AE2 clips the side walls inside the casing and scrolls V by 16 pixels per block.
        // This fixed length ends inside the solid four-pixel cap throughout the stroke, including overshoot.
        float h = 4.25F / 16;
        float left = sprite.getU(2), right = sprite.getU(14);
        float near = sprite.getV(13), far = sprite.getV(2);
        float edge = sprite.getV(3), end = sprite.getV(3 + 16 * h);
        out.quad(pose, 0, -1, 0,
                -r, 0, -r, left, near, r, 0, -r, right, near,
                r, 0, r, right, far, -r, 0, r, left, far);
        out.quad(pose, 0, 0, -1,
                -r, h, -r, left, end, r, h, -r, right, end,
                r, 0, -r, right, edge, -r, 0, -r, left, edge);
        out.quad(pose, 0, 0, 1,
                -r, h, r, left, end, -r, 0, r, left, edge,
                r, 0, r, right, edge, r, h, r, right, end);
        return out.model(Materials.SOLID_BLOCK);
    }
}
