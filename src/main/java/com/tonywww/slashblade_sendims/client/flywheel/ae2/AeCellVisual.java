package com.tonywww.slashblade_sendims.client.flywheel.ae2;

import appeng.api.implementations.blockentities.IChestOrDrive;
import appeng.api.orientation.BlockOrientation;
import appeng.api.storage.cells.CellState;
import appeng.blockentity.storage.ChestBlockEntity;
import appeng.client.render.model.DriveBakedModel;
import appeng.client.render.tesr.CellLedRenderer;
import appeng.client.render.tesr.ChestBlockEntityRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.flywheel.QuadRecorder;
import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.material.FogShaders;
import dev.engine_room.flywheel.lib.material.Materials;
import dev.engine_room.flywheel.lib.material.SimpleMaterial;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;

final class AeCellVisual<T extends BlockEntity & IChestOrDrive> extends AeVisuals<T> {
    private record Chassis(Item item, BlockState state, Model model) {}
    private static volatile Model led;
    private final int slots;
    private final int[] colors;
    private final Vector3f origin = new Vector3f();
    private BlockOrientation facing;
    private volatile Chassis prepared;
    private Chassis bound;
    private boolean recording;
    private volatile boolean attached;

    AeCellVisual(VisualizationContext context, T be, float tick) {
        super(context, be, tick, be instanceof ChestBlockEntity ? 2 : 10);
        slots = be instanceof ChestBlockEntity ? 1 : 10;
        colors = new int[slots];
    }

    @Override protected void prepare(Object renderer) {
        if (recording || blockEntity.getCellCount() != slots) return;
        attached = true;
        if (blockEntity instanceof ChestBlockEntity chest) {
            var item = chest.getCellItem(0);
            if (item == null) return;
            var state = chest.getBlockState();
            var last = prepared;
            if (relight || last == null || last.item != item || last.state != state) {
                relight = false;
                var mesh = new AeMesh();
                // Let AE2 resolve addon chassis models and rotate cull faces for AO. Discard its
                // separate LED stream. The nested call bypasses preparation while recording is set.
                recording = true;
                try {
                    ((ChestBlockEntityRenderer) renderer).render(chest, 0, new PoseStack(),
                            layer -> layer == CellLedRenderer.RENDER_LAYER ? new QuadRecorder() : mesh,
                            0, OverlayTexture.NO_OVERLAY);
                } finally {
                    recording = false;
                }
                prepared = new Chassis(item, state, mesh.finish(Materials.CUTOUT_UNSHADED_BLOCK));
            }
        }
        if (led == null) {
            for (int i = 0; i < slots; i++) {
                if (blockEntity.getCellStatus(i) == CellState.ABSENT) continue;
                var mesh = new QuadRecorder();
                // CellLedRenderer uses POSITION_COLOR. Record the five faces once, supplying RGB per instance.
                CellLedRenderer.renderLed(blockEntity, i, mesh, new PoseStack(), 0);
                led = mesh.model(SimpleMaterial.builder()
                        .texture(ResourceLocation.fromNamespaceAndPath("minecraft", "textures/misc/white.png"))
                        .mipmap(false).diffuse(false).useLight(false).useOverlay(false).fog(FogShaders.NONE).build());
                break;
            }
        }
    }

    @Override protected boolean draw() {
        if (!attached || blockEntity.getCellCount() != slots) return false;
        if (slots == 1) {
            var chassis = prepared;
            if (relight || chassis == null || chassis.model == null || chassis.item != blockEntity.getCellItem(0)
                    || chassis.state != blockEntity.getBlockState()) return false;
            if (bound != chassis || !shown(1)) {
                show(1, chassis.model).setIdentityTransform()
                        .translate(visualPos.getX(), visualPos.getY(), visualPos.getZ()).setChanged();
                bound = chassis;
            }
        }
        var orientation = BlockOrientation.get(blockEntity);
        boolean powered = blockEntity.isPowered();
        var model = led;
        for (int i = 0; i < slots; i++) {
            var state = blockEntity.getCellStatus(i);
            if (state == CellState.ABSENT) {
                hide(i);
                continue;
            }
            // Both 15.4.12 implementations return false. Leave any addon blink animation with AE2.
            if (model == null || blockEntity.isCellBlinking(i)) return false;
            int color = powered ? state.getStateColor() : 0;
            if (shown(i) && facing == orientation && colors[i] == color) continue;
            if (slots == 1) origin.set(.3125F, .25F, 0);
            else DriveBakedModel.getSlotOrigin(i / 2, i % 2, origin);
            show(i, model).setIdentityTransform()
                    .translate(visualPos.getX() + .5F, visualPos.getY() + .5F, visualPos.getZ() + .5F)
                    .rotate(orientation.getQuaternion()).translate(origin.x - .5F, origin.y - .5F, origin.z - .5F)
                    .colorRgb(color).setChanged();
            colors[i] = color;
        }
        facing = orientation;
        return true;
    }
}
