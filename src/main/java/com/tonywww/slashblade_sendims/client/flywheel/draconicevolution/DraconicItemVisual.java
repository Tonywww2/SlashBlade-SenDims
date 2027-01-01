package com.tonywww.slashblade_sendims.client.flywheel.draconicevolution;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.flywheel.DisplayedItem;
import com.tonywww.slashblade_sendims.client.flywheel.RangedVisual;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visual.DynamicVisual;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.visual.SimpleDynamicVisual;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.concurrent.atomic.AtomicReferenceArray;
import java.util.function.Consumer;

abstract class DraconicItemVisual<T extends BlockEntity> extends RangedVisual<T> implements SimpleDynamicVisual {
    private final DisplayedItem[] items;
    private final AtomicReferenceArray<ItemStack> shown;
    // Flywheel schedules light updates and dynamic visuals independently. Only the frame owns the items.
    private volatile int light;
    int frameLight;
    private boolean published;

    DraconicItemVisual(VisualizationContext context, T owner, float partialTick, int slots) {
        super(context, owner, partialTick);
        items = new DisplayedItem[slots];
        shown = new AtomicReferenceArray<>(slots);
        light = computePackedLight();
    }

    @Override
    protected final int viewDistance() {
        return 64;
    }

    @Override
    protected final void rangeChanged() {
        if (!near) hideAll();
    }

    @Override
    public final void updateLight(float partialTick) {
        light = computePackedLight();
    }

    @Override
    public final void beginFrame(DynamicVisual.Context context) {
        if (!near) return;
        if (blockEntity.isRemoved()) {
            hideAll();
            return;
        }
        frameLight = light;
        display(context.partialTick());
        if (!published) {
            DraconicItemVisuals.ACTIVE.put(blockEntity, this);
            published = true;
        }
    }

    abstract void display(float partialTick);

    final boolean shows(int index, ItemStack stack) {
        return index >= 0 && index < shown.length() && shown.get(index) == stack;
    }

    void hideAll() {
        hideFrom(0);
    }

    final PoseStack centered() {
        var pose = new PoseStack();
        pose.translate(visualPos.getX() + 0.5, visualPos.getY() + 0.5, visualPos.getZ() + 0.5);
        return pose;
    }

    final void show(int index, ItemStack stack, PoseStack pose) {
        var item = items[index];
        if (item == null) items[index] = item = new DisplayedItem(visualizationContext, blockEntity);
        item.show(stack, ItemDisplayContext.FIXED, pose, frameLight, OverlayTexture.NO_OVERLAY);
        if (shown.get(index) != stack) shown.set(index, stack);
    }

    final void hide(int index) {
        if (shown.get(index) == null) return;
        items[index].hide();
        shown.set(index, null);
    }

    final void hideFrom(int first) {
        for (int i = first; i < items.length; i++) hide(i);
    }

    @Override
    public final void collectCrumblingInstances(Consumer<Instance> consumer) {
        for (int i = 0; i < items.length; i++) {
            if (shown.get(i) != null) items[i].collect(consumer);
        }
    }

    @Override
    protected final void _delete() {
        DraconicItemVisuals.ACTIVE.remove(blockEntity, this);
        for (var item : items) if (item != null) item.delete();
    }
}
