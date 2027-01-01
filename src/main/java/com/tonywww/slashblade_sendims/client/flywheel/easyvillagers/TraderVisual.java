package com.tonywww.slashblade_sendims.client.flywheel.easyvillagers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tonywww.slashblade_sendims.client.flywheel.RangedVisual;
import com.tonywww.slashblade_sendims.mixin.easyvillagers.VillagerTileentityAccessor;
import de.maxhenkel.easyvillagers.Main;
import de.maxhenkel.easyvillagers.blocks.TraderBlock;
import de.maxhenkel.easyvillagers.blocks.tileentity.ModTileEntities;
import de.maxhenkel.easyvillagers.blocks.tileentity.TraderTileentityBase;
import de.maxhenkel.easyvillagers.blocks.tileentity.render.TraderRenderer;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.api.visualization.VisualizerRegistry;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.model.Models;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.GrindstoneBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * The villager and workstation inside a trader or auto trader. Neither moves, so instances are only written when
 * the contents, the light or the view range change. The villager entity itself is never created for drawing.
 */
public final class TraderVisual<T extends TraderTileentityBase> extends RangedVisual<T> {
    private static final float SCALE = 0.45F;

    private final List<TransformedInstance> villager = new ArrayList<>(4);
    private final List<TransformedInstance> workstation = new ArrayList<>(2);
    private ItemStack seenStack = ItemStack.EMPTY;
    @Nullable private VillagerLook stored;
    @Nullable private VillagerLook shown;
    private Block block = Blocks.AIR;
    /** The original renderer is drawing this trader. */
    private boolean original;

    private TraderVisual(VisualizationContext context, T blockEntity, float partialTick) {
        super(context, blockEntity, partialTick);
        original = needsOriginal(blockEntity);
        if (near) nearTick();
    }

    public static void register(boolean enabled) {
        // Easy Villagers registers no renderer at all when this is off.
        enabled &= Main.CLIENT_CONFIG.renderBlockContents.get();
        register(ModTileEntities.TRADER.get(), enabled);
        register(ModTileEntities.AUTO_TRADER.get(), enabled);
    }

    private static <T extends TraderTileentityBase> void register(BlockEntityType<T> type, boolean enabled) {
        if (!enabled) {
            VisualizerRegistry.setVisualizer(type, null);
            return;
        }
        SimpleBlockEntityVisualizer.builder(type)
                .factory((context, trader, partialTick) -> new TraderVisual<>(context, trader, partialTick))
                .skipVanillaRender(trader -> !needsOriginal(trader))
                .apply();
    }

    private static boolean needsOriginal(TraderTileentityBase trader) {
        return needsOriginal(VillagerLook.read(((VillagerTileentityAccessor) trader).sdbf$villager()), trader.getWorkstation());
    }

    // Items on the villager and workstations drawn by an item renderer have no static model.
    private static boolean needsOriginal(@Nullable VillagerLook look, Block block) {
        return look != null && look.equipped()
                || workstationState(block).getRenderShape() == RenderShape.ENTITYBLOCK_ANIMATED
                || topState(block).getRenderShape() == RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    protected int viewDistance() {
        return Main.CLIENT_CONFIG.blockRenderDistance.get();
    }

    @Override
    protected void rangeChanged() {
        for (var instance : villager) instance.setVisible(near);
        for (var instance : workstation) instance.setVisible(near);
    }

    @Override
    protected void nearTick() {
        var contents = (VillagerTileentityAccessor) blockEntity;
        var stack = contents.sdbf$villager();
        if (stack != seenStack) {
            seenStack = stack;
            stored = VillagerLook.read(stack);
        }
        var look = stored == null ? null : stored.with(contents.sdbf$villagerEntity());
        var station = blockEntity.getWorkstation();

        boolean wasOriginal = original;
        original = needsOriginal(look, station);
        boolean switched = original != wasOriginal;
        if (switched) rebuildSection();

        if (switched || (look == null ? shown != null : !look.sameModel(shown))) {
            shown = look;
            buildVillager();
        }
        if (switched || station != block) {
            block = station;
            buildWorkstation();
        }
    }

    /** Block entities only move between Flywheel and their own renderer when their section is rebuilt. */
    private void rebuildSection() {
        var section = SectionPos.of(pos);
        var minecraft = Minecraft.getInstance();
        minecraft.tell(() -> minecraft.levelRenderer.setSectionDirty(section.x(), section.y(), section.z()));
    }

    private void buildVillager() {
        clear(villager);
        if (shown == null || original) return;
        var pose = contentsPose();
        pose.translate(0, 0, -0.25F);
        pose.scale(SCALE, SCALE, SCALE);
        if (shown.upsideDown()) {
            pose.translate(0, EntityType.VILLAGER.getHeight() * (shown.baby() ? 0.5F : 1) + 0.1F, 0);
            pose.mulPose(Axis.ZP.rotationDegrees(180));
        }
        if (shown.baby()) pose.scale(0.5F, 0.5F, 0.5F);
        var layers = VillagerModels.layers(shown);
        for (int i = 0; i < layers.size(); i++) add(villager, layers.get(i), i, pose);
    }

    private void buildWorkstation() {
        clear(workstation);
        if (block == Blocks.AIR || original) return;
        var pose = contentsPose();
        pose.translate(0, 0, 0.125F);
        pose.translate(-0.5F, 0, -0.5F);
        pose.scale(SCALE, SCALE, SCALE);
        pose.translate((1 / SCALE - 1) / 2, 0, (1 / SCALE - 1) / 2);
        var transform = TraderRenderer.TRANSFORMS.get(ForgeRegistries.BLOCKS.getKey(block));
        if (transform != null) transform.accept(pose);
        var state = workstationState(block);
        if (state.getRenderShape() == RenderShape.MODEL) add(workstation, Models.block(state), 0, pose);
        var top = topState(block);
        if (!top.isAir() && top.getRenderShape() == RenderShape.MODEL) {
            pose.translate(0, 1, 0);
            add(workstation, Models.block(top), 0, pose);
        }
    }

    /** On the floor of the block, facing its front. */
    private PoseStack contentsPose() {
        var pose = new PoseStack();
        pose.translate(visualPos.getX() + 0.5F, visualPos.getY() + 0.0625F, visualPos.getZ() + 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(-blockState.getValue(TraderBlock.FACING).toYRot()));
        return pose;
    }

    private void add(List<TransformedInstance> list, Model model, int order, PoseStack pose) {
        var instance = instancerProvider().instancer(InstanceTypes.TRANSFORMED, model, order).createInstance();
        instance.setTransform(pose).light(computePackedLight()).setChanged();
        list.add(instance);
    }

    private static void clear(List<TransformedInstance> list) {
        for (var instance : list) instance.delete();
        list.clear();
    }

    /** TraderRenderer.getState without its cache, which is not safe on worker threads. */
    private static BlockState workstationState(Block block) {
        var state = block.defaultBlockState();
        return block == Blocks.GRINDSTONE ? state.setValue(GrindstoneBlock.FACE, AttachFace.FLOOR) : state;
    }

    private static BlockState topState(Block block) {
        var top = TraderRenderer.TOP_BLOCKS.get(ForgeRegistries.BLOCKS.getKey(block));
        var topBlock = top == null ? null : ForgeRegistries.BLOCKS.getValue(top);
        return (topBlock == null ? Blocks.AIR : topBlock).defaultBlockState();
    }

    @Override
    public void updateLight(float partialTick) {
        int light = computePackedLight();
        for (var instance : villager) instance.light(light).setChanged();
        for (var instance : workstation) instance.light(light).setChanged();
    }

    @Override
    public void collectCrumblingInstances(Consumer<Instance> consumer) {
        villager.forEach(consumer);
        workstation.forEach(consumer);
    }

    @Override
    protected void _delete() {
        clear(villager);
        clear(workstation);
    }
}
