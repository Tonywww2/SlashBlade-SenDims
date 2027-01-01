package com.tonywww.slashblade_sendims.client.flywheel.sgjourney;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tonywww.slashblade_sendims.client.flywheel.QuadRecorder;
import dev.engine_room.flywheel.api.model.Mesh;
import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.lib.material.SimpleMaterial;
import dev.engine_room.flywheel.lib.model.SingleMeshModel;
import net.minecraft.resources.ResourceLocation;

/** Stargate Journey's TransportRingModel as one mesh: 36 ring segments and the 36 dividers between them. */
final class TransportRingGeometry {
    private static final int SIDES = 36;
    private static final float ANGLE = 360F / SIDES;
    private static final float HEIGHT = 0.3125F;
    private static final float OUTER = 2.498F;
    private static final float INNER = 2F;
    private static final float PIXEL = 0.0625F;

    private static final Mesh RING = ring();
    static final Model ANCIENT = model("ancient");
    static final Model GOAULD = model("goauld");

    private TransportRingGeometry() {}

    private static Model model(String variant) {
        var texture = ResourceLocation.fromNamespaceAndPath("sgjourney",
                "textures/entity/transport_rings/" + variant + "_transport_rings.png");
        return new SingleMeshModel(RING, SimpleMaterial.builder().texture(texture).mipmap(false).build());
    }

    private static Mesh ring() {
        var out = new QuadRecorder();
        var local = new PoseStack();
        for (int i = 0; i < SIDES; i++) {
            local.pushPose();
            local.mulPose(Axis.YP.rotationDegrees(i * ANGLE));
            segment(out, local.last());
            local.popPose();
            local.pushPose();
            local.mulPose(Axis.YP.rotationDegrees(i * ANGLE - ANGLE / 2));
            divider(out, local.last());
            local.popPose();
        }
        return out.build();
    }

    private static void segment(QuadRecorder out, PoseStack.Pose pose) {
        float o = (float) (OUTER * Math.tan(Math.PI / SIDES));
        float i = (float) (INNER * Math.tan(Math.PI / SIDES));
        float y = HEIGHT / 2;
        // Outer wall, inner wall, top, bottom.
        out.quad(pose, 0, 0, 1,
                -o, y, OUTER, 0, 0.40625F,
                -o, -y, OUTER, 0, 0.5625F,
                o, -y, OUTER, 0.125F, 0.5625F,
                o, y, OUTER, 0.125F, 0.40625F);
        out.quad(pose, 0, 0, -1,
                i, y, INNER, 0.015625F, 0,
                i, -y, INNER, 0.015625F, 0.15625F,
                -i, -y, INNER, 0.109375F, 0.15625F,
                -i, y, INNER, 0.109375F, 0);
        out.quad(pose, 0, 1, 0,
                -i, y, INNER, 0.015625F, 0.15625F,
                -o, y, OUTER, 0, 0.40625F,
                o, y, OUTER, 0.125F, 0.40625F,
                i, y, INNER, 0.109375F, 0.15625F);
        out.quad(pose, 0, -1, 0,
                -o, -y, OUTER, 0, 0.5625F,
                -i, -y, INNER, 0.015625F, 0.8125F,
                i, -y, INNER, 0.109375F, 0.8125F,
                o, -y, OUTER, 0.125F, 0.5625F);
    }

    private static void divider(QuadRecorder out, PoseStack.Pose pose) {
        float middle = (OUTER - INNER) / 2 + INNER;
        float reach = (OUTER - INNER + PIXEL) / 2;
        float x = PIXEL / 2;
        float y = (HEIGHT + PIXEL) / 2;
        float near = middle - reach;
        float far = middle + reach;
        // Outer, inner, top, bottom, left, right.
        out.quad(pose, 0, 0, 1,
                -x, y, far, 0.265625F, 0.28125F,
                -x, -y, far, 0.265625F, 0.46875F,
                x, -y, far, 0.28125F, 0.46875F,
                x, y, far, 0.28125F, 0.28125F);
        out.quad(pose, 0, 0, -1,
                x, y, near, 0.40625F, 0.28125F,
                x, -y, near, 0.40625F, 0.46875F,
                -x, -y, near, 0.421875F, 0.46875F,
                -x, y, near, 0.421875F, 0.28125F);
        out.quad(pose, 0, 1, 0,
                -x, y, near, 0.265625F, 0,
                -x, y, far, 0.265625F, 0.28125F,
                x, y, far, 0.28125F, 0.28125F,
                x, y, near, 0.28125F, 0);
        out.quad(pose, 0, -1, 0,
                -x, -y, far, 0.28125F, 0,
                -x, -y, near, 0.28125F, 0.28125F,
                x, -y, near, 0.296875F, 0.28125F,
                x, -y, far, 0.296875F, 0);
        out.quad(pose, -1, 0, 0,
                -x, y, near, 0.125F, 0.28125F,
                -x, -y, near, 0.125F, 0.46875F,
                -x, -y, far, 0.265625F, 0.46875F,
                -x, y, far, 0.265625F, 0.28125F);
        out.quad(pose, 1, 0, 0,
                x, y, far, 0.28125F, 0.28125F,
                x, -y, far, 0.28125F, 0.46875F,
                x, -y, near, 0.421875F, 0.46875F,
                x, y, near, 0.421875F, 0.28125F);
    }
}
