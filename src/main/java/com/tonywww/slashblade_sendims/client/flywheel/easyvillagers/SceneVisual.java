package com.tonywww.slashblade_sendims.client.flywheel.easyvillagers;

import com.mojang.logging.LogUtils;
import com.tonywww.slashblade_sendims.client.flywheel.RangedVisual;
import de.maxhenkel.easyvillagers.Main;
import de.maxhenkel.easyvillagers.blocks.TraderBlock;
import de.maxhenkel.easyvillagers.blocks.tileentity.BreederTileentity;
import de.maxhenkel.easyvillagers.blocks.tileentity.ConverterTileentity;
import de.maxhenkel.easyvillagers.blocks.tileentity.FakeWorldTileentity;
import de.maxhenkel.easyvillagers.blocks.tileentity.FarmerTileentity;
import de.maxhenkel.easyvillagers.blocks.tileentity.IronFarmTileentity;
import de.maxhenkel.easyvillagers.blocks.tileentity.VillagerTileentity;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.api.visual.DynamicVisual;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.model.Models;
import dev.engine_room.flywheel.lib.visual.SimpleDynamicVisual;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

final class SceneVisual extends RangedVisual<FakeWorldTileentity> implements SimpleDynamicVisual {
    private record Piece(Model model, Matrix4f pose, int order, boolean golem) {}
    private record Scene(Direction front, VillagerLook first, VillagerLook second, BlockState crop,
                         boolean golem, boolean converted, int overlay, List<Piece> pieces) {}

    private volatile Scene pending;
    private volatile boolean hurt, drawing;
    private volatile boolean relight = true;
    private boolean failed;
    private Scene shown;
    private TransformedInstance[] instances;
    private TransformedInstance golem;
    private boolean lastHurt;

    SceneVisual(VisualizationContext context, FakeWorldTileentity tile, float tick) {
        super(context, tile, tick);
        SceneVisuals.LIVE.put(tile, this);
    }

    // Easy Villagers getters may construct entities. Only call them on the renderer thread.
    boolean capture(int overlay) {
        if (!failed) {
            try {
                pending = snapshot(overlay);
            } catch (RuntimeException ex) {
                failed = true;
                pending = null;
                LogUtils.getLogger().warn("Keeping Easy Villagers renderer at {}", pos, ex);
            }
        }
        return drawing;
    }

    private Scene snapshot(int overlay) {
        if (!Main.CLIENT_CONFIG.renderBlockContents.get()) return null;
        Villager first, second = null;
        if (blockEntity instanceof BreederTileentity breeder) {
            first = breeder.getVillagerEntity1();
            second = breeder.getVillagerEntity2();
        } else {
            first = ((VillagerTileentity) blockEntity).getVillagerEntity();
        }
        if (!supported(first) || !supported(second)) return null;
        boolean converted = first != null && blockEntity instanceof ConverterTileentity converter
                && converter.getTimer() >= ConverterTileentity.getZombifyTime()
                && converter.getTimer() < ConverterTileentity.getConvertTime();

        boolean spawn = false;
        if (blockEntity instanceof IronFarmTileentity farm) {
            long time = farm.getTimer();
            spawn = time >= IronFarmTileentity.getGolemSpawnTime() && time < IronFarmTileentity.getGolemKillTime();
            hurt = time % 20 < 10;
        }
        var front = blockEntity.getBlockState().getValue(TraderBlock.FACING);
        var crop = blockEntity instanceof FarmerTileentity farmer ? farmer.getCrop() : null;
        var old = pending;
        var left = look(first, old == null ? null : old.first);
        var right = look(second, old == null ? null : old.second);
        if (old != null && old.first == left && old.second == right && old.front == front
                && old.crop == crop && old.golem == spawn && old.converted == converted && old.overlay == overlay) return old;
        if (crop != null && (crop.getRenderShape() != RenderShape.MODEL
                || Minecraft.getInstance().getBlockColors().getColor(crop, null, null, 0) != -1)) return null;

        var base = new Matrix4f().translation(visualPos.getX() + .5F, visualPos.getY() + .0625F, visualPos.getZ() + .5F)
                .rotateY(-front.toYRot() * Mth.DEG_TO_RAD);
        var pieces = new ArrayList<Piece>(8);
        if (blockEntity instanceof BreederTileentity) {
            villager(pieces, left, side(base, -1, 0, .45F));
            villager(pieces, right, side(base, 1, 0, .45F));
            pieces.add(new Piece(SceneModels.BED.model(), base.translate(-.2F, 0, -.0125F).scale(.4F), 0, false));
        } else if (blockEntity instanceof ConverterTileentity || blockEntity instanceof IronFarmTileentity) {
            boolean iron = blockEntity instanceof IronFarmTileentity;
            float z = iron ? -.3125F : 0;
            float scale = iron ? .3F : .4F;
            var sidePose = side(base, -1, z, scale);
            if (converted) {
                var layers = SceneZombieVillager.layers(left);
                for (int i = 0; i < layers.size(); i++) pieces.add(new Piece(layers.get(i), sidePose, i, false));
            } else {
                villager(pieces, left, sidePose);
            }
            pieces.add(new Piece(SceneModels.ZOMBIE.model(), side(base, 1, z, scale), 0, false));
            if (spawn) pieces.add(new Piece(SceneModels.GOLEM.model(), base.translate(0, 0, .1875F).scale(.3F), 0, true));
        } else {
            boolean farmer = blockEntity instanceof FarmerTileentity;
            villager(pieces, left, new Matrix4f(base).translate(0, 0, farmer ? -.25F : 0).scale(.45F));
            if (crop != null) pieces.add(new Piece(Models.block(crop), base.translate(-.225F, 0, -.1F).scale(.45F), 0, false));
        }
        return new Scene(front, left, right, crop, spawn, converted, overlay, pieces);
    }

    private static boolean supported(Villager entity) {
        return entity == null || (!entity.isInvisible() && !entity.isSleeping() && !entity.isPassenger()
                && entity.getMainHandItem().isEmpty() && entity.getItemBySlot(EquipmentSlot.HEAD).isEmpty()
                && !entity.isCustomNameVisible() && entity.hurtTime == 0 && entity.deathTime == 0);
    }

    private static VillagerLook look(Villager entity, VillagerLook previous) {
        if (entity == null) return null;
        boolean flip = entity.hasCustomName() && LivingEntityRenderer.isEntityUpsideDown(entity);
        var data = entity.getVillagerData();
        if (previous != null && previous.data() == data && previous.baby() == entity.isBaby()
                && previous.upsideDown() == flip) return previous;
        var next = new VillagerLook(data, entity.isBaby(), flip, false);
        return next.sameModel(previous) ? previous : next;
    }

    private static Matrix4f side(Matrix4f base, int sign, float z, float scale) {
        return new Matrix4f(base).translate(sign * .3125F, 0, z).rotateY(-sign * Mth.HALF_PI).scale(scale);
    }

    private static void villager(List<Piece> pieces, VillagerLook look, Matrix4f pose) {
        if (look == null) return;
        if (look.upsideDown()) pose.translate(0, EntityType.VILLAGER.getHeight() * (look.baby() ? .5F : 1) + .1F, 0)
                .rotateZ(Mth.PI);
        if (look.baby()) pose.scale(.5F);
        var layers = VillagerModels.layers(look);
        for (int i = 0; i < layers.size(); i++) pieces.add(new Piece(layers.get(i), pose, i, false));
    }

    @Override protected int viewDistance() { return Main.CLIENT_CONFIG.blockRenderDistance.get(); }
    @Override protected void rangeChanged() { if (!near) clear(); }
    @Override public void updateLight(float tick) { relight = true; }

    @Override
    public void beginFrame(DynamicVisual.Context frame) {
        var next = pending;
        if (!near || next == null) {
            if (drawing) clear();
            return;
        }
        if (next != shown) {
            clear();
            shown = next;
            instances = new TransformedInstance[next.pieces.size()];
            for (int i = 0; i < instances.length; i++) {
                var piece = next.pieces.get(i);
                var instance = instancerProvider().instancer(InstanceTypes.TRANSFORMED, piece.model, piece.order).createInstance();
                instances[i] = instance;
                instance.setTransform(piece.pose);
                if (piece.golem) golem = instance;
                else instance.overlay(next.overlay);
            }
            lastHurt = !hurt;
            relight = true;
        }
        if (golem != null && lastHurt != hurt) {
            lastHurt = hurt;
            golem.overlay(OverlayTexture.pack(0F, lastHurt));
            golem.setChanged();
        }
        if (relight) {
            relight = false;
            int light = computePackedLight();
            for (var instance : instances) instance.light(light).setChanged();
        }
        drawing = true;
    }

    private void clear() {
        drawing = false;
        if (instances != null) for (var instance : instances) instance.delete();
        instances = null;
        shown = null;
        golem = null;
    }

    @Override
    public void collectCrumblingInstances(Consumer<Instance> consumer) {
        if (drawing) for (var instance : instances) consumer.accept(instance);
    }

    @Override
    protected void _delete() {
        SceneVisuals.LIVE.remove(blockEntity, this);
        clear();
    }
}
