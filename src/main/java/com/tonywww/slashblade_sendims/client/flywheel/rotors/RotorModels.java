package com.tonywww.slashblade_sendims.client.flywheel.rotors;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.flywheel.QuadRecorder;
import com.tonywww.slashblade_sendims.client.flywheel.rotors.RotorVisuals.Kind;
import dev.engine_room.flywheel.api.material.CardinalLightingMode;
import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.lib.material.CutoutShaders;
import dev.engine_room.flywheel.lib.material.SimpleMaterial;
import dev.engine_room.flywheel.lib.util.RendererReloadCache;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.*;

record RotorModels(Kind kind, BlockState state, ModelData data, Model[] parts, boolean flipped, boolean reinforced) {
    private record Key(Kind kind, BlockState state) {}
    private static final RendererReloadCache<Key, RotorModels> CACHE =
            new RendererReloadCache<>(key -> bake(key.kind, key.state, ModelData.EMPTY));

    static RotorModels get(Kind kind, BlockState state, ModelData data) {
        // Never retain per-machine model data in the global reload cache.
        return data == ModelData.EMPTY ? CACHE.get(new Key(kind, state)) : bake(kind, state, data);
    }

    private static RotorModels bake(Kind kind, BlockState state, ModelData data) {
        String path = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        boolean reinforced = path.equals("reinforced_door");
        boolean flipped = reinforced || path.equals("airlock");
        Model[] parts;
        switch (kind) {
            case GLOBE -> parts = new Model[]{ad(state, path + "_cube")};
            case OXYGEN -> parts = new Model[]{ad(state, "oxygen_distributor_top")};
            case GRAVITY -> parts = new Model[]{ad(state, "gravity_normalizer_top"), ad(state, "gravity_normalizer_toe")};
            case DOOR -> {
                Model door = model(state, null, data, false);
                parts = new Model[]{door, flipped ? ad(state, path + "_flipped") : door};
            }
            case FUSION -> parts = new Model[]{model(state.setValue(POWERED, true), null, data, true)};
            case TURBINE -> {
                var blade = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("nuclearcraft:dummy_turbine_blade")).defaultBlockState();
                if (!blade.hasProperty(FACING)) return null;
                boolean vertical = state.getValue(FACING).getAxis() == Direction.Axis.Y;
                var first = blade.setValue(FACING, vertical ? Direction.SOUTH : Direction.DOWN);
                var second = blade.setValue(FACING, vertical ? Direction.SOUTH : Direction.UP);
                var firstModel = model(first, null, ModelData.EMPTY, true);
                parts = new Model[]{model(state.setValue(POWERED, true), null, data, true), firstModel,
                        first == second ? firstModel : model(second, null, ModelData.EMPTY, true)};
            }
            default -> throw new IllegalStateException();
        }
        for (var part : parts) if (part == null) return null;
        return new RotorModels(kind, state, data, parts, flipped, reinforced);
    }

    private static Model ad(BlockState state, String part) {
        var id = ResourceLocation.fromNamespaceAndPath("ad_astra", "block/" + part);
        return model(state, Minecraft.getInstance().getModelManager().getModel(id), ModelData.EMPTY, false);
    }

    private static Model model(BlockState state, BakedModel source, ModelData data, boolean nuclear) {
        var mc = Minecraft.getInstance();
        var dispatcher = mc.getBlockRenderer();
        if (source == null) source = dispatcher.getBlockModel(state);
        if (source == mc.getModelManager().getMissingModel()) return null;
        var out = new QuadRecorder();
        dispatcher.getModelRenderer().renderModel(new PoseStack().last(), out, state, source,
                1, 1, 1, 0, OverlayTexture.NO_OVERLAY, data, null);
        // Ad Astra uses Sheets.cutoutBlockSheet. NuclearCraft requests the chunk cutout layer.
        return out.model(SimpleMaterial.builder().texture(InventoryMenu.BLOCK_ATLAS).mipmap(false)
                .cutout(CutoutShaders.ONE_TENTH)
                .cardinalLightingMode(nuclear ? CardinalLightingMode.CHUNK : CardinalLightingMode.ENTITY).build());
    }
}
