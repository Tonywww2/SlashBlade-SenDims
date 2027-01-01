package com.tonywww.slashblade_sendims.client.flywheel.productivebees;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tonywww.slashblade_sendims.client.flywheel.QuadRecorder;
import cy.jdkdigital.productivebees.common.block.CombBlock;
import cy.jdkdigital.productivebees.common.item.Honeycomb;
import dev.engine_room.flywheel.api.material.Material;
import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.lib.util.RendererReloadCache;
import dev.engine_room.vanillin.item.ItemModels;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

import java.util.LinkedHashMap;
import java.util.List;

/** Resolve on the client render thread. Only the geometry is shared: each bee species has its own colours. */
final class BeeModels {
    record Layer(Model model, int rgb) {}
    private record Shape(BakedModel model, Material material) {}
    private record Part(Model model, int tint) {}

    private static final RendererReloadCache<Shape, List<Part>> PARTS = new RendererReloadCache<>(BeeModels::bake);
    private static final ItemDisplayContext FIXED = ItemDisplayContext.FIXED;

    private BeeModels() {}

    /** Null requests the original renderer for the whole machine, including its shadow pass. */
    static List<Layer> resolve(Level level, ItemStack stack) {
        if (stack.isEmpty()) return List.of();
        if (stack.is(Items.TRIDENT) || stack.is(ItemModels.NO_INSTANCING)) return null;
        boolean comb = stack.getItem() instanceof Honeycomb
                || stack.getItem() instanceof BlockItem block && block.getBlock() instanceof CombBlock;
        if (!comb && !ItemModels.isSupported(stack)) return null;
        var baked = ItemModels.getActualBakedModel(Minecraft.getInstance().level, stack, FIXED);
        if (baked == null || !ItemModels.isSupported(baked)) return null;
        var model = ItemModels.get(level, stack, FIXED);
        if (model.meshes().isEmpty()) return null;
        if (!comb) return List.of(new Layer(model, 0xFFFFFF));
        // Vanilla item instancing normally rejects ItemColors. Productive Bees uses a different
        // colour for each tint index of configurable_honeycomb, including the crystal overlay.
        if (stack.hasFoil() || model.meshes().size() != 1) return null;
        var parts = PARTS.get(new Shape(baked, model.meshes().get(0).material()));
        if (parts.isEmpty()) return null;
        var colours = Minecraft.getInstance().getItemColors();
        return parts.stream().map(p -> new Layer(p.model(),
                p.tint() < 0 ? 0xFFFFFF : colours.getColor(stack, p.tint()))).toList();
    }

    private static List<Part> bake(Shape shape) {
        var pose = new PoseStack();
        shape.model().getTransforms().getTransform(FIXED).apply(false, pose);
        pose.translate(-0.5F, -0.5F, -0.5F);
        var groups = new LinkedHashMap<Integer, QuadRecorder>();
        var random = RandomSource.create(42L);
        var sides = Direction.values();
        for (int i = 0; i <= sides.length; i++) {
            random.setSeed(42L);
            var face = i == sides.length ? null : sides[i];
            for (var quad : shape.model().getQuads(null, face, random)) {
                var out = groups.computeIfAbsent(quad.getTintIndex(), ignored -> new QuadRecorder());
                out.putBulkData(pose.last(), quad, 1, 1, 1, 0, OverlayTexture.NO_OVERLAY);
            }
        }
        return groups.entrySet().stream()
                .map(e -> new Part(e.getValue().model(shape.material()), e.getKey())).toList();
    }
}
