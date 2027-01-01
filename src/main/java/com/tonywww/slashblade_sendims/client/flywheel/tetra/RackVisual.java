package com.tonywww.slashblade_sendims.client.flywheel.tetra;

import com.google.common.collect.MapMaker;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tonywww.slashblade_sendims.client.flywheel.DisplayedItem;
import com.tonywww.slashblade_sendims.client.flywheel.RangedVisual;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visual.DynamicVisual;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.api.visualization.VisualizerRegistry;
import dev.engine_room.flywheel.lib.visual.SimpleDynamicVisual;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import mods.flammpfeil.slashblade.item.ItemSlashBlade;
import net.minecraft.core.Direction;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraftforge.items.IItemHandler;
import se.mickelus.tetra.blocks.rack.RackBlock;
import se.mickelus.tetra.blocks.rack.RackTile;
import se.mickelus.tetra.items.modular.IModularItem;

import java.util.Objects;
import java.util.concurrent.ConcurrentMap;
import java.util.function.Consumer;

public final class RackVisual extends RangedVisual<RackTile> implements SimpleDynamicVisual {
    private static final ConcurrentMap<RackTile, RackVisual> ACTIVE =
            new MapMaker().weakKeys().weakValues().makeMap();

    private final Slot[] slots = new Slot[RackTile.inventorySize];
    // RackTile owns one final ItemStackHandler. Only the TESR resolves its LazyOptional and
    // checks support. Flywheel validates each selected stack again before submitting it.
    private volatile IItemHandler inventory;
    private volatile int overlay;
    private int lastOverlay;
    private volatile boolean relight = true;
    private Direction facing;
    private int light;

    public static void register(boolean enabled) {
        if (enabled) {
            SimpleBlockEntityVisualizer.builder(RackTile.type).factory(RackVisual::new)
                    .neverSkipVanillaRender().apply();
        } else {
            VisualizerRegistry.setVisualizer(RackTile.type, null);
        }
    }

    private RackVisual(VisualizationContext context, RackTile rack, float partialTick) {
        super(context, rack, partialTick);
        for (int i = 0; i < slots.length; i++) slots[i] = new Slot(new DisplayedItem(context, rack));
        ACTIVE.put(rack, this);
    }

    /** Fast path before RackTESR allocates its capability callback and transforms. */
    public static boolean showsAll(RackTile rack, int overlay) {
        var visual = ACTIVE.get(rack);
        if (visual == null) return false;
        if (visual.overlay != overlay) visual.overlay = overlay;
        var handler = visual.inventory;
        if (handler == null || handler.getSlots() != visual.slots.length) return false;
        for (int i = 0; i < visual.slots.length; i++) {
            var stack = handler.getStackInSlot(i);
            var slot = visual.slots[i];
            if (stack.isEmpty()) slot.clear();
            else if (!slot.shows(stack)) return false;
        }
        return true;
    }

    /** Tetra resolves its lazy handler on the render thread. Only suppress slots submitted this frame. */
    public static boolean shows(RackTile rack, IItemHandler handler, int index, ItemStack stack) {
        var visual = ACTIVE.get(rack);
        if (visual == null || index < 0 || index >= visual.slots.length) return false;
        if (visual.inventory != handler) visual.inventory = handler;
        var slot = visual.slots[index];
        if (slot.shows(stack)) return true;
        slot.select(stack);
        return false;
    }

    @Override
    protected int viewDistance() {
        return 64;
    }

    @Override
    protected void rangeChanged() {
        if (!near) hide();
    }

    @Override
    public void updateLight(float partialTick) {
        // Light updates can run in parallel with beginFrame.
        relight = true;
    }

    @Override
    public void beginFrame(DynamicVisual.Context context) {
        var handler = inventory;
        if (!near || handler == null) return;
        var state = blockEntity.getBlockState();
        if (blockEntity.isRemoved() || !state.hasProperty(RackBlock.facingProp)) {
            hide();
            return;
        }

        var direction = state.getValue(RackBlock.facingProp);
        int frameOverlay = overlay;
        boolean changed = direction != facing || frameOverlay != lastOverlay;
        if (relight || facing == null) {
            relight = false;
            int packed = computePackedLight();
            changed |= light != packed;
            light = packed;
        }
        facing = direction;
        lastOverlay = frameOverlay;
        for (int i = 0; i < slots.length; i++) {
            var slot = slots[i];
            var selected = slot.selected;
            if (selected == null || i >= handler.getSlots() || !selected.matches(handler.getStackInSlot(i))) {
                slot.hide();
                continue;
            }
            if (changed || slot.displayed != selected) {
                slot.item.show(selected.snapshot, ItemDisplayContext.FIXED, pose(direction, i, selected.snapshot),
                        light, frameOverlay);
                slot.displayed = selected;
            }
        }
    }

    private PoseStack pose(Direction direction, int index, ItemStack stack) {
        var pose = new PoseStack();
        pose.translate(visualPos.getX(), visualPos.getY(), visualPos.getZ());
        pose.translate(.5 - direction.getStepX() * .36, .7, .5 - direction.getStepZ() * .36);
        pose.scale(.5F, .5F, .5F);
        var side = direction.getCounterClockWise();
        pose.translate(side.getStepX() * (index - .5), 0, side.getStepZ() * (index - .5));
        pose.mulPose(direction.getRotation());
        pose.mulPose(Axis.XP.rotationDegrees(-90));
        pose.mulPose(Axis.YP.rotationDegrees(180));
        var item = stack.getItem();
        if (item instanceof SwordItem || item instanceof CrossbowItem) {
            pose.translate(0, -.2, 0);
            pose.mulPose(Axis.ZP.rotationDegrees(item instanceof SwordItem ? 135 : 225));
        } else {
            // RackTESR uses the same angle for both isGui3d branches.
            pose.mulPose(Axis.ZP.rotationDegrees(-45));
        }
        return pose;
    }

    private void hide() {
        for (var slot : slots) slot.hide();
        facing = null;
    }

    @Override
    public void collectCrumblingInstances(Consumer<Instance> consumer) {
        for (var slot : slots) slot.item.collect(consumer);
    }

    @Override
    protected void _delete() {
        ACTIVE.remove(blockEntity, this);
        for (var slot : slots) slot.item.delete();
    }

    private record Selection(ItemStack live, ItemStack snapshot) {
        boolean matches(ItemStack stack) {
            // Forge's ItemStack.matches can serialize both capability providers. Never run
            // arbitrary serializers on the live stack from a Flywheel frame worker.
            return live == stack && snapshot.getItem() == stack.getItem()
                    && snapshot.getCount() == stack.getCount() && Objects.equals(snapshot.getTag(), stack.getTag());
        }
    }

    private static final class Slot {
        final DisplayedItem item;
        private ItemStack rejected;
        private volatile Selection selected;
        private volatile Selection displayed;

        Slot(DisplayedItem item) {
            this.item = item;
        }

        boolean shows(ItemStack stack) {
            var current = displayed;
            return current != null && current.live == stack;
        }

        void clear() {
            rejected = null;
            if (selected != null) selected = null;
        }

        void select(ItemStack stack) {
            if (stack.isEmpty()) {
                clear();
                return;
            }
            var previous = selected;
            if (stack == rejected || (previous != null && previous.matches(stack))) return;
            var type = stack.getItem();
            // SlashBladeModularItem also extends ItemSlashBlade, which is itself a SwordItem.
            if (type instanceof ItemSlashBlade || type instanceof IModularItem
                    || !DisplayedItem.supports(stack)) {
                rejected = stack;
                selected = null;
            } else {
                rejected = null;
                selected = new Selection(stack, stack.copy());
            }
        }

        void hide() {
            if (displayed == null) return;
            item.hide();
            displayed = null;
        }
    }
}
