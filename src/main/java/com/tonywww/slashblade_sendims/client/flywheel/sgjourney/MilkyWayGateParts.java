package com.tonywww.slashblade_sendims.client.flywheel.sgjourney;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tonywww.slashblade_sendims.client.flywheel.QuadRecorder;
import dev.engine_room.flywheel.api.material.Transparency;
import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.lib.material.CutoutShaders;
import dev.engine_room.flywheel.lib.material.SimpleMaterial;
import dev.engine_room.flywheel.lib.model.SimpleModel;
import dev.engine_room.flywheel.lib.util.RendererReloadCache;
import it.unimi.dsi.fastutil.longs.Long2LongLinkedOpenHashMap;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.povstalec.sgjourney.client.models.block_entity.GenericChevronModel;
import net.povstalec.sgjourney.client.models.block_entity.MilkyWayStargateModel;
import net.povstalec.sgjourney.client.models.block_entity.MovieChevronModel;
import net.povstalec.sgjourney.client.resourcepack.stargate_variant.MilkyWayStargateVariant;
import net.povstalec.sgjourney.client.resourcepack.symbols.ClientPointOfOrigin;
import net.povstalec.sgjourney.client.resourcepack.symbols.ClientSymbols;
import net.povstalec.sgjourney.common.block_entities.stargate.AbstractStargateEntity;
import net.povstalec.sgjourney.common.block_entities.stargate.MilkyWayStargateEntity;
import net.povstalec.sgjourney.common.misc.ColorUtil.RGBA;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * Stargate Journey's own gate model. It decides which shape and colour every part has, and its drawing code runs
 * once per shape into a mesh, so variants and resource packs look the way the mod draws them.
 */
final class MilkyWayGateParts extends MilkyWayStargateModel {
    static final MilkyWayGateParts INSTANCE = new MilkyWayGateParts();
    private static final RGBA WHITE = new RGBA(1, 1, 1, 1);

    /** Everything about a gate that decides which models it shows. The dial's angle is separate. */
    record Look(ResourceLocation texture, List<Symbols> symbols, List<Chevron> chevrons, boolean sunk) {}

    /** Symbols that share a colour, as a bit set. Symbol zero is the point of origin. */
    record Symbols(@Nullable ClientPointOfOrigin origin, @Nullable ClientSymbols set, long which, int argb, boolean glows) {}

    record Chevron(int slot, ChevronShape shape, @Nullable ChevronShape glow) {}

    record ChevronShape(ResourceLocation texture, boolean glows, boolean raised, boolean backRaised, boolean lowered, boolean movie) {}

    private record FullSet(@Nullable ClientPointOfOrigin origin, @Nullable ClientSymbols set) {}

    private final RendererReloadCache<ResourceLocation, Model> rings = new RendererReloadCache<>(this::buildRing);
    private final RendererReloadCache<ResourceLocation, Model> dials = new RendererReloadCache<>(this::buildDial);
    private final RendererReloadCache<ChevronShape, Model> chevrons = new RendererReloadCache<>(MilkyWayGateParts::buildChevron);
    private final RendererReloadCache<FullSet, Model> fullSets = new RendererReloadCache<>(
            key -> buildSymbols(key.origin, key.set, allSymbols()));

    private MilkyWayGateParts() {}

    Look look(MilkyWayStargateEntity gate) {
        var variant = getClientVariant(gate);
        return new Look(variant.texture(), symbols(gate, variant), chevrons(gate, variant), gate.blockCover.canSinkGate);
    }

    private List<Symbols> symbols(MilkyWayStargateEntity gate, MilkyWayStargateVariant variant) {
        var origin = getPointOfOrigin(gate, variant);
        var set = getSymbols(gate, variant);
        var bits = new Long2LongLinkedOpenHashMap(4);
        for (int i = 0; i < numberOfSymbols; i++) {
            if (i == 0 ? origin == null : set == null) continue;
            var state = symbolState(gate, variant, i);
            var colour = getSymbolColor(gate, variant, state);
            if (colour.alpha() <= 0) continue;
            long key = (long) argb(colour) << 1 | (symbolsGlow(gate, variant, state) ? 1 : 0);
            bits.put(key, bits.get(key) | 1L << i);
        }
        var groups = new ArrayList<Symbols>(bits.size());
        for (var entry : bits.long2LongEntrySet()) {
            groups.add(new Symbols(origin, set, entry.getLongValue(), (int) (entry.getLongKey() >> 1), (entry.getLongKey() & 1) != 0));
        }
        return groups;
    }

    private static int argb(RGBA colour) {
        return FastColor.ARGB32.color((int) (colour.alpha() * 255), (int) (colour.red() * 255),
                (int) (colour.green() * 255), (int) (colour.blue() * 255));
    }

    private List<Chevron> chevrons(MilkyWayStargateEntity gate, MilkyWayStargateVariant variant) {
        var texture = variant.texture();
        var overlay = variant.getOverlayTexture(gate.isConnected());
        var list = new ArrayList<Chevron>(9);
        for (int i = 0; i < 9; i++) {
            boolean primary = i == 0;
            boolean raised = primary ? isPrimaryChevronOpen(gate, variant) : isChevronOpen(gate, variant, i);
            boolean backRaised = primary ? isPrimaryChevronBackRaised(gate, variant) : isChevronBackRaised(gate, variant, i);
            boolean lowered = primary ? isPrimaryChevronLowered(gate, variant) : isChevronClosed(gate, variant, i);
            boolean movie = primary && variant.stargateModel().useMovieStargatePrimaryChevron();
            boolean engaged = primary ? isPrimaryChevronEngaged(gate, variant) : isChevronEngaged(gate, variant, i);
            list.add(new Chevron(primary ? 0 : AbstractStargateEntity.getChevron(gate, i),
                    new ChevronShape(texture, false, raised, backRaised, lowered, movie),
                    engaged ? new ChevronShape(overlay, true, raised, backRaised, lowered, movie) : null));
        }
        return list;
    }

    Model ring(ResourceLocation texture) {
        return rings.get(texture);
    }

    Model dial(ResourceLocation texture) {
        return dials.get(texture);
    }

    Model chevron(ChevronShape shape) {
        return chevrons.get(shape);
    }

    /** Only an idle gate's complete set is shared. The splits of a dialled address are too many to keep. */
    Model symbols(Symbols symbols) {
        return symbols.which == allSymbols()
                ? fullSets.get(new FullSet(symbols.origin, symbols.set))
                : buildSymbols(symbols.origin, symbols.set, symbols.which);
    }

    private long allSymbols() {
        return (1L << numberOfSymbols) - 1;
    }

    private Model buildRing(ResourceLocation texture) {
        var out = new QuadRecorder();
        renderOuterRing(new PoseStack(), out, null, 0);
        return out.model(SimpleMaterial.builder().texture(texture).mipmap(false).build());
    }

    private Model buildDial(ResourceLocation texture) {
        var out = new QuadRecorder();
        renderSymbolRing(null, null, new PoseStack(), out, null, 0, 0);
        return out.model(SimpleMaterial.builder().texture(texture).mipmap(false).build());
    }

    /** {@link #renderSymbolRing} ends with this call. The symbols are separate models here. */
    @Override
    protected void renderSymbols(MilkyWayStargateEntity gate, MilkyWayStargateVariant variant, PoseStack pose,
                                 VertexConsumer out, MultiBufferSource buffers, int light, float rotation) {}

    private Model buildSymbols(@Nullable ClientPointOfOrigin origin, @Nullable ClientSymbols set, long which) {
        var atlases = new LinkedHashMap<ResourceLocation, QuadRecorder>();
        for (int i = 0; i < numberOfSymbols; i++) {
            if ((which >> i & 1) == 0) continue;
            var sprite = i == 0 ? ClientPointOfOrigin.getSprite(origin) : ClientSymbols.getSprite(set, i);
            var out = atlases.computeIfAbsent(sprite.atlasLocation(), atlas -> new QuadRecorder());
            renderSymbol(null, null, new PoseStack(), out, type -> out, 0, i, sprite, 0, WHITE);
        }
        var meshes = new ArrayList<Model.ConfiguredMesh>(atlases.size());
        atlases.forEach((atlas, out) -> meshes.add(new Model.ConfiguredMesh(SimpleMaterial.builder()
                .texture(atlas).mipmap(false).cutout(CutoutShaders.EPSILON)
                .transparency(Transparency.TRANSLUCENT).polygonOffset(true).build(), out.build())));
        return new SimpleModel(meshes);
    }

    private static Model buildChevron(ChevronShape shape) {
        var out = new QuadRecorder();
        var pose = new PoseStack();
        GenericChevronModel.renderChevronLight(pose, out, null, 0, shape.raised, shape.backRaised);
        if (shape.movie) MovieChevronModel.renderMovieChevronFront(pose, out, null, 0);
        else GenericChevronModel.renderOuterChevronFront(pose, out, null, 0, shape.lowered);
        GenericChevronModel.renderOuterChevronBack(pose, out, null, 0);
        // The glow is the same mesh once more with a texture that is empty everywhere else.
        return out.model(SimpleMaterial.builder().texture(shape.texture).mipmap(false).cutout(CutoutShaders.ONE_TENTH)
                .polygonOffset(shape.glows).build());
    }
}
