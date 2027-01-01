package com.tonywww.slashblade_sendims.client.flywheel;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.vanillin.item.ItemModels;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.function.Consumer;

/**
 * One item in a machine. Vanillin bakes the display transform, centering, material and optional glint
 * into a shared model. Callers supply the pose immediately before ItemRenderer.renderStatic.
 */
public final class DisplayedItem {
    private final VisualizationContext context;
    private final BlockEntity owner;
    private TransformedInstance instance;
    private ItemStack previous = ItemStack.EMPTY;
    private ItemDisplayContext display;
    private boolean visible;
    private int light;
    private int overlay;

    public DisplayedItem(VisualizationContext context, BlockEntity owner) {
        this.context = context;
        this.owner = owner;
    }

    /** Empty slots need no vanilla draw. Leave BEWLRs, tints and dynamic overrides to the original renderer. */
    public static boolean supports(ItemStack stack) {
        return stack.isEmpty() || (!stack.is(Items.TRIDENT) && ItemModels.isSupported(stack));
    }

    public void show(ItemStack stack, ItemDisplayContext display, PoseStack pose,
                     int light, int overlay) {
        if (stack.isEmpty()) {
            hide();
            return;
        }
        boolean changed = instance == null || this.display != display || !ItemStack.matches(previous, stack);
        if (changed) {
            var model = ItemModels.get(owner.getLevel(), stack, display);
            var instancer = context.instancerProvider().instancer(InstanceTypes.TRANSFORMED, model);
            if (instance == null) instance = instancer.createInstance();
            else instancer.stealInstance(instance);
            previous = stack.copy();
            this.display = display;
        }
        if (!visible) {
            instance.setVisible(true);
            visible = true;
            changed = true;
        }
        if (changed || this.light != light || this.overlay != overlay || !instance.pose.equals(pose.last().pose())) {
            this.light = light;
            this.overlay = overlay;
            instance.setTransform(pose);
            instance.light(light);
            instance.overlay(overlay);
            instance.setChanged();
        }
    }

    public void hide() {
        if (visible) {
            visible = false;
            instance.setVisible(false);
        }
    }

    public void collect(Consumer<Instance> consumer) {
        if (visible) consumer.accept(instance);
    }

    public void delete() {
        if (instance != null) instance.delete();
        instance = null;
        visible = false;
        previous = ItemStack.EMPTY;
    }
}
