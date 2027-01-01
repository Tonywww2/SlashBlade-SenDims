package com.tonywww.slashblade_sendims.client.flywheel.botania;

import com.mojang.logging.LogUtils;
import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.lib.model.ModelUtil;
import dev.engine_room.flywheel.lib.model.baked.ForgeBakedModelBuilder;
import dev.engine_room.flywheel.lib.util.RendererReloadCache;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import net.minecraftforge.client.model.data.ModelData;
import vazkii.botania.api.block.FloatingFlower.IslandType;
import vazkii.botania.forge.client.ForgeFloatingFlowerModel;

import java.util.IdentityHashMap;

/** A null model caches a fallback too. The cache never owns a level, block entity or mutable FloatingFlower. */
record FlowerModel(BlockState state, IslandType island, BakedModel source, Model model) {
    private static final RendererReloadCache<BlockState, IdentityHashMap<IslandType, FlowerModel>> CACHE =
            new RendererReloadCache<>(state -> new IdentityHashMap<>());

    static FlowerModel get(BlockEntity flower, IslandType island, BakedModel source) {
        var state = flower.getBlockState();
        var variants = CACHE.get(state);
        var variant = variants.get(island);
        if (variant == null || variant.source != source) {
            Model model = null;
            if (source instanceof ForgeFloatingFlowerModel.Baked && !source.useAmbientOcclusion()) {
                try {
                    model = bake(flower, source);
                } catch (RuntimeException e) {
                    LogUtils.getLogger().warn("Using Botania's island renderer for {} ({})", state, island, e);
                }
            }
            variant = new FlowerModel(state, island, source, model);
            variants.put(island, variant);
        }
        return variant;
    }

    private static Model bake(BlockEntity flower, BakedModel source) {
        // ForgeBakedModelBuilder calls source.getModelData(view, pos, state, EMPTY), exactly as Botania does.
        // Its combined model already includes the translated, half-size flower and the selected island.
        var view = new BakeView(flower);
        var model = new ForgeBakedModelBuilder(source).level(view).pos(flower.getBlockPos())
                .modelData(ModelData.EMPTY)
                .materialFunc((layer, shade) -> ModelUtil.getMaterial(layer, false))
                .build();
        return view.local && !model.meshes().isEmpty() ? model : null;
    }

    /**
     * Botania's cross and mini-island are inset, untinted and flat lit. Bake the world's original face
     * shading into vertex colours once, without shading the rotating normals a second time. Leave sky and
     * block light to the instance. A pack needing biome tint or neighbouring light stays on Botania's BER.
     */
    private static final class BakeView implements BlockAndTintGetter {
        private final BlockEntity flower;
        private final Level level;
        private final BlockPos origin;
        private boolean local = true;

        private BakeView(BlockEntity flower) {
            this.flower = flower;
            level = flower.getLevel();
            origin = flower.getBlockPos();
        }

        @Override
        public int getBrightness(LightLayer layer, BlockPos pos) {
            if (!origin.equals(pos)) local = false;
            return 0;
        }

        @Override
        public int getBlockTint(BlockPos pos, ColorResolver resolver) {
            local = false;
            return level.getBlockTint(pos, resolver);
        }

        @Override public float getShade(Direction face, boolean shade) { return level.getShade(face, shade); }
        @Override public LevelLightEngine getLightEngine() { return level.getLightEngine(); }
        @Override public BlockEntity getBlockEntity(BlockPos pos) { return origin.equals(pos) ? flower : level.getBlockEntity(pos); }
        @Override public BlockState getBlockState(BlockPos pos) { return origin.equals(pos) ? flower.getBlockState() : level.getBlockState(pos); }
        @Override public FluidState getFluidState(BlockPos pos) { return level.getFluidState(pos); }
        @Override public int getHeight() { return level.getHeight(); }
        @Override public int getMinBuildHeight() { return level.getMinBuildHeight(); }
    }
}
