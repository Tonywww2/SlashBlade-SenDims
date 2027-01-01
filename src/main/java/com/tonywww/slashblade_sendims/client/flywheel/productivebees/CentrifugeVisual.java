package com.tonywww.slashblade_sendims.client.flywheel.productivebees;

import cy.jdkdigital.productivebees.ProductiveBeesConfig;
import cy.jdkdigital.productivebees.common.block.entity.CentrifugeBlockEntity;
import cy.jdkdigital.productivebees.common.item.Honeycomb;
import dev.engine_room.vanillin.item.ItemModels;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import org.joml.Matrix4f;

import java.util.List;

/** Slot 1 spins in 50 ms steps, independent of recipe progress, on both versions of the machine. */
final class CentrifugeVisual<T extends CentrifugeBlockEntity> extends BeeVisual<T> {
    private final Matrix4f rotation = new Matrix4f();
    private final Matrix4f pose = new Matrix4f();
    private long lastStep;
    private Rotor rotor;

    CentrifugeVisual(VisualizationContext context, T tile, float partialTick) {
        super(context, tile, partialTick);
    }

    @Override
    Layout prepare(IItemHandler slots) {
        return new Rotor(slots);
    }

    @Override
    void discarded() {
        rotor = null;
    }

    @Override
    void animate(boolean changed) {
        long step = System.currentTimeMillis() / 50 % 360;
        if (!changed && step == lastStep) return;
        lastStep = step;
        if (rotor.positions.length == 0) return;
        rotation.translation(visualPos.getX() + 0.5F, visualPos.getY() + 0.6375F, visualPos.getZ() + 0.5F)
                .rotateY((float) Math.toRadians(-step));
        for (int i = 0; i < rotor.positions.length; i++) {
            rotation.mul(rotor.positions[i], pose);
            for (var layer : rotor.instances[i]) layer.setTransform(pose).setChanged();
        }
    }

    private final class Rotor implements Layout {
        private final boolean enabled = ProductiveBeesConfig.CLIENT.renderCombsInCentrifuge.get();
        private final ItemStack input;
        private final boolean fixedComb;
        private final List<BeeModels.Layer> layers;
        private final Matrix4f[] positions;
        private final TransformedInstance[][] instances;

        Rotor(IItemHandler slots) {
            input = enabled ? slots.getStackInSlot(1).copy() : ItemStack.EMPTY;
            layers = BeeModels.resolve(level, input);
            fixedComb = layers != null && input.getItem() instanceof Honeycomb
                    && ItemModels.getModel(input).getOverrides() == ItemOverrides.EMPTY;
            int count = layers == null ? 0 : copies(input);
            positions = new Matrix4f[count];
            instances = new TransformedInstance[count][];
            for (int i = 0; i < count; i++) {
                positions[i] = new Matrix4f().rotationY((float) (2 * Math.PI * i / count))
                        .translate(0, 0, 0.25F).rotateY((float) (Math.PI / 2)).scale(0.35F);
            }
        }

        private static int copies(ItemStack stack) {
            int n = stack.getCount();
            return n <= 20 ? n : 20 + (n - 20 + 3) / 4;
        }

        @Override
        public boolean matches(IItemHandler slots) {
            if (enabled != ProductiveBeesConfig.CLIENT.renderCombsInCentrifuge.get()) return false;
            if (!enabled) return true;
            var current = slots.getStackInSlot(1);
            // Comb layers do not depend on stack size. Keep the ring through count changes
            // in the same four-comb bucket, unless the item has a count-sensitive override.
            return (input.getCount() == current.getCount() || (fixedComb && copies(input) == copies(current)))
                    && ItemStack.isSameItemSameTags(input, current);
        }

        @Override public boolean supported() { return layers != null; }

        @Override
        public void build(BeeVisual<?> visual) {
            for (int i = 0; i < positions.length; i++) {
                instances[i] = new TransformedInstance[layers.size()];
                for (int j = 0; j < layers.size(); j++) instances[i][j] = visual.add(layers.get(j), j);
            }
            rotor = this;
        }
    }
}
