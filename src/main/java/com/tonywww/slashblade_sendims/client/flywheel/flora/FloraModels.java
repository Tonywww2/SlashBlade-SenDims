package com.tonywww.slashblade_sendims.client.flywheel.flora;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.flywheel.DisplayedItem;
import com.tonywww.slashblade_sendims.client.flywheel.QuadRecorder;
import dev.engine_room.flywheel.api.material.CardinalLightingMode;
import dev.engine_room.flywheel.api.material.Material;
import dev.engine_room.flywheel.api.material.Transparency;
import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.lib.material.CutoutShaders;
import dev.engine_room.flywheel.lib.material.SimpleMaterial;
import dev.engine_room.flywheel.lib.model.ModelUtil;
import dev.engine_room.flywheel.lib.util.RendererReloadCache;
import dev.engine_room.vanillin.item.ItemModels;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import vazkii.botania.common.block.block_entity.PetalApothecaryBlockEntity;

import java.util.Arrays;
import java.util.IdentityHashMap;

/** All renderer, model part and item model access happens in Botania's render thread callbacks. */
record FloraModels(Object key, BlockState state, Model[] models, ItemStack[] stacks) {
    private static final RendererReloadCache<Object, IdentityHashMap<Object, FloraModels>> CACHE =
            new RendererReloadCache<>(ignored -> new IdentityHashMap<>());

    private static SimpleMaterial.Builder material(String texture) {
        return SimpleMaterial.builder().texture(new ResourceLocation("botania", "textures/" + texture + ".png"))
                .mipmap(false).backfaceCulling(true).cardinalLightingMode(CardinalLightingMode.ENTITY);
    }

    private static Model part(Material material, ModelPart... parts) {
        var recorder = new QuadRecorder();
        var pose = new PoseStack();
        for (var part : parts) part.render(pose, recorder, 0, OverlayTexture.NO_OVERLAY);
        return recorder.model(material);
    }

    static FloraModels index(ModelPart ring, ModelPart cube) {
        return CACHE.get(ring).computeIfAbsent(cube, ignored -> {
            var layer = material("model/corporea_index").backfaceCulling(false).cutout(CutoutShaders.ONE_TENTH).build();
            var outer = part(layer, ring);
            return new FloraModels(ring, null, new Model[]{outer, outer, part(layer, cube)}, null);
        });
    }

    static FloraModels brewery(ModelPart pole, ModelPart top, ModelPart bottom, ModelPart plate, int size) {
        return CACHE.get(pole).computeIfAbsent(plate, ignored -> {
            var layer = material("model/brewery").build();
            Model[] models = new Model[size];
            models[0] = part(layer, pole, top, bottom);
            // The renderer leaves yRot at the previous plate's angle, including after item previews.
            float angle = plate.yRot;
            try {
                plate.yRot = 0;
                Arrays.fill(models, 1, size, part(layer, plate));
            } finally {
                plate.yRot = angle;
            }
            return new FloraModels(pole, null, models, null);
        });
    }

    static FloraModels cubes(ModelPart cube) {
        return CACHE.get(cube).computeIfAbsent(cube, ignored -> {
            var layer = material("block/runic_altar_cube");
            Model[] models = new Model[30];
            models[0] = models[1] = part(layer.build(), cube);
            Arrays.fill(models, 2, 30, part(layer.transparency(Transparency.TRANSLUCENT).build(), cube));
            return new FloraModels(cube, null, models, null);
        });
    }

    static FloraModels core(BlockState state, BakedModel core) {
        return CACHE.get(core).computeIfAbsent(state, ignored -> {
            var material = ModelUtil.getItemMaterial(ItemBlockRenderTypes.getRenderType(state, false));
            if (material == null || core.isCustomRenderer()) return new FloraModels(core, state, null, null);
            var out = new QuadRecorder();
            Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(
                    new PoseStack().last(), out, state, core, 1, 1, 1, 0, OverlayTexture.NO_OVERLAY);
            var layer = new SimpleMaterial.Builder(material).cardinalLightingMode(CardinalLightingMode.ENTITY).build();
            return new FloraModels(core, state, new Model[]{out.model(layer)}, null);
        });
    }

    static FloraModels petals(PetalApothecaryBlockEntity pot) {
        var inventory = pot.getItemHandler();
        int count = 0;
        while (count < pot.inventorySize() && !inventory.getItem(count).isEmpty()) count++;
        ItemStack[] stacks = new ItemStack[count];
        Model[] models = count == 0 ? null : new Model[count];
        for (int i = 0; i < count; i++) {
            var stack = stacks[i] = inventory.getItem(i).copy();
            if (models == null) continue;
            if (!DisplayedItem.supports(stack)) {
                models = null;
                continue;
            }
            models[i] = ItemModels.get(pot.getLevel(), stack, ItemDisplayContext.GROUND);
            if (models[i] == null || models[i].meshes().isEmpty()) models = null;
        }
        return new FloraModels(null, null, models, stacks);
    }

    boolean matches(PetalApothecaryBlockEntity pot) {
        var inventory = pot.getItemHandler();
        for (int i = 0; i < stacks.length; i++) {
            if (!ItemStack.matches(stacks[i], inventory.getItem(i))) return false;
        }
        return stacks.length == pot.inventorySize() || inventory.getItem(stacks.length).isEmpty();
    }
}
