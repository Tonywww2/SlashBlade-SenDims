package com.tonywww.slashblade_sendims.client.flywheel.showcase;

import com.brandon3055.draconicevolution.blocks.tileentity.TileDislocatorPedestal;
import com.brandon3055.draconicevolution.blocks.tileentity.TileEntityDetector;
import com.tonywww.slashblade_sendims.client.flywheel.DisplayedItem;
import com.tonywww.slashblade_sendims.client.flywheel.RangedVisual;
import com.tonywww.slashblade_sendims.client.flywheel.showcase.ShowcaseVisuals.Motion;
import com.tonywww.slashblade_sendims.mixin.flywheelshowcase.ChamberAccessor;
import com.tonywww.slashblade_sendims.mixin.flywheelshowcase.ChargingStationAccessor;
import com.tonywww.slashblade_sendims.mixin.flywheelshowcase.UmaPedestalAccessor;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.api.visual.DynamicVisual;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.visual.SimpleDynamicVisual;
import dev.engine_room.vanillin.item.ItemModels;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Arrays;
import java.util.function.Consumer;

/** Only the BER looks up models. The frame task owns all mutable instance state. */
final class ShowcaseVisual extends RangedVisual<BlockEntity> implements SimpleDynamicVisual {
    private record Contents(ItemStack[] stacks, Model[] models, int count) {}
    private final Motion motion;
    private final BlockPos.MutableBlockPos lightPos = new BlockPos.MutableBlockPos();
    private ItemStack fixed = ItemStack.EMPTY;
    private volatile Contents prepared;
    private volatile boolean drawing;
    private volatile boolean relight = true;
    private boolean published;
    private Contents bound;
    private TransformedInstance[] parts = new TransformedInstance[0];
    private int light;
    private float lastTime = Float.NaN;
    private float lastPitch;
    private int chamberX, chamberY, chamberZ, chamberSize;

    ShowcaseVisual(VisualizationContext context, BlockEntity be, float tick, Motion motion) {
        super(context, be, tick);
        this.motion = motion;
    }

    @Override protected int viewDistance() { return 64; }
    @Override protected void rangeChanged() { if (!near) hide(); }
    @Override public void updateLight(float tick) { relight = true; }

    private int slots() {
        return switch (motion) {
            case ENERGIZER -> blockEntity instanceof Container && blockEntity.getBlockState().hasProperty(BlockStateProperties.LIT)
                    && blockEntity.getBlockState().getValue(BlockStateProperties.LIT) ? 1 : 0;
            case STATION -> blockEntity instanceof ChargingStationAccessor ? 1 : 0;
            case UMA -> blockEntity instanceof UmaPedestalAccessor ? 1 : 0;
            case ALTAR -> blockEntity instanceof Container container ? container.getContainerSize() : 0;
            case CHAMBER -> blockEntity instanceof ChamberAccessor chamber && chamber.sdbf$size() > 0
                    && chamber.sdbf$glass() ? chamber.sdbf$items().size() : 0;
            case DETECTOR -> ((TileEntityDetector) blockEntity).isAdvanced() ? 0 : 1;
            default -> 1;
        };
    }

    private ItemStack stack(int i) {
        return switch (motion) {
            case ENERGIZER, ALTAR -> ((Container) blockEntity).getItem(i);
            case STATION -> ((ChargingStationAccessor) blockEntity).sdbf$items().getStackInSlot(0);
            case UMA -> ((UmaPedestalAccessor) blockEntity).sdbf$storedItem();
            case CHAMBER -> ((ChamberAccessor) blockEntity).sdbf$items().get(i);
            case DISLOCATOR -> ((TileDislocatorPedestal) blockEntity).itemHandler.getStackInSlot(0);
            default -> fixed;
        };
    }

    private boolean matches(Contents snapshot, int slots) {
        if (snapshot == null || snapshot.stacks.length != slots) return false;
        for (int i = 0; i < slots; i++) if (!ItemStack.matches(snapshot.stacks[i], stack(i))) return false;
        return true;
    }

    /** Keep the complete original pass on transition frames and for mixed unsupported inventories. */
    boolean replaces(Item item) {
        if (drawing) return true;
        int slots = slots();
        if (!near || slots == 0) return false;
        if (motion == Motion.OBELISK && fixed.isEmpty()) {
            if (item == null) item = ForgeRegistries.ITEMS.getValue(ResourceLocation.fromNamespaceAndPath("enderio", "experience_rod"));
            if (item == null) return false;
            fixed = new ItemStack(item);
        } else if (motion == Motion.DETECTOR && fixed.isEmpty()) fixed = new ItemStack(Items.ENDER_EYE);
        if (matches(prepared, slots)) return false;
        ItemStack[] stacks = new ItemStack[slots];
        Model[] models = new Model[slots];
        int count = 0;
        boolean supported = true;
        for (int i = 0; i < slots; i++) {
            var stack = stacks[i] = stack(i).copy();
            if (stack.isEmpty()) {
                // Unlike the altar, the chamber positions even empty entries by their list index.
                if (motion == Motion.CHAMBER) supported = false;
                continue;
            }
            if (!DisplayedItem.supports(stack)) {
                supported = false;
                continue;
            }
            // Both obelisks and the pressure chamber pass leftHand=true. Mirrored transforms need vanilla.
            if (motion == Motion.OBELISK || motion == Motion.CHAMBER) {
                var transform = ItemModels.getModel(stack).getTransforms().getTransform(motion.display);
                if (transform.translation.x != 0 || transform.rotation.y % 180 != 0 || transform.rotation.z % 180 != 0
                        || transform.rightRotation.y % 180 != 0 || transform.rightRotation.z % 180 != 0) {
                    supported = false;
                    continue;
                }
            }
            var model = ItemModels.get(level, stack, motion.display);
            if (model == null || model.meshes().isEmpty()) supported = false;
            else models[count++] = model;
        }
        prepared = new Contents(stacks, models, supported ? count : 0);
        return false;
    }

    @Override public void beginFrame(DynamicVisual.Context context) {
        if (!published) {
            ShowcaseVisuals.ACTIVE.put(blockEntity, this);
            published = true;
        }
        var content = prepared;
        if (!near || blockEntity.isRemoved() || content == null || content.count == 0 || !matches(content, slots())) {
            hide();
            return;
        }
        float partial = context.partialTick();
        float time = level.getGameTime() + partial;
        float pitch = 0;
        float height = 0;
        int packed = light;
        boolean moved = false;
        if (relight || !drawing) {
            relight = false;
            packed = computePackedLight();
        }
        switch (motion) {
            case ENERGIZER -> {
                packed = LevelRenderer.getLightColor(level, lightPos.set(pos.getX(), pos.getY() + 1, pos.getZ()));
                height = (float) (1.6 + Math.sin(time / 8D) / 8D);
            }
            case STATION -> {
                long millis = Util.getMillis();
                height = .5F + (float) Math.sin(millis / 600D) * .06F;
                time = millis % 3600 / 10F;
            }
            case OBELISK -> {
                var player = Minecraft.getInstance().player;
                if (player == null) { hide(); return; }
                var at = player.position();
                time = -(float) (Mth.atan2(at.z - pos.getZ() - .5, at.x - pos.getX() - .5) * 180 / Math.PI + 90);
            }
            case UMA -> time = (((UmaPedestalAccessor) blockEntity).sdbf$animationTime() + partial) / 20F;
            case DISLOCATOR -> time = -((TileDislocatorPedestal) blockEntity).rotation.get() * 22.5F;
            case DETECTOR -> {
                var detector = (TileEntityDetector) blockEntity;
                time = Mth.lerp(partial, detector.lastLookYaw, detector.lookYaw);
                pitch = Mth.lerp(partial, detector.lastLookPitch, detector.lookPitch);
            }
            case CHAMBER -> {
                var chamber = (ChamberAccessor) blockEntity;
                moved = chamberX != chamber.sdbf$x() || chamberY != chamber.sdbf$y()
                        || chamberZ != chamber.sdbf$z() || chamberSize != chamber.sdbf$size();
                if (moved) {
                    chamberX = chamber.sdbf$x();
                    chamberY = chamber.sdbf$y();
                    chamberZ = chamber.sdbf$z();
                    chamberSize = chamber.sdbf$size();
                }
                int half = chamberSize / 2;
                packed = LevelRenderer.getLightColor(level, lightPos.set(chamberX + half, chamberY + 1, chamberZ + half));
            }
        }
        if (drawing && bound == content && packed == light && time == lastTime && pitch == lastPitch
                && !moved) return;
        if (bound != content) bind(content);
        int index = 0;
        for (var stack : content.stacks) {
            if (stack.isEmpty()) continue;
            var part = parts[index];
            if (!drawing) part.setVisible(true);
            part.setIdentityTransform().translate(visualPos.getX(), visualPos.getY(), visualPos.getZ());
            transform(part, stack, index++, content.count, time, pitch, height);
            part.overlay(motion == Motion.DETECTOR ? packed : OverlayTexture.NO_OVERLAY);
            part.light(packed).setChanged();
        }
        light = packed;
        lastTime = time;
        lastPitch = pitch;
        if (!drawing) drawing = true;
    }

    private void transform(TransformedInstance part, ItemStack stack, int i, int count, float time, float pitch, float height) {
        final float rad = (float) (Math.PI / 180);
        switch (motion) {
            case ENERGIZER -> part.translate(.5F, height, .5F).rotateY(time * 4 * rad);
            case STATION -> part.translate(.5F, height, .5F).rotateY((float) Math.toRadians(time)).scale(.7F, .7F, .7F);
            case OBELISK -> part.translate(.5F, .75F, .5F).scale(.5F, .5F, .5F).rotateY(time * rad);
            case UMA -> part.translate(.5F, 1.5F + (Mth.sin(time) * .1F + .1F), .5F).rotateY(time).scale(.6F, .6F, .6F);
            case ALTAR -> {
                float angle = 6.2831855F * i / count;
                float radius = count == 1 ? 0 : .22F;
                float size = stack.getItem() instanceof BlockItem ? .48F : .38F;
                part.translate((float) (.5 + Math.cos(angle) * radius), (float) (1.03 + Math.sin((time + i * 13F) / 8F) * .03),
                                (float) (.5 + Math.sin(angle) * radius))
                        .scale(size, size, size).rotateY((time * 3 + i * 45) * rad);
            }
            case CHAMBER -> {
                float half = chamberSize * .5F;
                part.translate(chamberX - pos.getX() + half, chamberY - pos.getY() + 1.1F,
                                chamberZ - pos.getZ() + half)
                        .rotateY(i * (360F / count) * rad)
                        .translate(count == 1 ? 0 : .33F * (chamberSize - 2), .2F + Mth.sin(time / 10 % 360) * .01F, 0)
                        .rotateY((time / 2 % 360) * rad).scale(.5F, .5F, .5F);
            }
            case DISLOCATOR -> part.translate(.5F, .5F, .5F).rotateY(time * rad)
                    .translate(0, .29F, .02F).scale(.5F, .5F, .5F).rotateX(-67.5F * rad);
            case DETECTOR -> part.translate(.5F, .73F, .5F).scale(.35F, .35F, .35F)
                    .rotateY(time * rad).rotateX(pitch * rad);
        }
    }

    private void bind(Contents content) {
        // Charging can change NBT every tick while retaining exactly the same item model.
        for (int i = content.count; i < parts.length; i++) parts[i].delete();
        if (parts.length != content.count) parts = Arrays.copyOf(parts, content.count);
        for (int i = 0; i < parts.length; i++) {
            if (parts[i] != null && bound.models[i] == content.models[i]) continue;
            var instancer = instancerProvider().instancer(InstanceTypes.TRANSFORMED, content.models[i]);
            if (parts[i] == null) parts[i] = instancer.createInstance();
            else instancer.stealInstance(parts[i]);
        }
        bound = content;
    }

    private void hide() {
        if (!drawing) return;
        for (var part : parts) part.setVisible(false);
        drawing = false;
    }

    @Override public void collectCrumblingInstances(Consumer<Instance> consumer) {
        if (drawing) for (var part : parts) consumer.accept(part);
    }

    @Override protected void _delete() {
        ShowcaseVisuals.ACTIVE.remove(blockEntity, this);
        for (var part : parts) part.delete();
    }
}
