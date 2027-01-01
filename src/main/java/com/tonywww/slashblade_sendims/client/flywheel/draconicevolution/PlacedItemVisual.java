package com.tonywww.slashblade_sendims.client.flywheel.draconicevolution;

import com.brandon3055.draconicevolution.blocks.PlacedItem;
import com.brandon3055.draconicevolution.blocks.tileentity.TilePlacedItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tonywww.slashblade_sendims.client.flywheel.DisplayedItem;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;

final class PlacedItemVisual extends DraconicItemVisual<TilePlacedItem> {
    private final ItemStack[] ordered;
    private final ItemStack[] snapshots;
    private final int[] rotations;
    private final boolean[] supported;
    private Direction lastFacing;
    private boolean toolMode;
    private int lastLight;
    private int count;

    PlacedItemVisual(VisualizationContext context, TilePlacedItem owner, float partialTick) {
        super(context, owner, partialTick, owner.rotation.length);
        ordered = new ItemStack[owner.rotation.length];
        snapshots = new ItemStack[ordered.length];
        rotations = new int[ordered.length];
        supported = new boolean[ordered.length];
    }

    @Override
    void hideAll() {
        super.hideAll();
        lastFacing = null;
    }

    @Override
    void display(float partialTick) {
        var state = blockEntity.getBlockState();
        if (!state.hasProperty(PlacedItem.FACING)) {
            hideAll();
            return;
        }
        var facing = state.getValue(PlacedItem.FACING);
        boolean tool = blockEntity.toolMode.get();
        boolean changed = facing != lastFacing || tool != toolMode || lastLight != frameLight;
        // DE visits nonempty slots backwards. Keep both the live reference used by the renderer
        // and a snapshot so in-place count or tag edits invalidate the cached model too.
        var inventory = blockEntity.itemHandler;
        int size = 0;
        for (int slot = inventory.getSlots() - 1; slot >= 0 && size < ordered.length; --slot) {
            var stack = inventory.getStackInSlot(slot);
            if (stack.isEmpty()) continue;

            int i = size++;
            if (ordered[i] != stack || !ItemStack.matches(snapshots[i], stack)) {
                ordered[i] = stack;
                snapshots[i] = stack.copy();
                supported[i] = DisplayedItem.supports(stack);
                changed = true;
            }
            int rotation = blockEntity.rotation[i].get();
            if (rotations[i] != rotation) {
                rotations[i] = rotation;
                changed = true;
            }
        }
        if (!changed && size == count) return;
        for (int i = size; i < count; i++) {
            hide(i);
            ordered[i] = snapshots[i] = null;
        }
        count = size;
        lastFacing = facing;
        lastLight = frameLight;
        toolMode = tool;
        if (count == 0) return;

        float scale = count == 1 && toolMode ? 0.875F : 0.4375F;
        var pose = centered();
        rotateToSide(facing, pose);
        for (int i = 0; i < count; i++) {
            var stack = ordered[i];
            if (supported[i]) {
                boolean block = stack.getItem() instanceof BlockItem;
                pose.pushPose();
                pose.translate(PlacedItem.getXOffset(i, count), block ? -0.3125 : -0.5 + 0.034375 * scale,
                        PlacedItem.getZOffset(i, count));
                pose.mulPose(Axis.YP.rotationDegrees(rotations[i] * -22.5F));
                if (!block || facing.getAxis() != Direction.Axis.Y) pose.mulPose(Axis.XP.rotationDegrees(90));
                float itemScale = block ? 0.75F : scale;
                pose.scale(itemScale, itemScale, itemScale);
                show(i, stack, pose);
                pose.popPose();
            } else {
                hide(i);
            }
            // Even a slot drawn by DE contributes its depth offset to the following items.
            pose.translate(0F, 0.00005F, 0F);
        }
    }

    private static void rotateToSide(Direction facing, PoseStack pose) {
        switch (facing) {
            case DOWN -> pose.mulPose(Axis.XP.rotationDegrees(180));
            case NORTH -> pose.mulPose(Axis.XN.rotationDegrees(90));
            case SOUTH -> pose.mulPose(new Quaternionf().rotationXYZ(-Mth.HALF_PI, 0, Mth.PI));
            case WEST -> pose.mulPose(new Quaternionf().rotationXYZ(-Mth.HALF_PI, 0, Mth.HALF_PI));
            case EAST -> pose.mulPose(new Quaternionf().rotationXYZ(-Mth.HALF_PI, 0, -Mth.HALF_PI));
            case UP -> { }
        }
    }
}
