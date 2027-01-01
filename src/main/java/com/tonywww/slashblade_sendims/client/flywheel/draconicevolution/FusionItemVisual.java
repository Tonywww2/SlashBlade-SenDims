package com.tonywww.slashblade_sendims.client.flywheel.draconicevolution;

import com.brandon3055.brandonscore.api.TimeKeeper;
import com.brandon3055.brandonscore.lib.Vec3I;
import com.brandon3055.draconicevolution.api.crafting.IFusionStateMachine.FusionState;
import com.brandon3055.draconicevolution.blocks.machines.CraftingInjector;
import com.brandon3055.draconicevolution.blocks.tileentity.TileFusionCraftingCore;
import com.brandon3055.draconicevolution.blocks.tileentity.TileFusionCraftingInjector;
import com.brandon3055.draconicevolution.client.handler.ClientEventHandler;
import com.mojang.math.Axis;
import com.tonywww.slashblade_sendims.client.flywheel.DisplayedItem;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.joml.Quaternionf;

abstract class FusionItemVisual<T extends BlockEntity> extends DraconicItemVisual<T> {
    FusionItemVisual(VisualizationContext context, T owner, float partialTick) {
        super(context, owner, partialTick, 1);
    }

    static final class Core extends FusionItemVisual<TileFusionCraftingCore> {
        Core(VisualizationContext context, TileFusionCraftingCore owner, float partialTick) {
            super(context, owner, partialTick);
        }

        @Override
        void display(float partialTick) {
            var stack = DraconicItemVisuals.coreStack(blockEntity);
            if (stack.isEmpty() || !DisplayedItem.supports(stack)) {
                hide(0);
                return;
            }
            var pose = centered();
            pose.scale(0.5F, 0.5F, 0.5F);
            pose.mulPose(Axis.YP.rotationDegrees((TimeKeeper.getClientTick() + partialTick) * 0.8F));
            show(0, stack, pose);
        }
    }

    static final class Injector extends FusionItemVisual<TileFusionCraftingInjector> {
        // Only the renderer may resolve a link. getCore() can create a BE via Level.getBlockEntity.
        private volatile TileFusionCraftingCore linkedCore;

        Injector(VisualizationContext context, TileFusionCraftingInjector owner, float partialTick) {
            super(context, owner, partialTick);
        }

        void resolveCore() {
            var link = blockEntity.corePos.get();
            if (link.y == -9999 || blockEntity.getInjectorStack().isEmpty()) linkedCore = null;
            else if (!matches(linkedCore, link)) linkedCore = blockEntity.getCore();
        }

        private static boolean matches(TileFusionCraftingCore core, Vec3I link) {
            if (core == null || core.isRemoved()) return false;
            var pos = core.getBlockPos();
            return pos.getX() == link.x && pos.getY() == link.y && pos.getZ() == link.z;
        }

        private boolean ingredientVisible() {
            var link = blockEntity.corePos.get();
            if (link.y == -9999) return true;
            // A new or unloaded link stays with DE until resolved. Both getters just read managed fields.
            var core = linkedCore;
            return matches(core, link) && (!core.isCrafting()
                    || core.getFusionState().ordinal() <= FusionState.CHARGING.ordinal());
        }

        @Override
        void display(float partialTick) {
            var stack = blockEntity.getInjectorStack();
            var state = blockEntity.getBlockState();
            if (stack.isEmpty() || !state.hasProperty(CraftingInjector.FACING)
                    || !ingredientVisible() || !DisplayedItem.supports(stack)) {
                hide(0);
                return;
            }
            var facing = state.getValue(CraftingInjector.FACING);
            var pose = centered();
            pose.translate(facing.getStepX() * 0.45, facing.getStepY() * 0.45, facing.getStepZ() * 0.45);
            pose.scale(0.5F, 0.5F, 0.5F);
            if (facing == Direction.DOWN) pose.mulPose(Axis.XP.rotationDegrees(180));
            else if (facing.getAxis() != Direction.Axis.Y) {
                pose.mulPose(new Quaternionf().rotationXYZ(facing.getStepZ() * 90 * Mth.DEG_TO_RAD,
                        0, facing.getStepX() * -90 * Mth.DEG_TO_RAD));
            }
            pose.mulPose(Axis.YP.rotationDegrees((ClientEventHandler.elapsedTicks + partialTick) * -0.8F));
            show(0, stack, pose);
        }
    }
}
