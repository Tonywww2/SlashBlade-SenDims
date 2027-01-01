package com.tonywww.slashblade_sendims.client.flywheel.ae2;

import appeng.blockentity.misc.InscriberBlockEntity;
import appeng.recipes.handlers.InscriberProcessType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tonywww.slashblade_sendims.client.flywheel.DisplayedItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.model.data.ModelData;

/** Selected on the render thread. In particular getTask() writes AE2's recipe cache. */
final class InscriberContents {
    private final ItemStack top, bottom, input, output;
    private final boolean result;
    private final Slot upper, lower, middle;

    InscriberContents(InscriberBlockEntity press, boolean decompressing) {
        var inv = press.getInternalInventory();
        top = inv.getStackInSlot(0).copy();
        bottom = inv.getStackInSlot(1).copy();
        input = inv.getStackInSlot(2).copy();
        output = inv.getStackInSlot(3).copy();
        result = showResult(decompressing);

        boolean showPlates = !result;
        ItemStack center = result ? output : input;
        if (result && output.isEmpty() && !input.isEmpty()) {
            var task = press.getTask();
            if (task != null) {
                showPlates = task.getProcessType() == InscriberProcessType.INSCRIBE;
                center = task.getResultItem().copy();
            }
        }
        upper = Slot.of(showPlates ? top : ItemStack.EMPTY);
        lower = Slot.of(showPlates ? bottom : ItemStack.EMPTY);
        middle = Slot.of(center);
    }

    private boolean showResult(boolean decompressing) {
        return decompressing || (top.isEmpty() && bottom.isEmpty() && input.isEmpty());
    }

    boolean matches(InscriberBlockEntity press, boolean decompressing) {
        var inv = press.getInternalInventory();
        return result == showResult(decompressing)
                && ItemStack.matches(top, inv.getStackInSlot(0))
                && ItemStack.matches(bottom, inv.getStackInSlot(1))
                && ItemStack.matches(input, inv.getStackInSlot(2))
                && ItemStack.matches(output, inv.getStackInSlot(3));
    }

    boolean supported() {
        return upper != null && lower != null && middle != null;
    }

    void show(DisplayedItem topItem, DisplayedItem bottomItem, DisplayedItem centerItem,
              PoseStack pose, float gap, int light) {
        upper.show(topItem, pose, gap, light);
        lower.show(bottomItem, pose, -gap, light);
        middle.show(centerItem, pose, 0, light);
    }

    private record Slot(ItemStack stack, float scale) {
        private static final Slot EMPTY = new Slot(ItemStack.EMPTY, 0);

        static Slot of(ItemStack stack) {
            if (stack.isEmpty()) return EMPTY;
            if (!DisplayedItem.supports(stack)) return null;
            var renderer = Minecraft.getInstance().getItemRenderer();
            var model = renderer.getItemModelShaper().getItemModel(stack);
            var quads = model.getQuads(null, null, RandomSource.create(), ModelData.EMPTY, null);
            return new Slot(stack, quads != null && !quads.isEmpty() ? 5F / 12 : 5F / 6);
        }

        void show(DisplayedItem item, PoseStack pose, float offset, int light) {
            if (stack.isEmpty()) {
                item.hide();
                return;
            }
            pose.pushPose();
            pose.translate(0, offset, 0);
            pose.mulPose(Axis.XP.rotationDegrees(90));
            pose.scale(scale, scale, scale);
            item.show(stack, ItemDisplayContext.FIXED, pose, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
    }
}
