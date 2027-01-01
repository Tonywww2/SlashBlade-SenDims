package com.tonywww.slashblade_sendims.client.flywheel.tetra;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tonywww.slashblade_sendims.SenDims;
import com.tonywww.slashblade_sendims.client.flywheel.QuadRecorder;
import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.lib.material.Materials;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import se.mickelus.tetra.blocks.rack.RackBlock;
import se.mickelus.tetra.blocks.scroll.QuadRenderer;
import se.mickelus.tetra.blocks.scroll.ScrollBlock;
import se.mickelus.tetra.blocks.scroll.ScrollData;
import se.mickelus.tetra.blocks.scroll.ScrollRenderer;
import se.mickelus.tetra.blocks.scroll.ScrollTile;

import java.util.IdentityHashMap;

/** Owned by one ScrollRenderer, so reloading the atlas also discards the recorded sprite coordinates. */
public final class ScrollModels {
    private static final Part[] FALLBACK = new Part[0];
    private final ModelPart[] rolled, wall, open;
    private final ModelPart ribbon;
    private final QuadRenderer[][] wallGlyphs, openGlyphs;
    private final int[] ink;
    private final IdentityHashMap<Object, Model> models = new IdentityHashMap<>();

    public ScrollModels(ModelPart[] rolled, ModelPart ribbon, ModelPart[] wall, QuadRenderer[][] wallGlyphs,
                        ModelPart[] open, QuadRenderer[][] openGlyphs, int[] ink) {
        this.rolled = rolled;
        this.ribbon = ribbon;
        this.wall = wall;
        this.wallGlyphs = wallGlyphs;
        this.open = open;
        this.openGlyphs = openGlyphs;
        this.ink = ink;
    }

    record Part(Model model, Matrix4fc transform, int color) {}

    record Layout(BlockState state, ScrollData[] scrolls, Part[] parts) {
        boolean matches(ScrollTile tile) {
            // Both ScrollTile.load and addScroll replace the array in Tetra 6.9.0.
            return state == tile.getBlockState() && scrolls == tile.getScrolls();
        }
    }

    /** Only called by the BER. The worker receives finished meshes and transforms, never the renderer. */
    Layout prepare(ScrollTile tile, BlockPos pos) {
        var state = tile.getBlockState();
        var scrolls = tile.getScrolls();
        Part[] parts = FALLBACK;
        if (state.getBlock() instanceof ScrollBlock block && state.hasProperty(RackBlock.facingProp)
                && scrolls != null && scrolls.length <= 6) {
            try {
                parts = build(block.getArrangement(), state, scrolls, pos);
            } catch (RuntimeException e) {
                // Cache the fallback for this data too, so a failed recording cannot retry every frame.
                SenDims.LOGGER.warn("Using Tetra's original scroll renderer at {}", tile.getBlockPos(), e);
            }
        }
        return new Layout(state, scrolls, parts);
    }

    private Part[] build(ScrollBlock.Arrangement arrangement, BlockState state, ScrollData[] scrolls, BlockPos pos) {
        if (arrangement == ScrollBlock.Arrangement.rolled && scrolls.length == 0) return FALLBACK;
        var pose = new Matrix4f().translation(pos.getX() + .5F, pos.getY(), pos.getZ() + .5F)
                .rotate(state.getValue(RackBlock.facingProp).getRotation()).rotate(Axis.XN.rotationDegrees(90));
        if (arrangement != ScrollBlock.Arrangement.wall) pose.rotate(Axis.YN.rotationDegrees(90));
        pose.translate(-.5F, 0, -.5F);

        Part[] parts;
        if (arrangement == ScrollBlock.Arrangement.rolled) {
            parts = new Part[scrolls.length * 2];
            pose.translate(0, 0, (1 - Math.min(scrolls.length, 3)) * .125F);
            for (int i = 0; i < scrolls.length; i++) {
                var scroll = scrolls[i];
                var slot = new Matrix4f(pose);
                parts[2 * i] = new Part(model(rolled[material(scroll)]), slot, 0xffffff);
                parts[2 * i + 1] = new Part(model(ribbon), slot, scroll.ribbon);
                pose.translate(0, 0, .25F);
                if (i == 2) pose.translate(0, .1875F, -.625F);
                if (i == 4) pose.translate(0, .1875F, -.375F);
            }
        } else {
            boolean flat = arrangement == ScrollBlock.Arrangement.open;
            var glyphs = flat ? openGlyphs : wallGlyphs;
            var scroll = scrolls.length == 0 ? null : scrolls[0];
            int material = scroll == null ? 0 : material(scroll);
            parts = new Part[1 + glyphs.length];
            parts[0] = new Part(model((flat ? open : wall)[material]), pose, 0xffffff);
            for (int i = 0; i < glyphs.length; i++) {
                // The opposite pair faces the reader across the table. Keep the first pair's pose intact.
                if (flat && i == 2) {
                    pose = new Matrix4f(pose).translate(.5F, 0, .5F)
                            .rotate(Axis.YN.rotationDegrees(180)).translate(-.5F, 0, -.5F);
                }
                int glyph = 0;
                if (scroll != null && !scroll.glyphs.isEmpty()) {
                    glyph = scroll.glyphs.get(i < scroll.glyphs.size() ? i : 0);
                }
                var row = glyphs[i];
                parts[i + 1] = new Part(model(row[Mth.clamp(glyph, 0, row.length - 1)]), pose, ink[material]);
            }
        }
        return parts;
    }

    private static int material(ScrollData scroll) {
        return Mth.clamp(scroll.material, 0, 2);
    }

    private Model model(Object part) {
        var cached = models.get(part);
        if (cached != null) return cached;
        var out = new QuadRecorder();
        var vertices = ScrollRenderer.material.sprite().wrap(out);
        var pose = new PoseStack();
        if (part instanceof ModelPart body) {
            body.render(pose, vertices, 0, OverlayTexture.NO_OVERLAY);
        } else {
            ((QuadRenderer) part).render(pose, vertices, 0, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        }
        var model = out.model(Materials.CUTOUT_BLOCK);
        models.put(part, model);
        return model;
    }
}
