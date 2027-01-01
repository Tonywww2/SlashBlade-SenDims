package com.tonywww.slashblade_sendims.client.flywheel.productivebees;

import cy.jdkdigital.productivebees.client.render.block.FeederBlockEntityRenderer;
import cy.jdkdigital.productivebees.common.block.entity.FeederBlockEntity;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.model.Models;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraftforge.items.IItemHandler;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

final class FeederVisual extends BeeVisual<FeederBlockEntity> {
    FeederVisual(VisualizationContext context, FeederBlockEntity tile, float partialTick) {
        super(context, tile, partialTick);
    }

    @Override
    Layout prepare(IItemHandler slots) {
        return new Tray(slots);
    }

    private record Display(BeeModels.Layer layer, int order, Matrix4f pose) {}

    private final class Tray implements Layout {
        private final Block base = blockEntity.baseBlock;
        private final SlabType slab = blockEntity.getBlockState().getOptionalValue(SlabBlock.TYPE).orElse(null);
        private final ItemStack[] stacks;
        private final List<Display> parts = new ArrayList<>();
        private boolean supported;

        Tray(IItemHandler slots) {
            stacks = new ItemStack[slots.getSlots()];
            int count = 0;
            for (int i = 0; i < stacks.length; i++) {
                stacks[i] = slots.getStackInSlot(i).copy();
                if (!stacks[i].isEmpty()) count++;
            }
            if (slab == null) return;
            var state = (base == null ? Blocks.SMOOTH_STONE_SLAB : base).defaultBlockState();
            if (state.getBlock() instanceof SlabBlock) state = state.setValue(SlabBlock.TYPE, slab);
            if (state.getRenderShape() != RenderShape.MODEL) return;
            var origin = new Matrix4f().translation(visualPos.getX(), visualPos.getY(), visualPos.getZ());
            parts.add(new Display(new BeeModels.Layer(Models.block(state), 0xFFFFFF), 0, origin));
            // Positions are keyed by the occupied count but indexed by the original slot, even with gaps.
            var positions = FeederBlockEntityRenderer.POSITIONS.get(Math.min(3, count));
            for (int i = 0; i < Math.min(3, stacks.length); i++) {
                var stack = stacks[i];
                if (stack.isEmpty()) continue;
                var layers = BeeModels.resolve(level, stack);
                if (layers == null) return;
                var offset = positions.get(i);
                boolean flower = stack.is(ItemTags.FLOWERS);
                var pose = new Matrix4f(origin)
                        .translate(offset.getFirst(), slab == SlabType.BOTTOM ? 0.52F : 1.02F, offset.getSecond())
                        .rotateX((float) Math.toRadians(flower ? 90 : 35 * i))
                        .scale(0.575F, flower ? 0.775F : 0.575F, 0.575F);
                for (int j = 0; j < layers.size(); j++) parts.add(new Display(layers.get(j), j, pose));
            }
            supported = true;
        }

        @Override
        public boolean matches(IItemHandler slots) {
            var state = blockEntity.getBlockState();
            if (base != blockEntity.baseBlock || !state.hasProperty(SlabBlock.TYPE)
                    || slab != state.getValue(SlabBlock.TYPE) || slots.getSlots() != stacks.length) return false;
            for (int i = 0; i < stacks.length; i++) {
                if (!ItemStack.matches(stacks[i], slots.getStackInSlot(i))) return false;
            }
            return true;
        }

        @Override public boolean supported() { return supported; }

        @Override
        public void build(BeeVisual<?> visual) {
            for (var part : parts) visual.add(part.layer, part.order).setTransform(part.pose);
        }
    }
}
