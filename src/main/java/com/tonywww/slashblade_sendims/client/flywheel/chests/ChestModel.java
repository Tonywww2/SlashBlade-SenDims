package com.tonywww.slashblade_sendims.client.flywheel.chests;

import appeng.block.storage.SkyChestBlock;
import appeng.blockentity.storage.SkyChestBlockEntity;
import appeng.client.render.tesr.SkyChestTESR;
import com.aetherteam.aether.client.renderer.AetherModelLayers;
import com.brandon3055.draconicevolution.blocks.DraconiumChest;
import com.brandon3055.draconicevolution.blocks.tileentity.chest.TileDraconiumChest;
import com.brandon3055.draconicevolution.client.render.tile.DraconiumChestTileRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.flywheel.QuadRecorder;
import dev.engine_room.flywheel.lib.material.CutoutShaders;
import dev.engine_room.flywheel.lib.material.SimpleMaterial;
import dev.engine_room.flywheel.lib.model.part.ModelTree;
import dev.engine_room.flywheel.lib.model.part.ModelTrees;
import dev.engine_room.flywheel.lib.util.RendererReloadCache;
import it.unimi.dsi.fastutil.floats.Float2FloatFunction;
import it.unimi.dsi.fastutil.ints.Int2IntFunction;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.renderer.blockentity.BrightnessCombiner;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.AbstractChestBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.LidBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import org.joml.Matrix4f;
import twilightforest.TwilightForestMod;
import twilightforest.block.KeepsakeCasketBlock;
import twilightforest.client.model.TFModelLayers;

import java.util.HashMap;
import java.util.Map;
import java.util.function.IntSupplier;

/** Produced only in the renderer. Neither the mod material caches nor the shared renderer's pose are worker-safe. */
record ChestModel(BlockState state, ModelTree model, Matrix4f pose, Float2FloatFunction openness,
                  Int2IntFunction brightness, IntSupplier tint, BlockPos adjacent, BlockEntity neighbor) {
    // SimpleMaterial has identity equality. Reusing it lets ModelTrees batch identical chests.
    private static final RendererReloadCache<ResourceLocation, SimpleMaterial> ATLASES =
            new RendererReloadCache<>(texture -> cutout(texture, true));
    private static final RendererReloadCache<ResourceLocation, SimpleMaterial> CASKETS =
            new RendererReloadCache<>(texture -> cutout(texture, false));

    static ChestModel capture(ChestVisuals.Kind kind, BlockEntity be, BlockPos origin, ChestVisuals.MaterialSource source) {
        var state = be.getBlockState();
        var level = be.getLevel();
        var pose = new Matrix4f().translation(origin.getX() + .5f, origin.getY(), origin.getZ() + .5f);
        Direction facing;
        ModelTree tree;
        Float2FloatFunction lid = t -> 0;
        Int2IntFunction light = value -> value;
        IntSupplier tint = null;
        BlockPos adjacent = null;
        BlockEntity neighbor = null;
        switch (kind) {
            case CHEST -> {
                if (source == null || !(be instanceof LidBlockEntity container)
                        || !(state.getBlock() instanceof AbstractChestBlock<?> chest)) return null;
                facing = state.getValue(ChestBlock.FACING);
                var type = state.hasProperty(ChestBlock.TYPE) ? state.getValue(ChestBlock.TYPE) : ChestType.SINGLE;
                var layer = switch (type) {
                    case SINGLE -> ModelLayers.CHEST;
                    case LEFT -> ModelLayers.DOUBLE_CHEST_LEFT;
                    case RIGHT -> ModelLayers.DOUBLE_CHEST_RIGHT;
                };
                tree = atlas(layer, source.sdbf$chestMaterial(be, type));
                if (type != ChestType.SINGLE) {
                    adjacent = be.getBlockPos().relative(ChestBlock.getConnectedDirection(state));
                    if (level.hasChunkAt(adjacent)) neighbor = level.getBlockEntity(adjacent);
                }
                var combined = chest.combine(state, level, be.getBlockPos(), true);
                lid = combined.apply(ChestBlock.opennessCombiner(container));
                light = combined.apply(new BrightnessCombiner<ChestBlockEntity>());
            }
            case MIMIC -> {
                if (source == null) return null;
                facing = state.getValue(ChestBlock.FACING);
                tree = atlas(AetherModelLayers.CHEST_MIMIC, source.sdbf$chestMaterial(be, ChestType.SINGLE));
            }
            case SKY -> {
                if (!(be instanceof SkyChestBlockEntity sky) || !(state.getBlock() instanceof SkyChestBlock block)) return null;
                facing = sky.getFront();
                tree = atlas(SkyChestTESR.MODEL_LAYER, block.type == SkyChestBlock.SkyChestType.STONE
                        ? SkyChestTESR.TEXTURE_STONE : SkyChestTESR.TEXTURE_BLOCK);
                lid = ((LidBlockEntity) be)::getOpenNess;
            }
            case CASKET -> {
                facing = state.getValue(KeepsakeCasketBlock.FACING);
                var texture = TwilightForestMod.getModelTexture("casket/keepsake_casket_"
                        + state.getValue(KeepsakeCasketBlock.BREAKAGE) + ".png");
                tree = ModelTrees.of(TFModelLayers.KEEPSAKE_CASKET, CASKETS.get(texture));
                lid = ((LidBlockEntity) be)::getOpenNess;
            }
            case DRACONIUM -> {
                if (!(be instanceof TileDraconiumChest chest)) return null;
                facing = state.getValue(DraconiumChest.FACING);
                tree = Draconium.MODEL;
                lid = t -> Mth.lerp(t, chest.prevLidAngle, chest.lidAngle);
                tint = () -> chest.colour.get();
            }
            default -> throw new IllegalStateException();
        }
        if (!tree.hasChild("lid") || !tree.hasChild(kind == ChestVisuals.Kind.CASKET ? "base" : "bottom")
                || (kind != ChestVisuals.Kind.CASKET && !tree.hasChild("lock"))) return null;
        if (kind == ChestVisuals.Kind.CASKET) pose.rotate(facing.getRotation()).rotateX(Mth.HALF_PI);
        else pose.rotateY(-facing.toYRot() * Mth.DEG_TO_RAD).translate(-.5f, 0, -.5f);
        return new ChestModel(state, tree, pose, lid, light, tint, adjacent, neighbor);
    }

    boolean matches(BlockEntity be) {
        if (state != be.getBlockState()) return false;
        if (adjacent == null) return true;
        var level = be.getLevel();
        return (level.hasChunkAt(adjacent) ? level.getBlockEntity(adjacent) : null) == neighbor;
    }

    private static ModelTree atlas(ModelLayerLocation layer, Material sprite) {
        return ModelTrees.of(layer, sprite, ATLASES.get(sprite.atlasLocation()));
    }

    private static SimpleMaterial cutout(ResourceLocation texture, boolean cull) {
        return SimpleMaterial.builder().texture(texture).backfaceCulling(cull).mipmap(false)
                .cutout(CutoutShaders.ONE_TENTH).build();
    }

    // DE bakes a private layer instead of registering one with EntityModelSet.
    private static final class Draconium {
        static final ModelTree MODEL = bake();

        private static ModelTree bake() {
            var root = DraconiumChestTileRenderer.createChestLayer().bakeRoot();
            var texture = cutout(ResourceLocation.fromNamespaceAndPath("draconicevolution",
                    "textures/block/draconium_chest.png"), true);
            var parts = new HashMap<String, ModelTree>();
            for (String name : new String[]{"bottom", "lid", "lock"}) {
                var part = root.getChild(name);
                var pivot = part.getInitialPose();
                part.loadPose(PartPose.ZERO);
                var recorder = new QuadRecorder();
                part.render(new PoseStack(), recorder, 0, OverlayTexture.NO_OVERLAY);
                parts.put(name, new ModelTree(recorder.model(texture), pivot, Map.of()));
            }
            return new ModelTree(null, PartPose.ZERO, parts);
        }
    }
}
